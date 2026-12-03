package com.example.villagerreroll;

import com.example.villagerreroll.command.MainCommand;
import com.example.villagerreroll.listener.ResourcePackListener;
import com.example.villagerreroll.listener.VillagerListener;
import com.example.villagerreroll.util.Scheduler;
import com.example.villagerreroll.util.TradeReroll;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.concurrent.ConcurrentHashMap;
import java.util.Map;
import java.util.UUID;

public final class VillagerReroll extends JavaPlugin {

    private Scheduler scheduler;
    private TradeReroll trades;
    private final Map<UUID, Long> cooldowns = new ConcurrentHashMap<>();

    @Override
    public void onEnable() {
        saveDefaultConfig();
        reloadConfig();

        scheduler = new Scheduler(this);
        trades = new TradeReroll(this);

        PluginCommand command = getCommand("villagerreroll");
        if (command != null) {
            MainCommand executor = new MainCommand(this);
            command.setExecutor(executor);
            command.setTabCompleter(executor);
        }

        getServer().getPluginManager().registerEvents(new VillagerListener(this), this);
        getServer().getPluginManager().registerEvents(new ResourcePackListener(this), this);

        getLogger().info("Enabled (" + (Scheduler.isFolia() ? "Folia" : "Bukkit") + " scheduler)");
        getLogger().info("Reroll cost: " + getConfig().getInt("reroll-cost", 1) + " emerald(s)");
    }

    @Override
    public void onDisable() {
        if (scheduler != null) {
            scheduler.cancelAll();
        }
        cooldowns.clear();
    }

    public Scheduler scheduler() {
        return scheduler;
    }

    public TradeReroll trades() {
        return trades;
    }

    public Map<UUID, Long> cooldowns() {
        return cooldowns;
    }
}
