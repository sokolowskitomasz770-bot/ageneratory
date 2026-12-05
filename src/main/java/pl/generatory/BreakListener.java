package pl.generatory;

import net.kyori.adventure.text.minimessage.MiniMessage;
import net.milkbowl.vault.economy.Economy;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.inventory.ItemStack;

import java.util.Collection;
import java.util.Locale;
import java.util.UUID;

import static pl.generatory.SettingsManager.Option.*;

public class BreakListener implements Listener {
    private static final MiniMessage MM = MiniMessage.miniMessage();
    private final GeneratoryPlugin plugin;

    public BreakListener(GeneratoryPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBreak(BlockBreakEvent e) {
        Player p = e.getPlayer();
        Block b = e.getBlock();
        Generator g = plugin.gens().find(b.getLocation());
        if (g == null) return;
        if (p.getGameMode() == GameMode.CREATIVE && p.hasPermission("generatory.admin")) return;

        Material type = b.getType();
        if (!g.blocks.containsKey(type)) return;

        e.setDropItems(false);
        e.setExpToDrop(0);

        UUID id = p.getUniqueId();
        SettingsManager s = plugin.settings();
        Economy econ = plugin.econ();
        Double price = g.prices.get(type);

        if (s.get(id, AUTO_SELL) && econ != null && price != null) {
            econ.depositPlayer(p, price);
            if (s.get(id, EARN_MSG)) {
                p.sendActionBar(MM.deserialize("<green>+" + String.format(Locale.US, "%.2f", price) + "$"));
            }
        } else {
            Collection<ItemStack> drops = b.getDrops(p.getInventory().getItemInMainHand(), p);
            Location at = b.getLocation().add(0.5, 0.5, 0.5);
            if (s.get(id, AUTO_PICKUP)) {
                boolean full = false;
                for (ItemStack d : drops) {
                    for (ItemStack left : p.getInventory().addItem(d).values()) {
                        b.getWorld().dropItemNaturally(at, left);
                        full = true;
                    }
                }
                if (full && s.get(id, FULL_WARN)) {
                    p.sendActionBar(MM.deserialize("<red>Ekwipunek pełny!"));
                }
            } else {
                for (ItemStack d : drops) b.getWorld().dropItemNaturally(at, d);
            }
        }

        if (s.get(id, SOUND)) {
            p.playSound(p.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 0.4f, 1.4f);
        }
    }
}
