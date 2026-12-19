package com.kedy;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;

import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Oyunculara ait aktif dev kedileri yönetir ve tek bir zamanlayıcı ile günceller.
 */
public class KedyManager {

    private final KedyPlugin plugin;
    private final Map<UUID, GiantCat> activeCats = new ConcurrentHashMap<>();
    private BukkitTask animationTask;

    public KedyManager(KedyPlugin plugin) {
        this.plugin = plugin;
    }

    public void startTask() {
        if (animationTask != null) {
            animationTask.cancel();
        }
        // Her 2 tick'te bir güncelle (istemcide akıcı interpolation ile 60+ FPS görünür)
        animationTask = Bukkit.getScheduler().runTaskTimer(plugin, this::tickAll, 2L, 2L);
    }

    private void tickAll() {
        Iterator<Map.Entry<UUID, GiantCat>> iterator = activeCats.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<UUID, GiantCat> entry = iterator.next();
            Player player = Bukkit.getPlayer(entry.getKey());
            GiantCat cat = entry.getValue();

            if (player == null || !player.isOnline() || !cat.isAlive()) {
                cat.remove();
                iterator.remove();
                continue;
            }
            cat.tick();
        }
    }

    public boolean hasCat(Player player) {
        return activeCats.containsKey(player.getUniqueId());
    }

    public void spawnCat(Player player) {
        removeCat(player);

        float voxelScale = (float) plugin.getConfig().getDouble("voxel-scale", 0.45);
        double orbitRadius = plugin.getConfig().getDouble("orbit-radius", 5.5);
        double orbitSpeed = plugin.getConfig().getDouble("orbit-speed", 0.055);
        boolean particles = plugin.getConfig().getBoolean("particles", true);
        boolean sounds = plugin.getConfig().getBoolean("sounds", true);

        GiantCat cat = new GiantCat(player, voxelScale, orbitRadius, orbitSpeed, particles, sounds);
        activeCats.put(player.getUniqueId(), cat);
    }

    public boolean removeCat(Player player) {
        GiantCat removed = activeCats.remove(player.getUniqueId());
        if (removed != null) {
            removed.remove();
            return true;
        }
        return false;
    }

    public void removeAll() {
        if (animationTask != null) {
            animationTask.cancel();
            animationTask = null;
        }
        for (GiantCat cat : activeCats.values()) {
            cat.remove();
        }
        activeCats.clear();
    }
}
