package com.mattmx.nametags.editor;

import com.mattmx.nametags.NameTags;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.jetbrains.annotations.NotNull;

import java.io.File;
import java.io.IOException;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;

/**
 * Stores the personal nametag overrides of players in
 * {@code plugins/NameTags/players.yml}.
 * <p>
 * Changes are written to disk immediately, the in-memory cache is only
 * kept for players that joined since the plugin started.
 */
public class PlayerSettingsStore {

    private final NameTags plugin;
    private final File file;
    private final YamlConfiguration data = new YamlConfiguration();
    private final ConcurrentHashMap<UUID, PlayerTagSettings> cache = new ConcurrentHashMap<>();

    public PlayerSettingsStore(@NotNull NameTags plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "players.yml");
    }

    public void load() {
        if (!file.exists()) return;

        try {
            data.load(file);
        } catch (Exception error) {
            plugin.getLogger().log(Level.WARNING, "Could not load players.yml - personal nametag settings are lost!", error);
            return;
        }

        final ConfigurationSection players = data.getConfigurationSection("players");
        if (players == null) return;

        for (String key : players.getKeys(false)) {
            try {
                cache.put(UUID.fromString(key), read(players.getConfigurationSection(key)));
            } catch (IllegalArgumentException ignored) {
                // Not a UUID - skip the entry.
            }
        }
    }

    public @NotNull PlayerTagSettings getSettings(@NotNull UUID uuid) {
        final PlayerTagSettings cached = cache.get(uuid);
        if (cached != null) return cached;

        // Not cached (e.g. the player rejoined): rebuild from the
        // already loaded in-memory configuration.
        final PlayerTagSettings fromData = read(data.getConfigurationSection("players." + uuid));
        return cache.computeIfAbsent(uuid, (id) -> fromData);
    }

    public @NotNull PlayerTagSettings getSettings(@NotNull org.bukkit.entity.Player player) {
        return getSettings(player.getUniqueId());
    }

    /**
     * Persists the current settings of a player. Entries without any
     * customization are removed to keep the file small.
     */
    public void save(@NotNull UUID uuid) {
        final PlayerTagSettings settings = cache.get(uuid);
        // Already unloaded (player left) - never wipe their stored data.
        if (settings == null) return;

        final String path = "players." + uuid;

        if (!settings.hasCustomizations()) {
            data.set(path, null);
        } else {
            data.set(path + ".vanilla", settings.isVanilla() ? Boolean.TRUE : null);
            data.set(path + ".background", settings.getBackground());
            data.set(path + ".shadow", settings.getTextShadow());
            data.set(path + ".scale", settings.getScale());
            data.set(path + ".opacity", settings.getTextOpacity());
        }

        persist();
    }

    public void save(@NotNull org.bukkit.entity.Player player) {
        save(player.getUniqueId());
    }

    /**
     * Drops a player from the cache once they leave. Their settings are
     * already on disk.
     */
    public void unload(@NotNull UUID uuid) {
        cache.remove(uuid);
    }

    public void saveAll() {
        for (UUID uuid : cache.keySet()) {
            save(uuid);
        }
        persist();
    }

    private void persist() {
        try {
            data.save(file);
        } catch (IOException error) {
            plugin.getLogger().log(Level.WARNING, "Could not save players.yml", error);
        }
    }

    private @NotNull PlayerTagSettings read(ConfigurationSection section) {
        final PlayerTagSettings settings = new PlayerTagSettings();

        if (section == null) return settings;

        settings.setVanilla(section.getBoolean("vanilla", false));
        settings.setBackground(section.getString("background"));

        if (section.isSet("shadow")) {
            settings.setTextShadow(section.getBoolean("shadow"));
        }
        if (section.isSet("scale")) {
            settings.setScale(section.getDouble("scale"));
        }
        if (section.isSet("opacity")) {
            settings.setTextOpacity(section.getInt("opacity"));
        }

        return settings;
    }
}
