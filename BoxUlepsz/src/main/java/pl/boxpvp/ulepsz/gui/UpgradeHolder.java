package pl.boxpvp.ulepsz.gui;

import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

public final class UpgradeHolder implements InventoryHolder {

    private final UUID playerUuid;
    private final Map<String, ItemStack> insertedItems = new LinkedHashMap<>();
    private Inventory inventory;

    public UpgradeHolder(UUID playerUuid) {
        this.playerUuid = playerUuid;
    }

    public UUID getPlayerUuid() {
        return playerUuid;
    }

    public Map<String, ItemStack> getInsertedItems() {
        return insertedItems;
    }

    public void setInventory(Inventory inventory) {
        this.inventory = inventory;
    }

    @Override
    public @NotNull Inventory getInventory() {
        return inventory;
    }
}
