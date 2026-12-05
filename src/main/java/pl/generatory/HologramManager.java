package pl.generatory;

import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.TextDisplay;

import java.util.Collection;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/**
 * Hologramy nad generatorami (TextDisplay) pokazujące czas do odnowienia.
 * Nie wymaga żadnego pluginu od hologramów. Encje nie są zapisywane w świecie.
 */
public class HologramManager {
    private static final MiniMessage MM = MiniMessage.miniMessage();
    private final GeneratoryPlugin plugin;
    private final Map<String, UUID> entities = new HashMap<>();

    public HologramManager(GeneratoryPlugin plugin) {
        this.plugin = plugin;
    }

    public void tick(Collection<Generator> gens) {
        for (Generator g : gens) update(g);
    }

    public void update(Generator g) {
        String key = g.name.toLowerCase(Locale.ROOT);
        if (!g.holo) {
            remove(g);
            return;
        }
        World w = Bukkit.getWorld(g.world);
        if (w == null) return;
        Location loc = g.holoLocation(w);
        if (!w.isChunkLoaded(loc.getBlockX() >> 4, loc.getBlockZ() >> 4)) {
            entities.remove(key); // encja zniknęła razem z chunkiem
            return;
        }

        UUID id = entities.get(key);
        Entity e = id == null ? null : Bukkit.getEntity(id);
        TextDisplay td;
        if (e instanceof TextDisplay existing && existing.isValid()) {
            td = existing;
        } else {
            td = w.spawn(loc, TextDisplay.class, d -> {
                d.setBillboard(Display.Billboard.CENTER);
                d.setAlignment(TextDisplay.TextAlignment.CENTER);
                d.setPersistent(false);
            });
            entities.put(key, td.getUniqueId());
        }
        td.text(MM.deserialize(text(g)));
    }

    private String text(Generator g) {
        if (plugin.gens().isRegenerating(g)) {
            return "<aqua><bold>" + g.name + "</bold><newline><green>Odnawianie...";
        }
        long s = Math.max(0, (g.nextReset - System.currentTimeMillis() + 999) / 1000);
        String t = s >= 60 ? (s / 60) + "m " + String.format("%02d", s % 60) + "s" : s + "s";
        return "<aqua><bold>" + g.name + "</bold><newline><gray>Odnowienie za: <yellow>" + t;
    }

    public void remove(Generator g) {
        UUID id = entities.remove(g.name.toLowerCase(Locale.ROOT));
        if (id == null) return;
        Entity e = Bukkit.getEntity(id);
        if (e != null) e.remove();
    }

    public void removeAll() {
        for (UUID id : entities.values()) {
            Entity e = Bukkit.getEntity(id);
            if (e != null) e.remove();
        }
        entities.clear();
    }
}
