package com.mattmx.nametags.editor;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.jetbrains.annotations.NotNull;

/**
 * Routes clicks inside the nametag editor GUI to
 * {@link NameTagEditorGui#handleClick(Player, EditorHolder, int)} and
 * blocks every interaction that would move items around.
 */
public class EditorListener implements Listener {

    private final @NotNull NameTagEditorGui gui;

    public EditorListener(@NotNull NameTagEditorGui gui) {
        this.gui = gui;
    }

    @EventHandler
    public void onClick(@NotNull InventoryClickEvent event) {
        final org.bukkit.inventory.Inventory top = event.getView().getTopInventory();
        if (!(top.getHolder() instanceof EditorHolder holder)) return;

        event.setCancelled(true);

        if (!(event.getWhoClicked() instanceof Player player)) return;
        if (!holder.getOwner().equals(player.getUniqueId())) return;
        // Only react to clicks inside the editor itself, not the player's own inventory.
        if (event.getClickedInventory() != top) return;

        gui.handleClick(player, holder, event.getSlot());
    }

    @EventHandler
    public void onDrag(@NotNull InventoryDragEvent event) {
        final org.bukkit.inventory.Inventory top = event.getView().getTopInventory();
        if (!(top.getHolder() instanceof EditorHolder)) return;

        for (final int rawSlot : event.getRawSlots()) {
            if (rawSlot < top.getSize()) {
                event.setCancelled(true);
                return;
            }
        }
    }
}
