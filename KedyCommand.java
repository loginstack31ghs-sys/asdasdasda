package com.kedy;

import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * /kedy komutunu ve alt komutlarını (gel, git, reload) işler.
 */
public class KedyCommand implements CommandExecutor, TabCompleter {

    private final KedyPlugin plugin;
    private final KedyManager manager;

    public KedyCommand(KedyPlugin plugin, KedyManager manager) {
        this.plugin = plugin;
        this.manager = manager;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length > 0 && args[0].equalsIgnoreCase("reload")) {
            if (!sender.hasPermission("kedy.reload")) {
                sender.sendMessage(ChatColor.RED + "Bunun için yetkin yok!");
                return true;
            }
            plugin.reloadConfig();
            sender.sendMessage(ChatColor.GOLD + "✦ " + ChatColor.YELLOW + "KedyPlugin ayarları yenilendi!");
            return true;
        }

        if (!(sender instanceof Player player)) {
            sender.sendMessage(ChatColor.RED + "Bu komutu sadece oyuncular kullanabilir!");
            return true;
        }

        if (!player.hasPermission("kedy.use")) {
            player.sendMessage(ChatColor.RED + "Bu komutu kullanmak için yetkin yok!");
            return true;
        }

        if (args.length == 0) {
            // Aç / Kapat (Toggle)
            if (manager.hasCat(player)) {
                manager.removeCat(player);
                player.sendMessage(ChatColor.GOLD + "✦ " + ChatColor.YELLOW + "Sarı kedin mırlayarak uzaklaştı...");
            } else {
                manager.spawnCat(player);
                player.sendMessage(ChatColor.GOLD + "✦ " + ChatColor.YELLOW + "Miyav! " + ChatColor.WHITE + "Sarı renk geçişli dev kedin geldi!");
            }
            return true;
        }

        String sub = args[0].toLowerCase();
        switch (sub) {
            case "gel", "spawn", "ac", "aç" -> {
                manager.spawnCat(player);
                player.sendMessage(ChatColor.GOLD + "✦ " + ChatColor.YELLOW + "Miyav! " + ChatColor.WHITE + "Dev kedin etrafında cilveli cilveli dolaşıyor!");
            }
            case "git", "sil", "kapat", "remove" -> {
                if (manager.removeCat(player)) {
                    player.sendMessage(ChatColor.GOLD + "✦ " + ChatColor.YELLOW + "Kedin şimdilik gitti, tekrar çağırmak için " + ChatColor.WHITE + "/kedy");
                } else {
                    player.sendMessage(ChatColor.YELLOW + "Zaten aktif bir kedin yok!");
                }
            }
            default -> player.sendMessage(ChatColor.YELLOW + "Kullanım: " + ChatColor.WHITE + "/kedy [gel|git|reload]");
        }

        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) {
            List<String> options = new ArrayList<>(Arrays.asList("gel", "git"));
            if (sender.hasPermission("kedy.reload")) {
                options.add("reload");
            }
            List<String> filtered = new ArrayList<>();
            String prefix = args[0].toLowerCase();
            for (String opt : options) {
                if (opt.startsWith(prefix)) {
                    filtered.add(opt);
                }
            }
            return filtered;
        }
        return List.of();
    }
}
