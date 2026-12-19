package com.kedy;

import org.bukkit.command.PluginCommand;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * KedyPlugin ana sınıfı - Spigot 1.21.11
 */
public class KedyPlugin extends JavaPlugin implements Listener {

    private KedyManager kedyManager;

    @Override
    public void onEnable() {
        saveDefaultConfig();

        this.kedyManager = new KedyManager(this);
        this.kedyManager.startTask();

        PluginCommand kedyCmd = getCommand("kedy");
        if (kedyCmd != null) {
            KedyCommand executor = new KedyCommand(this, kedyManager);
            kedyCmd.setExecutor(executor);
            kedyCmd.setTabCompleter(executor);
        }

        getServer().getPluginManager().registerEvents(this, this);
        getLogger().info("KedyPlugin (Spigot 1.21.11) aktif! /kedy ile dev sarı kedini çağırabilirsin.");
    }

    @Override
    public void onDisable() {
        if (kedyManager != null) {
            kedyManager.removeAll();
        }
        getLogger().info("KedyPlugin kapatıldı ve tüm kediler temizlendi.");
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        if (kedyManager != null) {
            kedyManager.removeCat(event.getPlayer());
        }
    }
}
