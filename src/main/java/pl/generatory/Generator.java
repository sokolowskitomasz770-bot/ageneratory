package pl.generatory;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Random;

public class Generator {
    public final String name;
    public String world;
    public int minX, minY, minZ, maxX, maxY, maxZ;
    public final Map<Material, Integer> blocks = new LinkedHashMap<>();
    public final Map<Material, Double> prices = new LinkedHashMap<>();
    public int interval = 60;
    public long nextReset;
    /** Hologram z odliczaniem do odnowienia. */
    public boolean holo = true;
    /** Własna pozycja hologramu (NaN = domyślnie nad środkiem generatora). */
    public double hx = Double.NaN, hy, hz;

    public Generator(String name) {
        this.name = name;
    }

    public boolean contains(Location l) {
        return l.getWorld() != null && l.getWorld().getName().equals(world)
                && l.getBlockX() >= minX && l.getBlockX() <= maxX
                && l.getBlockY() >= minY && l.getBlockY() <= maxY
                && l.getBlockZ() >= minZ && l.getBlockZ() <= maxZ;
    }

    public long volume() {
        return (long) (maxX - minX + 1) * (maxY - minY + 1) * (maxZ - minZ + 1);
    }

    public int totalWeight() {
        int t = 0;
        for (int w : blocks.values()) t += w;
        return t;
    }

    public Location holoLocation(World w) {
        if (!Double.isNaN(hx)) return new Location(w, hx, hy, hz);
        return new Location(w, (minX + maxX) / 2.0 + 0.5, maxY + 2.0, (minZ + maxZ) / 2.0 + 0.5);
    }

    public Material random(Random r) {
        int total = totalWeight();
        if (total <= 0) return Material.STONE;
        int roll = r.nextInt(total);
        for (Map.Entry<Material, Integer> e : blocks.entrySet()) {
            roll -= e.getValue();
            if (roll < 0) return e.getKey();
        }
        return Material.STONE;
    }
}
