package com.mattmx.nametags.editor;

import com.mattmx.nametags.NameTags;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;

/**
 * The player-facing {@code /nametag} command which opens the personal
 * editor GUI (or resets the player's settings).
 */
public class NameTagEditorCommand implements CommandExecutor, TabCompleter {

    private final @NotNull NameTags plugin;

    public NameTagEditorCommand(@NotNull NameTags plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String @NotNull [] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(Component.text("Dieser Befehl kann nur ein Spieler ausführen.", NamedTextColor.RED));
            return true;
        }

        if (!plugin.isEditorEnabled()) {
            player.sendMessage(Component.text("Der Nametag-Editor ist auf diesem Server deaktiviert.", NamedTextColor.RED));
            return true;
        }

        if (args.length == 0) {
            plugin.getEditorGui().open(player);
            return true;
        }

        if (args[0].equalsIgnoreCase("reset")) {
            final PlayerTagSettings settings = plugin.getSettingsStore().getSettings(player);
            settings.reset();
            plugin.getSettingsStore().save(player);
            plugin.getEditorGui().syncTag(player);

            player.sendMessage(Component.text("Deine Nametag-Anpassungen wurden zurückgesetzt.", NamedTextColor.GREEN));
            return true;
        }

        player.sendMessage(Component.text("Verwendung: /" + label + " [reset]", NamedTextColor.YELLOW));
        return true;
    }

    @Override
    public @Nullable List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String @NotNull [] args) {
        if (args.length != 1) return List.of();

        final String lastArg = args[0].toLowerCase(Locale.ROOT);
        return Stream.of("reset")
            .filter((arg) -> arg.startsWith(lastArg))
            .toList();
    }
}
