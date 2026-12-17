package pl.boxpvp.ulepsz.manager;

import io.papermc.paper.registry.RegistryAccess;
import io.papermc.paper.registry.RegistryKey;
import net.kyori.adventure.text.Component;
import net.milkbowl.vault.economy.Economy;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Sound;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import pl.boxpvp.ulepsz.BoxUpgradePlugin;
import pl.boxpvp.ulepsz.gui.UpgradeHolder;
import pl.boxpvp.ulepsz.model.TierDefinition;
import pl.boxpvp.ulepsz.model.UpgradeCategory;
import pl.boxpvp.ulepsz.util.TextUtil;

import java.io.File;
import java.util.*;

public final class UpgradeManager {

    private static final List<String> SET_IDS = List.of("helmet", "chestplate", "leggings", "boots");

    private final BoxUpgradePlugin plugin;
    private final NamespacedKey tierKey;
    private final NamespacedKey levelKey;
    private final Map<String, UpgradeCategory> categories = new LinkedHashMap<>();
    private final Map<Integer, String> slotToCategory = new HashMap<>();

    private YamlConfiguration guiConfig;
    private String currencySymbol = "$";
    private Sound soundSuccess = Sound.ENTITY_PLAYER_LEVELUP;
    private Sound soundError = Sound.ENTITY_VILLAGER_NO;
    private boolean requireItemInInventory = true;
    private boolean allowInsertCustomItems = true;
    private boolean preserveCustomEnchants = true;

    public UpgradeManager(BoxUpgradePlugin plugin) {
        this.plugin = plugin;
        this.tierKey = new NamespacedKey(plugin, "box_upgrade_category");
        this.levelKey = new NamespacedKey(plugin, "box_upgrade_level");
    }

    public void reload() {
        plugin.reloadConfig();
        File guiFile = new File(plugin.getDataFolder(), "gui.yml");
        this.guiConfig = YamlConfiguration.loadConfiguration(guiFile);

        var cfg = plugin.getConfig();
        this.currencySymbol = cfg.getString("settings.currency-symbol", "$");
        this.requireItemInInventory = cfg.getBoolean("settings.require-item-in-inventory", true);
        this.allowInsertCustomItems = cfg.getBoolean("settings.allow-insert-custom-items", true);
        this.preserveCustomEnchants = cfg.getBoolean("settings.preserve-custom-enchants", true);
        this.soundSuccess = parseSound(cfg.getString("settings.sound-success", "ENTITY_PLAYER_LEVELUP"), Sound.ENTITY_PLAYER_LEVELUP);
        this.soundError = parseSound(cfg.getString("settings.sound-error", "ENTITY_VILLAGER_NO"), Sound.ENTITY_VILLAGER_NO);

        categories.clear();
        slotToCategory.clear();

        ConfigurationSection upgradesSec = cfg.getConfigurationSection("upgrades");
        if (upgradesSec == null) {
            return;
        }

        var enchantRegistry = RegistryAccess.registryAccess().getRegistry(RegistryKey.ENCHANTMENT);

        for (String catId : upgradesSec.getKeys(false)) {
            ConfigurationSection catSec = upgradesSec.getConfigurationSection(catId);
            if (catSec == null) continue;

            String label = catSec.getString("label", catId);
            String group = catSec.getString("group", "tools");
            int guiSlot = catSec.getInt("gui-slot", 0);

            List<TierDefinition> tiers = new ArrayList<>();
            ConfigurationSection tiersSec = catSec.getConfigurationSection("tiers");
            if (tiersSec != null) {
                List<String> keys = new ArrayList<>(tiersSec.getKeys(false));
                keys.sort(Comparator.comparingInt(Integer::parseInt));

                for (String key : keys) {
                    ConfigurationSection tSec = tiersSec.getConfigurationSection(key);
                    if (tSec == null) continue;

                    int level = Integer.parseInt(key);
                    String name = tSec.getString("name", label + " [" + level + "]");
                    Material mat = Material.matchMaterial(tSec.getString("material", "STONE"));
                    if (mat == null) mat = Material.STONE;
                    double cost = tSec.getDouble("cost", 0);
                    boolean unbreakable = tSec.getBoolean("unbreakable", true);

                    Map<Enchantment, Integer> enchants = new LinkedHashMap<>();
                    ConfigurationSection enchSec = tSec.getConfigurationSection("enchants");
                    if (enchSec != null) {
                        for (String enchKey : enchSec.getKeys(false)) {
                            Enchantment ench = enchantRegistry.get(NamespacedKey.minecraft(enchKey.toLowerCase(Locale.ROOT)));
                            if (ench != null) {
                                enchants.put(ench, enchSec.getInt(enchKey));
                            }
                        }
                    }

                    tiers.add(new TierDefinition(level, name, mat, cost, unbreakable, enchants));
                }
            }

            UpgradeCategory category = new UpgradeCategory(catId, label, group, guiSlot, tiers);
            categories.put(catId, category);
            slotToCategory.put(guiSlot, catId);
        }
    }

    public void openGui(Player player) {
        int rows = Math.max(4, Math.min(6, guiConfig.getInt("gui.rows", 5)));
        int size = rows * 9;
        String title = guiConfig.getString("gui.title", "<gold><bold>ULEPSZENIA</bold></gold>");

        UpgradeHolder holder = new UpgradeHolder(player.getUniqueId());
        Inventory inv = Bukkit.createInventory(holder, size, TextUtil.mm(title));
        holder.setInventory(inv);

        refreshGuiContents(player, holder);
        player.openInventory(inv);
    }

    public void refreshGuiContents(Player player, UpgradeHolder holder) {
        Inventory inv = holder.getInventory();
        int size = inv.getSize();

        Material fillerMat = matchMaterial(guiConfig.getString("gui.filler-material", "BLACK_STAINED_GLASS_PANE"), Material.BLACK_STAINED_GLASS_PANE);
        Material borderMat = matchMaterial(guiConfig.getString("gui.border-material", "GRAY_STAINED_GLASS_PANE"), Material.GRAY_STAINED_GLASS_PANE);
        boolean showBorder = guiConfig.getBoolean("gui.show-border", true);

        ItemStack filler = createPane(fillerMat);
        ItemStack border = createPane(borderMat);

        for (int i = 0; i < size; i++) {
            boolean isEdge = i < 9 || i >= size - 9 || i % 9 == 0 || i % 9 == 8;
            inv.setItem(i, (showBorder && isEdge) ? border : filler);
        }

        for (UpgradeCategory category : categories.values()) {
            if (category.guiSlot() >= 0 && category.guiSlot() < size) {
                inv.setItem(category.guiSlot(), buildCategoryIcon(player, holder, category));
            }
        }

        int upgradeAllSlot = getUpgradeAllSlot();
        if (upgradeAllSlot >= 0 && upgradeAllSlot < size) {
            inv.setItem(upgradeAllSlot, buildUpgradeAllIcon(player, holder));
        }

        int balanceSlot = guiConfig.getInt("gui.special-slots.balance-info.slot", 40);
        if (balanceSlot >= 0 && balanceSlot < size) {
            inv.setItem(balanceSlot, buildBalanceIcon(player));
        }

        int closeSlot = getCloseSlot();
        if (closeSlot >= 0 && closeSlot < size) {
            inv.setItem(closeSlot, buildCloseIcon());
        }
    }

    public String resolveCategoryForMaterial(Material material) {
        String name = material.name();
        if (name.endsWith("_HELMET") || material == Material.TURTLE_HELMET) return "helmet";
        if (name.endsWith("_CHESTPLATE")) return "chestplate";
        if (name.endsWith("_LEGGINGS")) return "leggings";
        if (name.endsWith("_BOOTS")) return "boots";
        if (name.endsWith("_PICKAXE")) return "pickaxe";
        if (name.endsWith("_SWORD")) return "sword";
        if (material == Material.ELYTRA) return "elytra";
        return null;
    }

    public boolean tryInsertFromPlayerInventory(Player player, UpgradeHolder holder, int rawSlot, ItemStack clicked) {
        if (!allowInsertCustomItems || clicked == null || clicked.getType().isAir()) {
            return false;
        }
        String categoryId = resolveCategoryForMaterial(clicked.getType());
        if (categoryId == null || !categories.containsKey(categoryId)) {
            return false;
        }

        ItemStack single = clicked.clone();
        single.setAmount(1);

        if (clicked.getAmount() > 1) {
            clicked.setAmount(clicked.getAmount() - 1);
        } else {
            player.getOpenInventory().setItem(rawSlot, null);
        }

        ItemStack previous = holder.getInsertedItems().put(categoryId, single);
        if (previous != null) {
            giveOrDrop(player, previous);
        }

        player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.7f, 1.2f);
        refreshGuiContents(player, holder);
        return true;
    }

    public boolean returnInsertedItem(Player player, UpgradeHolder holder, String categoryId) {
        ItemStack removed = holder.getInsertedItems().remove(categoryId);
        if (removed == null) {
            return false;
        }
        giveOrDrop(player, removed);
        player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.7f, 0.9f);
        refreshGuiContents(player, holder);
        return true;
    }

    public void returnAllInsertedItems(Player player, UpgradeHolder holder) {
        if (holder.getInsertedItems().isEmpty()) {
            return;
        }
        for (ItemStack item : holder.getInsertedItems().values()) {
            if (item != null && !item.getType().isAir()) {
                giveOrDrop(player, item);
            }
        }
        holder.getInsertedItems().clear();
    }

    private void giveOrDrop(Player player, ItemStack item) {
        Map<Integer, ItemStack> leftover = player.getInventory().addItem(item);
        for (ItemStack drop : leftover.values()) {
            player.getWorld().dropItemNaturally(player.getLocation(), drop);
        }
    }

    public int getActiveLevel(Player player, UpgradeHolder holder, String categoryId) {
        ItemStack inserted = holder.getInsertedItems().get(categoryId);
        if (inserted != null && inserted.hasItemMeta()) {
            Integer tagged = inserted.getItemMeta().getPersistentDataContainer().get(levelKey, PersistentDataType.INTEGER);
            if (tagged != null) {
                return Math.max(1, tagged);
            }
            return 1;
        }
        NamespacedKey playerKey = new NamespacedKey(plugin, "tier_" + categoryId);
        return Math.max(1, player.getPersistentDataContainer().getOrDefault(playerKey, PersistentDataType.INTEGER, 1));
    }

    private void setPlayerCategoryLevel(Player player, String categoryId, int level) {
        NamespacedKey playerKey = new NamespacedKey(plugin, "tier_" + categoryId);
        player.getPersistentDataContainer().set(playerKey, PersistentDataType.INTEGER, level);
    }

    public void handleUpgradeSingle(Player player, UpgradeHolder holder, String categoryId) {
        UpgradeCategory category = categories.get(categoryId);
        if (category == null) return;

        Economy eco = plugin.getEconomy();
        if (eco == null) {
            sendMessage(player, "messages.no-economy");
            player.playSound(player.getLocation(), soundError, 1f, 1f);
            return;
        }

        ItemStack inserted = holder.getInsertedItems().get(categoryId);
        if (requireItemInInventory && inserted == null) {
            sendPrefixed(player, "<red>Wrzuć najpierw swój przedmiot (<gold>" + category.label() + "</gold>) z ekwipunku do GUI!</red>");
            player.playSound(player.getLocation(), soundError, 1f, 1f);
            return;
        }

        int currentLevel = getActiveLevel(player, holder, categoryId);
        TierDefinition nextTier = category.getNextTier(currentLevel);
        if (nextTier == null) {
            sendMessage(player, "messages.max-level-reached");
            player.playSound(player.getLocation(), soundError, 1f, 1f);
            return;
        }

        double balance = eco.getBalance(player);
        if (balance < nextTier.cost()) {
            double missing = nextTier.cost() - balance;
            String raw = plugin.getConfig().getString("messages.not-enough-money", "")
                    .replace("{missing}", TextUtil.formatMoney(missing, currencySymbol));
            sendPrefixed(player, raw);
            player.playSound(player.getLocation(), soundError, 1f, 1f);
            return;
        }

        eco.withdrawPlayer(player, nextTier.cost());
        setPlayerCategoryLevel(player, categoryId, nextTier.level());

        if (inserted != null) {
            holder.getInsertedItems().put(categoryId, upgradeExistingItemStack(inserted, category, nextTier));
        } else {
            applyTierItemToPlayer(player, category, nextTier);
        }

        String raw = plugin.getConfig().getString("messages.upgrade-success", "")
                .replace("{item}", category.label())
                .replace("{level}", String.valueOf(nextTier.level()))
                .replace("{cost}", TextUtil.formatMoney(nextTier.cost(), currencySymbol));
        sendPrefixed(player, raw);
        player.playSound(player.getLocation(), soundSuccess, 1f, 1.15f);
        refreshGuiContents(player, holder);
    }

    public void handleUpgradeAllSet(Player player, UpgradeHolder holder) {
        Economy eco = plugin.getEconomy();
        if (eco == null) {
            sendMessage(player, "messages.no-economy");
            player.playSound(player.getLocation(), soundError, 1f, 1f);
            return;
        }

        Map<UpgradeCategory, TierDefinition> upgrades = new LinkedHashMap<>();
        double totalCost = 0;
        boolean hasAnyInserted = false;

        for (String setId : SET_IDS) {
            UpgradeCategory cat = categories.get(setId);
            if (cat == null) continue;
            if (requireItemInInventory && !holder.getInsertedItems().containsKey(setId)) {
                continue;
            }
            hasAnyInserted = true;
            int current = getActiveLevel(player, holder, setId);
            TierDefinition next = cat.getNextTier(current);
            if (next != null) {
                upgrades.put(cat, next);
                totalCost += next.cost();
            }
        }

        if (upgrades.isEmpty()) {
            if (requireItemInInventory && !hasAnyInserted) {
                sendPrefixed(player, "<red>Wrzuć najpierw swój set z ekwipunku do GUI, aby go ulepszyć!</red>");
            } else {
                sendMessage(player, "messages.max-level-reached");
            }
            player.playSound(player.getLocation(), soundError, 1f, 1f);
            return;
        }

        double balance = eco.getBalance(player);
        if (balance < totalCost) {
            double missing = totalCost - balance;
            String raw = plugin.getConfig().getString("messages.not-enough-money", "")
                    .replace("{missing}", TextUtil.formatMoney(missing, currencySymbol));
            sendPrefixed(player, raw);
            player.playSound(player.getLocation(), soundError, 1f, 1f);
            return;
        }

        eco.withdrawPlayer(player, totalCost);
        for (var entry : upgrades.entrySet()) {
            String catId = entry.getKey().id();
            setPlayerCategoryLevel(player, catId, entry.getValue().level());
            ItemStack inserted = holder.getInsertedItems().get(catId);
            if (inserted != null) {
                holder.getInsertedItems().put(catId, upgradeExistingItemStack(inserted, entry.getKey(), entry.getValue()));
            } else {
                applyTierItemToPlayer(player, entry.getKey(), entry.getValue());
            }
        }

        String raw = plugin.getConfig().getString("messages.upgrade-all-success", "")
                .replace("{count}", String.valueOf(upgrades.size()))
                .replace("{cost}", TextUtil.formatMoney(totalCost, currencySymbol));
        sendPrefixed(player, raw);
        player.playSound(player.getLocation(), soundSuccess, 1f, 1.2f);
        refreshGuiContents(player, holder);
    }

    private ItemStack upgradeExistingItemStack(ItemStack existing, UpgradeCategory category, TierDefinition tier) {
        ItemStack upgraded = buildTierItemStack(category, tier);
        if (preserveCustomEnchants && existing != null) {
            for (var oldEnch : existing.getEnchantments().entrySet()) {
                int current = upgraded.getEnchantmentLevel(oldEnch.getKey());
                if (oldEnch.getValue() > current) {
                    upgraded.addUnsafeEnchantment(oldEnch.getKey(), oldEnch.getValue());
                }
            }
        }
        return upgraded;
    }

    private void applyTierItemToPlayer(Player player, UpgradeCategory category, TierDefinition tier) {
        ItemStack upgraded = buildTierItemStack(category, tier);
        ItemStack[] contents = player.getInventory().getContents();

        for (int i = 0; i < contents.length; i++) {
            ItemStack item = contents[i];
            if (item == null || item.getType().isAir()) continue;
            ItemMeta meta = item.getItemMeta();
            if (meta == null) continue;

            String taggedCategory = meta.getPersistentDataContainer().get(tierKey, PersistentDataType.STRING);
            if (category.id().equals(taggedCategory)) {
                player.getInventory().setItem(i, upgradeExistingItemStack(item, category, tier));
                return;
            }
        }

        if (!requireItemInInventory) {
            giveOrDrop(player, upgraded);
        }
    }

    private ItemStack buildTierItemStack(UpgradeCategory category, TierDefinition tier) {
        ItemStack stack = new ItemStack(tier.material());
        ItemMeta meta = stack.getItemMeta();
        if (meta != null) {
            meta.displayName(TextUtil.mm(tier.name()));
            meta.setUnbreakable(tier.unbreakable());
            meta.getPersistentDataContainer().set(tierKey, PersistentDataType.STRING, category.id());
            meta.getPersistentDataContainer().set(levelKey, PersistentDataType.INTEGER, tier.level());
            stack.setItemMeta(meta);
        }
        for (var ench : tier.enchants().entrySet()) {
            stack.addUnsafeEnchantment(ench.getKey(), ench.getValue());
        }
        return stack;
    }

    private ItemStack buildCategoryIcon(Player player, UpgradeHolder holder, UpgradeCategory category) {
        ItemStack inserted = holder.getInsertedItems().get(category.id());
        int currentLevel = getActiveLevel(player, holder, category.id());
        TierDefinition current = category.getTier(currentLevel);
        TierDefinition next = category.getNextTier(currentLevel);

        ItemStack stack = inserted != null
                ? inserted.clone()
                : new ItemStack(current != null ? current.material() : Material.BARRIER);
        ItemMeta meta = stack.getItemMeta();
        if (meta == null) return stack;

        if (inserted == null) {
            String displayTitle = current != null ? current.name() : category.label();
            meta.displayName(TextUtil.mm(displayTitle));
        }

        List<Component> lore = new ArrayList<>();
        lore.add(TextUtil.mm("<gray>Kategoria: <white>" + category.label() + "</white></gray>"));
        lore.add(TextUtil.mm("<gray>Aktualny poziom: <yellow>" + currentLevel + " / " + category.tiers().size() + "</yellow></gray>"));
        if (inserted != null) {
            lore.add(TextUtil.mm("<aqua>✔ Włożono Twój przedmiot z ekwipunku</aqua>"));
        } else if (allowInsertCustomItems) {
            lore.add(TextUtil.mm("<gray>Kliknij przedmiot w swoim ekwipunku, aby go wrzucić</gray>"));
        }
        lore.add(Component.empty());

        if (next != null) {
            lore.add(TextUtil.mm("<gold>Następny poziom: <yellow>" + next.level() + "</yellow></gold>"));
            lore.add(TextUtil.mm("<gray>Koszt: <green>" + TextUtil.formatMoney(next.cost(), currencySymbol) + "</green></gray>"));
            lore.add(Component.empty());
            lore.add(TextUtil.mm("<yellow>▶ LPM: Ulepsz przedmiot</yellow>"));
        } else {
            lore.add(TextUtil.mm("<green><bold>✔ MAKSYMALNY POZIOM</bold></green>"));
        }

        if (inserted != null) {
            lore.add(TextUtil.mm("<gray>▶ PPM: Wyjmij przedmiot z powrotem</gray>"));
        }

        meta.lore(lore);
        meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES);
        stack.setItemMeta(meta);

        if (inserted == null && current != null) {
            for (var ench : current.enchants().entrySet()) {
                stack.addUnsafeEnchantment(ench.getKey(), ench.getValue());
            }
        }
        return stack;
    }

    private ItemStack buildUpgradeAllIcon(Player player, UpgradeHolder holder) {
        String label = guiConfig.getString("gui.special-slots.upgrade-all-set.name", "<gold><bold>ULEPSZ CAŁY SET</bold></gold>");
        Material mat = matchMaterial(guiConfig.getString("gui.special-slots.upgrade-all-set.material", "ANVIL"), Material.ANVIL);
        ItemStack stack = new ItemStack(mat);
        ItemMeta meta = stack.getItemMeta();
        if (meta == null) return stack;

        double totalCost = 0;
        int count = 0;
        for (String setId : SET_IDS) {
            UpgradeCategory cat = categories.get(setId);
            if (cat == null) continue;
            if (requireItemInInventory && !holder.getInsertedItems().containsKey(setId)) {
                continue;
            }
            TierDefinition next = cat.getNextTier(getActiveLevel(player, holder, setId));
            if (next != null) {
                totalCost += next.cost();
                count++;
            }
        }

        meta.displayName(TextUtil.mm(label));
        List<Component> lore = new ArrayList<>();
        if (count == 0) {
            lore.add(TextUtil.mm("<gray>Wrzuć elementy setu lub wszystkie są już na MAX!</gray>"));
        } else {
            lore.add(TextUtil.mm("<gray>Elementy do ulepszenia: <yellow>" + count + "</yellow></gray>"));
            lore.add(TextUtil.mm("<gray>Łączny koszt: <green>" + TextUtil.formatMoney(totalCost, currencySymbol) + "</green></gray>"));
            lore.add(Component.empty());
            lore.add(TextUtil.mm("<yellow>▶ Kliknij, aby ulepszyć cały set!</yellow>"));
        }
        meta.lore(lore);
        stack.setItemMeta(meta);
        return stack;
    }

    private ItemStack buildBalanceIcon(Player player) {
        String label = guiConfig.getString("gui.special-slots.balance-info.name", "<green><bold>TWOJE SALDO</bold></green>");
        Material mat = matchMaterial(guiConfig.getString("gui.special-slots.balance-info.material", "EMERALD"), Material.EMERALD);
        ItemStack stack = new ItemStack(mat);
        ItemMeta meta = stack.getItemMeta();
        if (meta == null) return stack;

        Economy eco = plugin.getEconomy();
        String balText = eco != null
                ? TextUtil.formatMoney(eco.getBalance(player), currencySymbol)
                : "Brak Vault";

        meta.displayName(TextUtil.mm(label));
        meta.lore(List.of(
                TextUtil.mm("<gray>Posiadane środki: <gold>" + balText + "</gold></gray>")
        ));
        stack.setItemMeta(meta);
        return stack;
    }

    private ItemStack buildCloseIcon() {
        String label = guiConfig.getString("gui.special-slots.close-menu.name", "<red><bold>ZAMKNIJ MENU</bold></red>");
        Material mat = matchMaterial(guiConfig.getString("gui.special-slots.close-menu.material", "BARRIER"), Material.BARRIER);
        ItemStack stack = new ItemStack(mat);
        ItemMeta meta = stack.getItemMeta();
        if (meta != null) {
            meta.displayName(TextUtil.mm(label));
            stack.setItemMeta(meta);
        }
        return stack;
    }

    private ItemStack createPane(Material mat) {
        ItemStack pane = new ItemStack(mat);
        ItemMeta meta = pane.getItemMeta();
        if (meta != null) {
            meta.displayName(Component.empty());
            pane.setItemMeta(meta);
        }
        return pane;
    }

    public String getCategoryAtSlot(int slot) {
        return slotToCategory.get(slot);
    }

    public int getUpgradeAllSlot() {
        return guiConfig.getInt("gui.special-slots.upgrade-all-set.slot", 31);
    }

    public int getCloseSlot() {
        return guiConfig.getInt("gui.special-slots.close-menu.slot", 44);
    }

    public void sendMessage(Player player, String path) {
        String raw = plugin.getConfig().getString(path, "");
        sendPrefixed(player, raw);
    }

    private void sendPrefixed(Player player, String message) {
        String prefix = plugin.getConfig().getString("messages.prefix", "");
        player.sendMessage(TextUtil.mm(prefix + message));
    }

    private Material matchMaterial(String name, Material fallback) {
        Material m = Material.matchMaterial(name);
        return m != null ? m : fallback;
    }

    private Sound parseSound(String name, Sound fallback) {
        try {
            return Sound.valueOf(name);
        } catch (IllegalArgumentException ex) {
            return fallback;
        }
    }
}
