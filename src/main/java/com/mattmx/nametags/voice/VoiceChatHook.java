package com.mattmx.nametags.voice;

import com.mattmx.nametags.NameTags;
import de.maxhenkel.voicechat.api.BukkitVoicechatService;
import de.maxhenkel.voicechat.api.ServerPlayer;
import de.maxhenkel.voicechat.api.VoicechatApi;
import de.maxhenkel.voicechat.api.VoicechatConnection;
import de.maxhenkel.voicechat.api.VoicechatPlugin;
import de.maxhenkel.voicechat.api.VoicechatServerApi;
import de.maxhenkel.voicechat.api.events.EventRegistration;
import de.maxhenkel.voicechat.api.events.MicrophonePacketEvent;
import de.maxhenkel.voicechat.api.events.PlayerDisconnectedEvent;
import io.github.retrooper.packetevents.util.folia.FoliaScheduler;
import org.bukkit.Bukkit;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

/**
 * Registers NameTags with Simple Voice Chat and tracks who is talking.
 * <p>
 * Ported from <a href="https://github.com/TomBock/VoiceChatPlaceholders">VoiceChatPlaceholders</a>
 * (MIT, Copyright (c) 2025 Tommm) so the icon status is available
 * natively without the extra plugin.
 */
public class VoiceChatHook implements VoicechatPlugin {

    private static volatile @Nullable VoiceChatHook instance = null;

    private final @NotNull NameTags plugin;
    private volatile @Nullable VoicechatServerApi api = null;

    /** Last microphone packet we saw from a player, and whether they were whispering. */
    private record Speaking(long timestamp, boolean whispering) {}

    private static final ConcurrentHashMap<UUID, Speaking> LAST_PACKET = new ConcurrentHashMap<>();

    private VoiceChatHook(@NotNull NameTags plugin) {
        this.plugin = plugin;
    }

    /**
     * Hooks into the Simple Voice Chat service if it is installed.
     * Requires {@code softdepend: [voicechat]} so the service exists
     * by the time this runs.
     */
    public static void register(@NotNull NameTags plugin) {
        final BukkitVoicechatService service = Bukkit.getServicesManager().load(BukkitVoicechatService.class);

        if (service == null) {
            plugin.getLogger().info("Simple Voice Chat not found - voice chat icons stay hidden.");
            return;
        }

        final VoiceChatHook hook = new VoiceChatHook(plugin);
        service.registerPlugin(hook);
        instance = hook;

        plugin.getLogger().info("Registered with Simple Voice Chat for voice chat icons.");
    }

    public static void unregister() {
        instance = null;
    }

    /**
     * @return the configured icon for the given player, or {@code null}
     * when no line should be shown at all (voice chat missing, feature
     * disabled or the state's icon is empty).
     */
    public static @Nullable String iconFor(@NotNull UUID uuid) {
        final VoiceChatHook hook = instance;
        if (hook == null) return null;

        if (!hook.plugin.getConfig().getBoolean("voicechat.enabled", true)) return null;

        final String icon = hook.getIcon(hook.getStatus(uuid));
        if (icon == null || icon.isBlank()) return null;

        return icon;
    }

    public @NotNull VoiceChatStatus getStatus(@NotNull UUID target) {
        final VoicechatServerApi localApi = this.api;

        if (localApi == null) {
            // Placeholder requested before VoiceChat called initialize()
            return VoiceChatStatus.DISABLED;
        }

        try {
            final VoicechatConnection connection = localApi.getConnectionOf(target);

            if (connection == null || connection.isDisabled()) {
                return VoiceChatStatus.DISABLED;
            }
            if (!connection.isInstalled()) {
                return VoiceChatStatus.NOT_INSTALLED;
            }
            if (!connection.isConnected()) {
                return VoiceChatStatus.DISABLED;
            }

            final Speaking lastPacket = LAST_PACKET.get(target);
            final long talkTimeoutMs = plugin.getConfig().getInt("voicechat.talk_timeout_ms", 300);

            final boolean isTalking = lastPacket != null
                && (System.currentTimeMillis() - lastPacket.timestamp()) <= talkTimeoutMs;

            if (!isTalking) {
                return VoiceChatStatus.QUIET;
            }

            return lastPacket.whispering() ? VoiceChatStatus.WHISPERING : VoiceChatStatus.TALKING;
        } catch (Throwable error) {
            // Voice chat may be shutting down - never break the nametag refresh over it.
            return VoiceChatStatus.DISABLED;
        }
    }

    public @NotNull String getIcon(@NotNull VoiceChatStatus status) {
        return plugin.getConfig().getString("voicechat." + status.key, "");
    }

    @Override
    public String getPluginId() {
        return "nametags";
    }

    @Override
    public void initialize(VoicechatApi voicechatApi) {
        this.api = (VoicechatServerApi) voicechatApi;

        // Only walks a ConcurrentHashMap - no block, no entity, no world.
        // So it does not belong on a region thread at all; the async
        // scheduler exists on both Paper and Folia.
        FoliaScheduler.getAsyncScheduler().runAtFixedRate(plugin, (task) -> {
            long now = System.currentTimeMillis();
            LAST_PACKET.entrySet().removeIf((entry) -> now - entry.getValue().timestamp() > 10_000);
        }, 10L, 10L, TimeUnit.SECONDS);
    }

    @Override
    public void registerEvents(EventRegistration registration) {
        registration.registerEvent(MicrophonePacketEvent.class, this::onMicrophoneEvent);
        registration.registerEvent(PlayerDisconnectedEvent.class, this::onLeaveEvent);
    }

    private void onMicrophoneEvent(MicrophonePacketEvent event) {
        if (event.getSenderConnection() == null) return;

        final ServerPlayer player = event.getSenderConnection().getPlayer();
        if (player == null) return;

        LAST_PACKET.put(
            player.getUuid(),
            new Speaking(System.currentTimeMillis(), event.getPacket().isWhispering())
        );
    }

    private void onLeaveEvent(PlayerDisconnectedEvent event) {
        LAST_PACKET.remove(event.getPlayerUuid());
    }
}
