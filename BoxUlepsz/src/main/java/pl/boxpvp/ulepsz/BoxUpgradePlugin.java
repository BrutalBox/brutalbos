package pl.boxpvp.ulepsz;

import net.milkbowl.vault.economy.Economy;
import org.bukkit.plugin.RegisteredServiceProvider;
import org.bukkit.plugin.java.JavaPlugin;
import pl.boxpvp.ulepsz.command.UpgradeAdminCommand;
import pl.boxpvp.ulepsz.command.UpgradeCommand;
import pl.boxpvp.ulepsz.gui.UpgradeGuiListener;
import pl.boxpvp.ulepsz.manager.UpgradeManager;

import java.io.File;

public final class BoxUpgradePlugin extends JavaPlugin {

    private Economy economy;
    private UpgradeManager upgradeManager;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        saveGuiConfig();

        if (!setupEconomy()) {
            getLogger().warning("Nie znaleziono Vault lub pluginu ekonomii (np. EssentialsX)!");
            getLogger().warning("Ulepszenia za pieniądze nie będą działać do czasu instalacji Vault.");
        }

        this.upgradeManager = new UpgradeManager(this);
        this.upgradeManager.reload();

        var mainCmd = getCommand("ulepsz");
        if (mainCmd != null) {
            mainCmd.setExecutor(new UpgradeCommand(this, upgradeManager));
        }

        var adminCmd = getCommand("ulepszadmin");
        if (adminCmd != null) {
            adminCmd.setExecutor(new UpgradeAdminCommand(this, upgradeManager));
        }

        getServer().getPluginManager().registerEvents(
                new UpgradeGuiListener(this, upgradeManager),
                this
        );

        getLogger().info("BoxUlepsz uruchomiony na Paper 26.4 (Java " + Runtime.version().feature() + ")!");
    }

    public void saveGuiConfig() {
        File guiFile = new File(getDataFolder(), "gui.yml");
        if (!guiFile.exists()) {
            saveResource("gui.yml", false);
        }
    }

    private boolean setupEconomy() {
        if (getServer().getPluginManager().getPlugin("Vault") == null) {
            return false;
        }
        RegisteredServiceProvider<Economy> rsp = getServer()
                .getServicesManager()
                .getRegistration(Economy.class);
        if (rsp == null) {
            return false;
        }
        this.economy = rsp.getProvider();
        return this.economy != null;
    }

    public Economy getEconomy() {
        return economy;
    }

    public UpgradeManager getUpgradeManager() {
        return upgradeManager;
    }
}
