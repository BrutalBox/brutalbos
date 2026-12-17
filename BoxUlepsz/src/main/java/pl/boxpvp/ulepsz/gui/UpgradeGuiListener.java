package pl.boxpvp.ulepsz.gui;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import pl.boxpvp.ulepsz.BoxUpgradePlugin;
import pl.boxpvp.ulepsz.manager.UpgradeManager;

public final class UpgradeGuiListener implements Listener {

    private final BoxUpgradePlugin plugin;
    private final UpgradeManager manager;

    public UpgradeGuiListener(BoxUpgradePlugin plugin, UpgradeManager manager) {
        this.plugin = plugin;
        this.manager = manager;
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getInventory().getHolder() instanceof UpgradeHolder holder)) {
            return;
        }

        event.setCancelled(true);

        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }

        if (event.getClickedInventory() == null) {
            return;
        }

        // Kliknięcie w dolny ekwipunek gracza wrzuca własny przedmiot do GUI
        if (event.getClickedInventory() == event.getView().getBottomInventory()) {
            manager.tryInsertFromPlayerInventory(player, holder, event.getRawSlot(), event.getCurrentItem());
            return;
        }

        if (event.getClickedInventory() != event.getView().getTopInventory()) {
            return;
        }

        int slot = event.getRawSlot();
        if (slot == manager.getCloseSlot()) {
            player.closeInventory();
            return;
        }

        if (slot == manager.getUpgradeAllSlot()) {
            manager.handleUpgradeAllSet(player, holder);
            return;
        }

        String categoryId = manager.getCategoryAtSlot(slot);
        if (categoryId != null) {
            if (event.getClick() == ClickType.RIGHT || event.getClick() == ClickType.SHIFT_RIGHT) {
                manager.returnInsertedItem(player, holder, categoryId);
                return;
            }
            manager.handleUpgradeSingle(player, holder, categoryId);
        }
    }

    @EventHandler
    public void onInventoryClose(InventoryCloseEvent event) {
        if (event.getInventory().getHolder() instanceof UpgradeHolder holder
                && event.getPlayer() instanceof Player player) {
            manager.returnAllInsertedItems(player, holder);
        }
    }
}
