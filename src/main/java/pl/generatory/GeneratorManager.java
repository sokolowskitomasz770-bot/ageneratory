package pl.generatory;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.*;
import java.util.concurrent.ThreadLocalRandom;

public class GeneratorManager {
    private final GeneratoryPlugin plugin;
    private final File file;
    private final Map<String, Generator> map = new LinkedHashMap<>();
    private final Map<Generator, Long> regen = new HashMap<>();

    public GeneratorManager(GeneratoryPlugin plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "generators.yml");
    }

    public Collection<Generator> all() {
        return map.values();
    }

    public Generator get(String name) {
        return map.get(name.toLowerCase());
    }

    public void add(Generator g) {
        map.put(g.name.toLowerCase(), g);
        save();
    }

    public void delete(Generator g) {
        map.remove(g.name.toLowerCase());
        regen.remove(g);
        plugin.holo().remove(g);
        save();
    }

    public Generator find(Location l) {
        for (Generator g : map.values()) {
            if (g.contains(l)) return g;
        }
        return null;
    }

    public void regenNow(Generator g) {
        regen.putIfAbsent(g, 0L);
    }

    public boolean isRegenerating(Generator g) {
        return regen.containsKey(g);
    }

    public void load() {
        map.clear();
        if (!file.exists()) return;
        YamlConfiguration c = YamlConfiguration.loadConfiguration(file);
        ConfigurationSection root = c.getConfigurationSection("generators");
        if (root == null) return;
        for (String key : root.getKeys(false)) {
            ConfigurationSection s = root.getConfigurationSection(key);
            if (s == null) continue;
            Generator g = new Generator(key);
            g.world = s.getString("world");
            g.minX = s.getInt("minX");
            g.minY = s.getInt("minY");
            g.minZ = s.getInt("minZ");
            g.maxX = s.getInt("maxX");
            g.maxY = s.getInt("maxY");
            g.maxZ = s.getInt("maxZ");
            g.interval = Math.max(5, s.getInt("interval", 60));
            g.holo = s.getBoolean("holo", true);
            if (s.contains("hx")) {
                g.hx = s.getDouble("hx");
                g.hy = s.getDouble("hy");
                g.hz = s.getDouble("hz");
            }
            ConfigurationSection b = s.getConfigurationSection("blocks");
            if (b != null) {
                for (String k : b.getKeys(false)) {
                    Material m = Material.matchMaterial(k);
                    if (m != null) g.blocks.put(m, Math.max(1, b.getInt(k)));
                }
            }
            ConfigurationSection pr = s.getConfigurationSection("prices");
            if (pr != null) {
                for (String k : pr.getKeys(false)) {
                    Material m = Material.matchMaterial(k);
                    if (m != null) g.prices.put(m, pr.getDouble(k));
                }
            }
            g.nextReset = System.currentTimeMillis() + g.interval * 1000L;
            map.put(key.toLowerCase(), g);
        }
    }

    public void save() {
        YamlConfiguration c = new YamlConfiguration();
        for (Generator g : map.values()) {
            String p = "generators." + g.name + ".";
            c.set(p + "world", g.world);
            c.set(p + "minX", g.minX);
            c.set(p + "minY", g.minY);
            c.set(p + "minZ", g.minZ);
            c.set(p + "maxX", g.maxX);
            c.set(p + "maxY", g.maxY);
            c.set(p + "maxZ", g.maxZ);
            c.set(p + "interval", g.interval);
            c.set(p + "holo", g.holo);
            if (!Double.isNaN(g.hx)) {
                c.set(p + "hx", g.hx);
                c.set(p + "hy", g.hy);
                c.set(p + "hz", g.hz);
            }
            for (Map.Entry<Material, Integer> e : g.blocks.entrySet())
                c.set(p + "blocks." + e.getKey().name(), e.getValue());
            for (Map.Entry<Material, Double> e : g.prices.entrySet())
                c.set(p + "prices." + e.getKey().name(), e.getValue());
        }
        try {
            plugin.getDataFolder().mkdirs();
            c.save(file);
        } catch (IOException ex) {
            plugin.getLogger().warning("Nie udało się zapisać generators.yml: " + ex.getMessage());
        }
    }

    public void start() {
        Bukkit.getScheduler().runTaskTimer(plugin, this::timers, 20L, 20L);
        Bukkit.getScheduler().runTaskTimer(plugin, this::tickRegen, 1L, 1L);
    }

    private void timers() {
        long now = System.currentTimeMillis();
        for (Generator g : map.values()) {
            if (now >= g.nextReset) regen.putIfAbsent(g, 0L);
        }
        plugin.holo().tick(map.values());
    }

    private void tickRegen() {
        if (regen.isEmpty()) return;
        int batch = Math.max(100, plugin.getConfig().getInt("batch-per-tick", 3000));
        Random rnd = ThreadLocalRandom.current();
        Iterator<Map.Entry<Generator, Long>> it = regen.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<Generator, Long> e = it.next();
            Generator g = e.getKey();
            World w = Bukkit.getWorld(g.world);
            if (w == null) {
                g.nextReset = System.currentTimeMillis() + g.interval * 1000L;
                it.remove();
                continue;
            }
            long vol = g.volume();
            long idx = e.getValue();
            long end = Math.min(vol, idx + batch);
            int sx = g.maxX - g.minX + 1;
            int sz = g.maxZ - g.minZ + 1;
            for (; idx < end; idx++) {
                int ix = (int) (idx % sx);
                int iz = (int) ((idx / sx) % sz);
                int iy = (int) (idx / ((long) sx * sz));
                w.getBlockAt(g.minX + ix, g.minY + iy, g.minZ + iz).setType(g.random(rnd), false);
            }
            if (idx >= vol) {
                g.nextReset = System.currentTimeMillis() + g.interval * 1000L;
                it.remove();
            } else {
                e.setValue(idx);
            }
        }
    }
}
