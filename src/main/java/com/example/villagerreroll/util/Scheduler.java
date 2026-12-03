package com.example.villagerreroll.util;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.plugin.Plugin;

import java.lang.reflect.Method;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

/**
 * Runs tasks on the right thread for both Folia (region schedulers) and
 * Bukkit/Spigot/Paper/Purpur (main thread). Folia API is called through
 * reflection so the plugin compiles against the 1.16.5 API.
 */
public final class Scheduler {

    private static final boolean FOLIA = classExists("io.papermc.paper.threadedregions.RegionizedServer");

    private final Plugin plugin;

    public Scheduler(Plugin plugin) {
        this.plugin = plugin;
    }

    public static boolean isFolia() {
        return FOLIA;
    }

    /** Never access a merchant that has moved to another Folia region. */
    public boolean owns(Entity entity) {
        if (!FOLIA) return true;
        return (Boolean) invoke(Bukkit.getServer(), "isOwnedByCurrentRegion",
                new Class<?>[]{Entity.class}, entity);
    }

    /** Global/main-thread task. */
    public void run(Runnable task) {
        if (FOLIA) {
            invoke(globalScheduler(), "execute", new Class<?>[]{Plugin.class, Runnable.class}, plugin, task);
        } else {
            Bukkit.getScheduler().runTask(plugin, task);
        }
    }

    public void runLater(Runnable task, long delayTicks) {
        if (FOLIA) {
            invoke(globalScheduler(), "runDelayed",
                    new Class<?>[]{Plugin.class, Consumer.class, long.class},
                    plugin, (Consumer<Object>) t -> task.run(), Math.max(1, delayTicks));
        } else {
            Bukkit.getScheduler().runTaskLater(plugin, task, delayTicks);
        }
    }

    public void runTimer(Runnable task, long delayTicks, long periodTicks) {
        if (FOLIA) {
            invoke(globalScheduler(), "runAtFixedRate",
                    new Class<?>[]{Plugin.class, Consumer.class, long.class, long.class},
                    plugin, (Consumer<Object>) t -> task.run(), Math.max(1, delayTicks), Math.max(1, periodTicks));
        } else {
            Bukkit.getScheduler().runTaskTimer(plugin, task, delayTicks, periodTicks);
        }
    }

    /** Task on the thread owning this entity (use for anything touching the entity). */
    public void runAtEntity(Entity entity, Runnable task) {
        if (FOLIA) {
            Object scheduler = invoke(entity, "getScheduler", new Class<?>[0]);
            invoke(scheduler, "run", new Class<?>[]{Plugin.class, Consumer.class, Runnable.class},
                    plugin, (Consumer<Object>) t -> task.run(), null);
        } else {
            Bukkit.getScheduler().runTask(plugin, task);
        }
    }

    /** Task on the thread owning this location's region. */
    public void runAtLocation(Location location, Runnable task) {
        if (FOLIA) {
            Object scheduler = invoke(Bukkit.getServer(), "getRegionScheduler", new Class<?>[0]);
            invoke(scheduler, "execute", new Class<?>[]{Plugin.class, Location.class, Runnable.class},
                    plugin, location, task);
        } else {
            Bukkit.getScheduler().runTask(plugin, task);
        }
    }

    public void runAsync(Runnable task) {
        if (FOLIA) {
            Object scheduler = invoke(Bukkit.getServer(), "getAsyncScheduler", new Class<?>[0]);
            invoke(scheduler, "runNow", new Class<?>[]{Plugin.class, Consumer.class},
                    plugin, (Consumer<Object>) t -> task.run());
        } else {
            Bukkit.getScheduler().runTaskAsynchronously(plugin, task);
        }
    }

    public void cancelAll() {
        if (FOLIA) {
            invoke(globalScheduler(), "cancelTasks", new Class<?>[]{Plugin.class}, plugin);
            Object async = invoke(Bukkit.getServer(), "getAsyncScheduler", new Class<?>[0]);
            invoke(async, "cancelTasks", new Class<?>[]{Plugin.class}, plugin);
        } else {
            Bukkit.getScheduler().cancelTasks(plugin);
        }
    }

    private Object globalScheduler() {
        return invoke(Bukkit.getServer(), "getGlobalRegionScheduler", new Class<?>[0]);
    }

    private static Object invoke(Object target, String name, Class<?>[] types, Object... args) {
        try {
            Method method = target.getClass().getMethod(name, types);
            method.setAccessible(true);
            return method.invoke(target, args);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Folia scheduler call failed: " + name, e);
        }
    }

    private static boolean classExists(String name) {
        try {
            Class.forName(name);
            return true;
        } catch (ClassNotFoundException e) {
            return false;
        }
    }
}
