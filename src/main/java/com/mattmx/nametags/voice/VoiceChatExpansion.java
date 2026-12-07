package com.mattmx.nametags.voice;

import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Exposes the voice chat status icon as {@code %vcicon_%} (also
 * {@code %vcicon_icon%} / {@code %vcicon_status%}) so it can be used
 * anywhere PlaceholderAPI is supported - including custom nametag text
 * lines.
 * <p>
 * Same identifier as the standalone VoiceChatPlaceholders plugin, so
 * existing configurations keep working. If that plugin is installed
 * too, it simply keeps its own registration.
 */
public class VoiceChatExpansion extends PlaceholderExpansion {

    @Override
    public @NotNull String getIdentifier() {
        return "vcicon";
    }

    @Override
    public @NotNull String getAuthor() {
        return "Tommm";
    }

    @Override
    public @NotNull String getVersion() {
        return "1.0";
    }

    @Override
    public boolean persist() {
        // Without this the expansion is dropped on /papi reload and every
        // placeholder stops resolving until the server restarts.
        return true;
    }

    @Override
    public @Nullable String onPlaceholderRequest(Player player, @NotNull String raw) {
        // PlaceholderAPI 2.12.3 stopped resolving placeholders without an
        // underscore, so this arrives as %vcicon_% (empty), %vcicon_icon%
        // or %vcicon_status%.
        if (!raw.isEmpty() && !raw.equalsIgnoreCase("icon") && !raw.equalsIgnoreCase("status")) {
            return null;
        }

        if (player == null) {
            return "";
        }

        final String icon = VoiceChatHook.iconFor(player.getUniqueId());
        return icon == null ? "" : icon;
    }
}
