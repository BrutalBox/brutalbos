package pl.boxpvp.ulepsz.command;

import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import pl.boxpvp.ulepsz.BoxUpgradePlugin;
import pl.boxpvp.ulepsz.manager.UpgradeManager;
import pl.boxpvp.ulepsz.util.TextUtil;

public final class UpgradeCommand implements CommandExecutor {

    private final BoxUpgradePlugin plugin;
    private final UpgradeManager manager;

    public UpgradeCommand(BoxUpgradePlugin plugin, UpgradeManager manager) {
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
        if (!(sender instanceof Player player)) {
            String onlyPlayer = plugin.getConfig().getString("messages.only-player", "Tylko gracz!");
            sender.sendMessage(TextUtil.mm(onlyPlayer));
            return true;
        }

        manager.openGui(player);
        return true;
    }
}
