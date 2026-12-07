package com.mattmx.nametags;

import com.github.retrooper.packetevents.PacketEvents;
import com.github.retrooper.packetevents.PacketEventsAPI;
import com.google.common.util.concurrent.ThreadFactoryBuilder;
import com.mattmx.nametags.config.ConfigDefaultsListener;
import com.mattmx.nametags.config.TextFormatter;
import com.mattmx.nametags.editor.EditorListener;
import com.mattmx.nametags.editor.NameTagEditorCommand;
import com.mattmx.nametags.editor.NameTagEditorGui;
import com.mattmx.nametags.editor.PlayerSettingsStore;
import com.mattmx.nametags.entity.NameTagEntityManager;
import com.mattmx.nametags.hook.NeznamyTABHook;
import com.mattmx.nametags.hook.PapiHook;
import com.mattmx.nametags.hook.SkinRestorerHook;
import com.mattmx.nametags.utils.test.TestPlaceholderExpansion;
import com.mattmx.nametags.voice.VoiceChatExpansion;
import com.mattmx.nametags.voice.VoiceChatHook;
import io.github.retrooper.packetevents.util.folia.FoliaScheduler;
import me.tofaa.entitylib.APIConfig;
import me.tofaa.entitylib.EntityLib;
import me.tofaa.entitylib.spigot.SpigotEntityLibPlatform;
import org.bstats.bukkit.Metrics;
import org.bstats.charts.DrilldownPie;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.command.PluginCommand;
import org.bukkit.event.HandlerList;
import org.bukkit.permissions.Permission;
import org.bukkit.permissions.PermissionDefault;
import org.bukkit.plugin.java.JavaPlugin;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.Executor;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

public class NameTags extends JavaPlugin {
    public static final int TRANSPARENT = Color.fromARGB(0).asARGB();
    public static final char LEGACY_CHAR = (char) 167;
    private static @Nullable NameTags instance;
    private final HashMap<String, ConfigurationSection> groups = new HashMap<>();
    private final Set<String> registeredGroupPermissions = new HashSet<>();
    private @Nullable ExecutorService executor = null;
    private @NotNull TextFormatter formatter = TextFormatter.MINI_MESSAGE;
    private NameTagEntityManager entityManager;
    private EventsListener eventsListener;
    private OutgoingPacketListener packetListener;
    private Metrics metrics;
    private @Nullable ConfigDefaultsListener defaultsListener = null;
    private @Nullable PlayerSettingsStore settingsStore = null;
    private @Nullable NameTagEditorGui editorGui = null;

    public static @NotNull NameTags getInstance() {
        return Objects.requireNonNull(instance, "NameTags plugin has not initialized yet! Did you forget to depend?");
    }

    @Override
    public void onEnable() {
        instance = this;

        if (!DependencyVersionChecker.isPacketEventsUsable()) {
            DependencyVersionChecker.warnUnusablePacketEvents();
            Bukkit.getPluginManager().disablePlugin(this);
            return;
        }

        entityManager = new NameTagEntityManager();
        settingsStore = new PlayerSettingsStore(this);
        settingsStore.load();
        editorGui = new NameTagEditorGui(this);
        FoliaScheduler.getAsyncScheduler().runAtFixedRate(this, (task) -> entityManager.sweepStaleEntities(), 1L, 1L, TimeUnit.MINUTES);
        eventsListener = new EventsListener(this);
        packetListener = new OutgoingPacketListener(this);

        saveDefaultConfig();

        metrics = new Metrics(this, 25409);
        registerMetrics();

        executor = Executors.newFixedThreadPool(
            getConfig().getInt("options.threads", 2),
            new ThreadFactoryBuilder()
                .setPriority(Thread.NORM_PRIORITY + 1)
                .setNameFormat("NameTags-Processor")
                .build()
        );

        SpigotEntityLibPlatform platform = new SpigotEntityLibPlatform(this);
        APIConfig settings = new APIConfig(PacketEvents.getAPI()).usePlatformLogger();

        EntityLib.init(platform, settings);

        final PacketEventsAPI<?> packetEvents = PacketEvents.getAPI();

        packetEvents.getEventManager().registerListener(packetListener);
//        packetEvents.getEventManager().registerListener(new GlowingEffectHook());

        NeznamyTABHook.inject(this);
        SkinRestorerHook.inject(this);

        // Simple Voice Chat status icons (see the voicechat section in config.yml)
        VoiceChatHook.register(this);

        if (PapiHook.isPapi()) {
            if (!new VoiceChatExpansion().register()) {
                getLogger().info("The %vcicon_% placeholder is already registered (e.g. by VoiceChatPlaceholders) - skipping.");
            }
        }

        Bukkit.getPluginManager().registerEvents(eventsListener, this);
        Bukkit.getPluginManager().registerEvents(new EditorListener(editorGui), this);

        if (Bukkit.getPluginManager().getPermission("nametags.command.edit") == null) {
            Bukkit.getPluginManager().addPermission(new Permission(
                "nametags.command.edit",
                "Allows opening the personal nametag editor with /nametag",
                PermissionDefault.TRUE
            ));
        }

        Objects.requireNonNull(Bukkit.getPluginCommand("nametags")).setExecutor(new NameTagsCommand(this));

        final NameTagEditorCommand editorCommand = new NameTagEditorCommand(this);
        final PluginCommand nametagCommand = Objects.requireNonNull(Bukkit.getPluginCommand("nametag"));
        nametagCommand.setExecutor(editorCommand);
        nametagCommand.setTabCompleter(editorCommand);

        if (false) {
            new TestPlaceholderExpansion().register();
        }
    }

    @Override
    public void reloadConfig() {
        super.reloadConfig();

        ConfigurationSection defaults = getConfig().getConfigurationSection("defaults");
        if (defaults != null && defaults.getBoolean("enabled")) {
            getLogger().info("Using default behaviour from the config file.");

            if (defaultsListener != null) {
                HandlerList.unregisterAll(defaultsListener);
            }

            defaultsListener = new ConfigDefaultsListener(this);
            Bukkit.getPluginManager().registerEvents(defaultsListener, this);
        }

        String textFormatterIdentifier = getConfig().getString("formatter", "minimessage");
        formatter = TextFormatter.getById(textFormatterIdentifier)
            .orElse(TextFormatter.MINI_MESSAGE);

        getLogger().info("Using " + formatter.name() + " as text formatter.");

        // Only remove permissions we registered ourselves, another plugin may
        // own the node too (e.g. a custom "group.vip" permission from LuckPerms).
        for (String permissionNode : registeredGroupPermissions) {
            Bukkit.getPluginManager().removePermission(permissionNode);
        }
        registeredGroupPermissions.clear();
        groups.clear();

        ConfigurationSection groups = getConfig().getConfigurationSection("groups");

        if (groups == null) return;

        for (String key : groups.getKeys(false)) {
            ConfigurationSection sub = groups.getConfigurationSection(key);

            if (sub == null) continue;

            // Each group may define its own permission node with `permission:`,
            // falling back to the legacy "nametags.groups.<name>" node.
            String permissionNode = sub.getString("permission");
            if (permissionNode == null || permissionNode.isBlank()) {
                permissionNode = "nametags.groups." + key;
            } else {
                permissionNode = permissionNode.trim();
            }

            if (this.groups.containsKey(permissionNode)) {
                getLogger().warning("Group '" + key + "' is skipped: the permission '"
                    + permissionNode + "' is already used by another group.");
                continue;
            }

            this.groups.put(permissionNode, sub);

            if (Bukkit.getPluginManager().getPermission(permissionNode) == null) {
                Bukkit.getPluginManager().addPermission(new Permission(permissionNode));
                registeredGroupPermissions.add(permissionNode);
            } else {
                getLogger().info("Group '" + key + "' reuses the already registered permission '"
                    + permissionNode + "'.");
            }
        }
    }

    public void registerMetrics() {
        metrics.addCustomChart(new DrilldownPie("serverName", () -> Map.of(Bukkit.getName(), Map.of(Bukkit.getName(), 1))));
    }

    @Override
    public void onDisable() {
        VoiceChatHook.unregister();

        if (settingsStore != null) {
            settingsStore.saveAll();
        }

        if (metrics != null) {
            metrics.shutdown();
        }

        if (eventsListener != null) {
            HandlerList.unregisterAll(this.eventsListener);
        }

        if (packetListener != null) {
            PacketEvents.getAPI()
                .getEventManager()
                .unregisterListener(this.packetListener);
        }

        FoliaScheduler.getAsyncScheduler().cancel(this);
        FoliaScheduler.getGlobalRegionScheduler().cancel(this);

        if (executor != null) {
            executor.shutdownNow();
            executor = null;
        }
    }

    public Executor getExecutor() {
        if (this.executor == null) {
            throw new RuntimeException("Executor is not available until the plugin has initialized.");
        }

        return this.executor;
    }

    public @NotNull NameTagEntityManager getEntityManager() {
        return this.entityManager;
    }

    public @NotNull PlayerSettingsStore getSettingsStore() {
        return Objects.requireNonNull(settingsStore, "The settings store is not available yet!");
    }

    public @NotNull NameTagEditorGui getEditorGui() {
        return Objects.requireNonNull(editorGui, "The editor GUI is not available yet!");
    }

    public boolean isEditorEnabled() {
        return getConfig().getBoolean("editor.enabled", true);
    }

    public HashMap<String, ConfigurationSection> getGroups() {
        return groups;
    }

    public @NotNull TextFormatter getFormatter() {
        return this.formatter;
    }
}
