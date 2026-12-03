package com.example.villagerreroll.command;

import com.example.villagerreroll.VillagerReroll;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class MainCommand implements TabExecutor {

    private final VillagerReroll plugin;

    public MainCommand(VillagerReroll plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 1 && args[0].equalsIgnoreCase("reload")) {
            if (!sender.hasPermission("villagerreroll.admin")) {
                sender.sendMessage("No permission.");
                return true;
            }
            plugin.reloadConfig();
            sender.sendMessage("VillagerReroll config reloaded.");
            return true;
        }
        sender.sendMessage("VillagerReroll v" + plugin.getDescription().getVersion());
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1 && sender.hasPermission("villagerreroll.admin")) {
            List<String> out = new ArrayList<>();
            if ("reload".startsWith(args[0].toLowerCase())) {
                out.add("reload");
            }
            return out;
        }
        return Collections.emptyList();
    }
}
