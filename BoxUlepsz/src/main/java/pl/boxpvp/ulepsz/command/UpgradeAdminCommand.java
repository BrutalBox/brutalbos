package pl.boxpvp.ulepsz.command;

import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.jetbrains.annotations.NotNull;
import pl.boxpvp.ulepsz.BoxUpgradePlugin;
import pl.boxpvp.ulepsz.manager.UpgradeManager;
import pl.boxpvp.ulepsz.util.TextUtil;

public final class UpgradeAdminCommand implements CommandExecutor {

    private final BoxUpgradePlugin plugin;
    private final UpgradeManager manager;

    public UpgradeAdminCommand(BoxUpgradePlugin plugin, UpgradeManager manager) {
        this.plugin = plugin;
        this.manager = manager;
    }

    @Override
    public boolean onCommand(
            @NotNull CommandSender sender,
            @NotNull Command command,
            @NotNull String label,
            @NotNull String[] args
    ) {
        if (args.length > 0 && args[0].equalsIgnoreCase("reload")) {
            manager.reload();
            String prefix = plugin.getConfig().getString("messages.prefix", "");
            String reloaded = plugin.getConfig().getString("messages.reloaded", "Przeładowano!");
            sender.sendMessage(TextUtil.mm(prefix + reloaded));
            return true;
        }
        sender.sendMessage(TextUtil.mm("<yellow>Użycie: /ulepszadmin reload</yellow>"));
        return true;
    }
}
