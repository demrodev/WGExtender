package me.demro.wgextender.gui;

import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Inventory holder with slot actions. The holder also lets the listener
 * distinguish WGExtender menus from other plugin inventories.
 */
public final class GuiMenuHolder implements InventoryHolder {

    private final Map<Integer, Consumer<InventoryClickEvent>> actions = new HashMap<>();
    private Inventory inventory;

    public void setInventory(@NotNull Inventory inventory) {
        this.inventory = inventory;
    }

    public void action(int slot, @NotNull Consumer<InventoryClickEvent> action) {
        actions.put(slot, action);
    }

    public @Nullable Consumer<InventoryClickEvent> action(int slot) {
        return actions.get(slot);
    }

    @Override
    public @NotNull Inventory getInventory() {
        if (inventory == null) {
            throw new IllegalStateException("Inventory has not been set.");
        }
        return inventory;
    }
}
