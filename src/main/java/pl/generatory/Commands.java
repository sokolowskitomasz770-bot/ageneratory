package pl.generatory;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;

public class Commands implements CommandExecutor, TabCompleter {
    private final GeneratoryPlugin plugin;

    public Commands(GeneratoryPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (!(sender instanceof Player p)) {
            sender.sendMessage("Tylko dla graczy.");
            return true;
        }

        if (cmd.getName().equalsIgnoreCase("ustawienia")) {
            plugin.menus().openSettings(p);
            return true;
        }

        if (!p.hasPermission("generatory.admin")) {
            plugin.msg(p, "<red>Brak uprawnień.");
            return true;
        }

        if (args.length == 0) {
            plugin.menus().openList(p);
            return true;
        }

        switch (args[0].toLowerCase()) {
            case "wand" -> {
                p.getInventory().addItem(plugin.wands().wand());
                plugin.msg(p, "Otrzymano różdżkę. LPM = punkt 1, PPM = punkt 2, potem <white>/ageneratory create <nazwa>");
            }
            case "create" -> {
                if (args.length < 2) {
                    plugin.msg(p, "Użycie: <white>/ageneratory create <nazwa>");
                    return true;
                }
                create(p, args[1]);
            }
            default -> plugin.msg(p, "Użycie: <white>/ageneratory [wand|create <nazwa>]");
        }
        return true;
    }

    private void create(Player p, String name) {
        if (!name.matches("[A-Za-z0-9_-]{1,24}")) {
            plugin.msg(p, "<red>Nazwa może mieć 1-24 znaków: litery, cyfry, _ i -.");
            return;
        }
        if (plugin.gens().get(name) != null) {
            plugin.msg(p, "<red>Generator o takiej nazwie już istnieje.");
            return;
        }
        Location[] sel = plugin.wands().selection(p.getUniqueId());
        if (sel == null || sel[0] == null || sel[1] == null) {
            plugin.msg(p, "<red>Najpierw zaznacz dwa punkty różdżką (<white>/ageneratory wand<red>).");
            return;
        }
        if (sel[0].getWorld() == null || !sel[0].getWorld().equals(sel[1].getWorld())) {
            plugin.msg(p, "<red>Punkty muszą być w tym samym świecie.");
            return;
        }

        Generator g = new Generator(name);
        g.world = sel[0].getWorld().getName();
        g.minX = Math.min(sel[0].getBlockX(), sel[1].getBlockX());
        g.minY = Math.min(sel[0].getBlockY(), sel[1].getBlockY());
        g.minZ = Math.min(sel[0].getBlockZ(), sel[1].getBlockZ());
        g.maxX = Math.max(sel[0].getBlockX(), sel[1].getBlockX());
        g.maxY = Math.max(sel[0].getBlockY(), sel[1].getBlockY());
        g.maxZ = Math.max(sel[0].getBlockZ(), sel[1].getBlockZ());

        long max = plugin.getConfig().getLong("max-volume", 500000);
        if (g.volume() > max) {
            plugin.msg(p, "<red>Obszar jest za duży (" + g.volume() + " bloków, limit " + max + ").");
            return;
        }

        g.blocks.put(Material.STONE, 100);
        g.nextReset = System.currentTimeMillis() + g.interval * 1000L;
        plugin.gens().add(g);
        plugin.gens().regenNow(g);
        plugin.msg(p, "Utworzono generator <white>" + name + "<gray> (" + g.volume() + " bloków). Edytuj go w <white>/ageneratory<gray>.");
        plugin.menus().openEdit(p, g);
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command cmd, String label, String[] args) {
        List<String> out = new ArrayList<>();
        if (cmd.getName().equalsIgnoreCase("ageneratory") && args.length == 1) {
            for (String s : List.of("wand", "create")) {
                if (s.startsWith(args[0].toLowerCase())) out.add(s);
            }
        }
        return out;
    }
}
