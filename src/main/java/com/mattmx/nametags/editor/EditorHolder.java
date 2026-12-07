package com.mattmx.nametags.editor;

import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * Inventory holder so the editor GUI can be identified in click events.
 */
public class EditorHolder implements InventoryHolder {

    private final UUID owner;
    private Inventory inventory;

    public EditorHolder(@NotNull UUID owner) {
        this.owner = owner;
    }

    public @NotNull UUID getOwner() {
        return owner;
    }

    @Override
    public @NotNull Inventory getInventory() {
        // Assigned right after Bukkit.createInventory(...) - never null while open.
        return java.util.Objects.requireNonNull(inventory, "Inventory has not been created yet");
    }

    public void setInventory(@Nullable Inventory inventory) {
        this.inventory = inventory;
    }
}
