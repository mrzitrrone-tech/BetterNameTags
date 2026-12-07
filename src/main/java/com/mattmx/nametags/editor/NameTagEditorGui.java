package com.mattmx.nametags.editor;

import com.mattmx.nametags.NameTags;
import com.mattmx.nametags.entity.NameTagEntity;
import io.github.retrooper.packetevents.util.folia.FoliaScheduler;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * The personal nametag editor GUI opened with {@code /nametag}.
 * <p>
 * Every change is saved immediately and either applied on the next
 * refresh cycle (visual options) or instantly (vanilla mode).
 */
public class NameTagEditorGui {

    public static final int SIZE = 27;

    private static final Component TITLE = Component.text(" Nametag bearbeiten ", NamedTextColor.GOLD);
    private static final Component HINT = Component.text("» Klicken zum Ändern", NamedTextColor.DARK_GRAY);

    private static final int S_INFO = 4;
    private static final int S_VANILLA = 9;
    private static final int S_BACKGROUND = 11;
    private static final int S_SHADOW = 13;
    private static final int S_SCALE = 15;
    private static final int S_OPACITY = 17;
    private static final int S_RESET = 21;
    private static final int S_CLOSE = 25;

    private final @NotNull NameTags plugin;

    public NameTagEditorGui(@NotNull NameTags plugin) {
        this.plugin = plugin;
    }

    public void open(@NotNull Player player) {
        // Opening inventories must happen on the owning entity's thread on Folia.
        FoliaScheduler.getEntityScheduler().execute(player, plugin, () -> {
            if (!player.isOnline()) return;

            final EditorHolder holder = new EditorHolder(player.getUniqueId());
            final Inventory inventory = Bukkit.createInventory(holder, SIZE, TITLE);
            holder.setInventory(inventory);

            render(player, holder);
            player.openInventory(inventory);
        }, null, 1L);
    }

    public void render(@NotNull Player player, @NotNull EditorHolder holder) {
        final Inventory inventory = holder.getInventory();
        final PlayerTagSettings settings = plugin.getSettingsStore().getSettings(player);

        final ItemStack filler = buildItem(Material.BLACK_STAINED_GLASS_PANE, Component.empty(), List.of(), false);
        for (int slot = 0; slot < SIZE; slot++) {
            inventory.setItem(slot, filler);
        }

        inventory.setItem(S_INFO, buildItem(
            Material.BOOK,
            Component.text("Nametag-Editor", NamedTextColor.GOLD),
            List.of(
                Component.text("Passe deinen eigenen Nametag an:", NamedTextColor.GRAY),
                Component.text("Vanilla, Hintergrund, Schatten,", NamedTextColor.GRAY),
                Component.text("Größe und Deckkraft.", NamedTextColor.GRAY),
                Component.empty(),
                Component.text("Deine Auswahl wird sofort auf", NamedTextColor.DARK_GRAY),
                Component.text("deinem Nametag übernommen.", NamedTextColor.DARK_GRAY)
            ),
            false
        ));

        inventory.setItem(S_VANILLA, buildItem(
            Material.NAME_TAG,
            Component.text("Vanilla-Nametag", NamedTextColor.AQUA),
            List.of(
                statusLine(settings.isVanilla() ? "An" : "Aus", settings.isVanilla() ? NamedTextColor.GREEN : NamedTextColor.RED),
                Component.empty(),
                Component.text("An = der normale Minecraft-", NamedTextColor.GRAY),
                Component.text("Nametag statt des eigenen.", NamedTextColor.GRAY),
                HINT
            ),
            settings.isVanilla()
        ));

        inventory.setItem(S_BACKGROUND, buildItem(
            backgroundMaterial(settings.getBackground()),
            Component.text("Hintergrund", NamedTextColor.AQUA),
            List.of(
                statusLine(settings.getBackgroundLabel(), settings.getBackground() == null ? NamedTextColor.GRAY : NamedTextColor.WHITE),
                Component.empty(),
                Component.text("Hintergrund hinter deinem", NamedTextColor.GRAY),
                Component.text("Nametag.", NamedTextColor.GRAY),
                HINT
            ),
            false
        ));

        inventory.setItem(S_SHADOW, buildItem(
            shadowMaterial(settings.getTextShadow()),
            Component.text("Textschatten", NamedTextColor.AQUA),
            List.of(
                statusLine(settings.getShadowLabel(), settings.getTextShadow() == null ? NamedTextColor.GRAY : (settings.getTextShadow() ? NamedTextColor.GREEN : NamedTextColor.RED)),
                Component.empty(),
                Component.text("Schatten hinter dem Text.", NamedTextColor.GRAY),
                HINT
            ),
            false
        ));

        inventory.setItem(S_SCALE, buildItem(
            Material.SNOWBALL,
            Component.text("Textgröße", NamedTextColor.AQUA),
            List.of(
                statusLine(settings.getScaleLabel(), settings.getScale() == null ? NamedTextColor.GRAY : NamedTextColor.WHITE),
                Component.empty(),
                Component.text("Skalierung des Nametags.", NamedTextColor.GRAY),
                HINT
            ),
            false
        ));

        inventory.setItem(S_OPACITY, buildItem(
            Material.GLASS_PANE,
            Component.text("Text-Deckkraft", NamedTextColor.AQUA),
            List.of(
                statusLine(settings.getOpacityLabel(), settings.getTextOpacity() == null ? NamedTextColor.GRAY : NamedTextColor.WHITE),
                Component.empty(),
                Component.text("Wie durchsichtig der Text", NamedTextColor.GRAY),
                Component.text("angezeigt wird.", NamedTextColor.GRAY),
                HINT
            ),
            false
        ));

        inventory.setItem(S_RESET, buildItem(
            Material.BARRIER,
            Component.text("Alles zurücksetzen", NamedTextColor.RED),
            List.of(
                Component.text("Setzt alle Anpassungen", NamedTextColor.GRAY),
                Component.text("auf die Standardwerte zurück.", NamedTextColor.GRAY),
                Component.empty(),
                Component.text("» Klicken zum Zurücksetzen", NamedTextColor.DARK_GRAY)
            ),
            false
        ));

        inventory.setItem(S_CLOSE, buildItem(
            Material.LIME_STAINED_GLASS_PANE,
            Component.text("Fertig", NamedTextColor.GREEN),
            List.of(
                Component.text("Schließt das Menü.", NamedTextColor.GRAY),
                Component.text("Deine Auswahl wurde gespeichert.", NamedTextColor.GRAY)
            ),
            false
        ));
    }

    public void handleClick(@NotNull Player player, @NotNull EditorHolder holder, int slot) {
        final PlayerTagSettings settings = plugin.getSettingsStore().getSettings(player);

        switch (slot) {
            case S_VANILLA -> {
                settings.setVanilla(!settings.isVanilla());
                saveAndSync(player);
            }
            case S_BACKGROUND -> {
                settings.cycleBackground();
                saveAndSync(player);
            }
            case S_SHADOW -> {
                settings.cycleShadow();
                saveAndSync(player);
            }
            case S_SCALE -> {
                settings.cycleScale();
                saveAndSync(player);
            }
            case S_OPACITY -> {
                settings.cycleOpacity();
                saveAndSync(player);
            }
            case S_RESET -> {
                settings.reset();
                saveAndSync(player);
                player.sendMessage(Component.text("Deine Nametag-Anpassungen wurden zurückgesetzt.", NamedTextColor.GREEN));
            }
            case S_CLOSE -> {
                player.closeInventory();
                return;
            }
            default -> {
                return;
            }
        }

        render(player, holder);
    }

    private void saveAndSync(@NotNull Player player) {
        plugin.getSettingsStore().save(player);
        syncTag(player);
    }

    /**
     * Makes the actual name tag match the vanilla toggle: destroys the
     * custom tag in vanilla mode, otherwise rebuilds it so cleared
     * overrides apply instantly.
     */
    public void syncTag(@NotNull Player player) {
        FoliaScheduler.getEntityScheduler().execute(player, plugin, () -> {
            if (!player.isOnline()) return;

            final PlayerTagSettings settings = plugin.getSettingsStore().getSettings(player);

            if (settings.isVanilla()) {
                final NameTagEntity existing = plugin.getEntityManager().removeEntity(player);
                if (existing != null) {
                    existing.destroy();
                }
            } else {
                plugin.getEntityManager().rebuildTag(player);
            }
        }, null, 1L);
    }

    private static @NotNull Component statusLine(@NotNull String label, @NotNull NamedTextColor color) {
        return Component.text("Status: ", NamedTextColor.GRAY).append(Component.text(label, color));
    }

    private static @NotNull ItemStack buildItem(
        @NotNull Material material,
        @NotNull Component name,
        @NotNull List<Component> lore,
        boolean glint
    ) {
        final ItemStack stack = new ItemStack(material);
        stack.editMeta(meta -> {
            meta.displayName(name);
            meta.lore(lore);
            if (glint) {
                meta.setEnchantmentGlintOverride(true);
            }
        });
        return stack;
    }

    private static @NotNull Material backgroundMaterial(String background) {
        if (background == null) return Material.GLASS;

        return switch (background) {
            case "transparent" -> Material.ORANGE_STAINED_GLASS_PANE;
            case "black" -> Material.BLACK_STAINED_GLASS_PANE;
            case "red" -> Material.RED_STAINED_GLASS_PANE;
            case "green" -> Material.LIME_STAINED_GLASS_PANE;
            case "blue" -> Material.BLUE_STAINED_GLASS_PANE;
            case "gold" -> Material.YELLOW_STAINED_GLASS_PANE;
            case "gray" -> Material.GRAY_STAINED_GLASS_PANE;
            case "aqua" -> Material.CYAN_STAINED_GLASS_PANE;
            default -> Material.GLASS;
        };
    }

    private static @NotNull Material shadowMaterial(Boolean shadow) {
        if (shadow == null) return Material.GRAY_STAINED_GLASS_PANE;
        return shadow ? Material.GLOWSTONE_DUST : Material.COAL;
    }
}
