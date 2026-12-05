package pl.generatory;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.*;

import pl.generatory.SettingsManager.Option;

public class Menus implements Listener {
    private static final MiniMessage MM = MiniMessage.miniMessage();

    enum Type { LIST, EDIT, BLOCKS, PRICES, SETTINGS }

    static class Holder implements InventoryHolder {
        final Type type;
        final Generator gen;
        Inventory inv;

        Holder(Type type, Generator gen) {
            this.type = type;
            this.gen = gen;
        }

        @Override
        public Inventory getInventory() {
            return inv;
        }
    }

    record Pending(Generator gen, boolean prices) {}

    private final GeneratoryPlugin plugin;
    private final Map<UUID, Pending> pending = new HashMap<>();

    public Menus(GeneratoryPlugin plugin) {
        this.plugin = plugin;
    }

    // ---------- helpers ----------

    static ItemStack item(Material m, String name, String... lore) {
        ItemStack i = new ItemStack(m);
        ItemMeta meta = i.getItemMeta();
        meta.displayName(MM.deserialize(name).decoration(TextDecoration.ITALIC, false));
        if (lore.length > 0) {
            List<Component> l = new ArrayList<>();
            for (String s : lore) l.add(MM.deserialize(s).decoration(TextDecoration.ITALIC, false));
            meta.lore(l);
        }
        i.setItemMeta(meta);
        return i;
    }

    private static Material icon(Material m) {
        return m.isItem() && !m.isAir() ? m : Material.BARRIER;
    }

    private static String pretty(Material m) {
        return m.name().toLowerCase(Locale.ROOT).replace('_', ' ');
    }

    private Inventory make(Holder h, int size, String title) {
        Inventory inv = Bukkit.createInventory(h, size, MM.deserialize(title));
        h.inv = inv;
        return inv;
    }

    // ---------- open ----------

    public void openList(Player p) {
        Holder h = new Holder(Type.LIST, null);
        Inventory inv = make(h, 54, "<dark_gray>Generatory");
        int i = 0;
        for (Generator g : plugin.gens().all()) {
            if (i >= 45) break;
            Material ic = g.blocks.isEmpty() ? Material.STONE : icon(g.blocks.keySet().iterator().next());
            inv.setItem(i++, item(ic, "<aqua>" + g.name,
                    "<gray>Świat: <white>" + g.world,
                    "<gray>Rozmiar: <white>" + g.volume() + " bloków",
                    "<gray>Odnowienie co: <white>" + g.interval + "s",
                    "",
                    "<yellow>Kliknij, aby edytować"));
        }
        p.openInventory(inv);
    }

    public void openEdit(Player p, Generator g) {
        Holder h = new Holder(Type.EDIT, g);
        Inventory inv = make(h, 27, "<dark_gray>Generator: " + g.name);
        inv.setItem(10, item(Material.STONE, "<white>Bloki", "<gray>Skład i proporcje generatora"));
        inv.setItem(12, item(Material.GOLD_INGOT, "<gold>Cennik", "<gray>Ceny sprzedaży bloków"));
        fillInterval(inv, g);
        inv.setItem(16, item(Material.EMERALD, "<green>Odnów teraz", "<gray>Natychmiast odnawia generator"));
        fillHolo(inv, g);
        inv.setItem(18, item(Material.ARROW, "<gray>Wróć"));
        inv.setItem(22, item(Material.TNT, "<red>Usuń generator", "<gray>Shift + LPM, aby potwierdzić"));
        p.openInventory(inv);
    }

    private void fillInterval(Inventory inv, Generator g) {
        inv.setItem(14, item(Material.CLOCK, "<yellow>Czas odnowienia: <white>" + g.interval + "s",
                "<green>LPM<gray>: +10s", "<green>PPM<gray>: -10s",
                "<green>Shift+LPM<gray>: +60s", "<green>Shift+PPM<gray>: -60s"));
    }

    private void fillHolo(Inventory inv, Generator g) {
        inv.setItem(20, item(Material.NAME_TAG,
                "<yellow>Hologram: " + (g.holo ? "<green>włączony" : "<red>wyłączony"),
                "<gray>Pokazuje, za ile generator się odnowi",
                "",
                "<green>LPM<gray>: przenieś tu, gdzie stoisz",
                "<green>PPM<gray>: włącz / wyłącz",
                "<green>Shift+LPM<gray>: wróć do pozycji domyślnej"));
    }

    public void openBlocks(Player p, Generator g) {
        Holder h = new Holder(Type.BLOCKS, g);
        Inventory inv = make(h, 54, "<dark_gray>Bloki: " + g.name);
        int total = g.totalWeight();
        int i = 0;
        for (Map.Entry<Material, Integer> en : g.blocks.entrySet()) {
            if (i >= 45) break;
            double pct = total == 0 ? 0 : en.getValue() * 100.0 / total;
            inv.setItem(i++, item(icon(en.getKey()), "<white>" + pretty(en.getKey()),
                    "<gray>Proporcja: <yellow>" + String.format(Locale.US, "%.1f", pct) + "% <dark_gray>(" + en.getValue() + ")",
                    "",
                    "<green>LPM<gray>: +10", "<green>PPM<gray>: -10",
                    "<green>Shift+LPM<gray>: +1", "<green>Shift+PPM<gray>: usuń blok"));
        }
        inv.setItem(45, item(Material.ARROW, "<gray>Wróć"));
        inv.setItem(49, item(Material.LIME_DYE, "<green>Dodaj blok",
                "<gray>Kliknij, a następnie kliknij", "<gray>blok w swoim ekwipunku"));
        p.openInventory(inv);
    }

    public void openPrices(Player p, Generator g) {
        Holder h = new Holder(Type.PRICES, g);
        Inventory inv = make(h, 54, "<dark_gray>Cennik: " + g.name);
        int i = 0;
        for (Map.Entry<Material, Double> en : g.prices.entrySet()) {
            if (i >= 45) break;
            inv.setItem(i++, item(icon(en.getKey()), "<white>" + pretty(en.getKey()),
                    "<gray>Cena za blok: <gold>" + String.format(Locale.US, "%.2f", en.getValue()) + "$",
                    "",
                    "<green>LPM<gray>: +1", "<green>PPM<gray>: -1",
                    "<green>Shift+LPM<gray>: +10", "<green>Shift+PPM<gray>: -10",
                    "<green>Q<gray>: usuń z cennika"));
        }
        inv.setItem(45, item(Material.ARROW, "<gray>Wróć"));
        inv.setItem(49, item(Material.LIME_DYE, "<green>Dodaj blok",
                "<gray>Kliknij, a następnie kliknij", "<gray>blok w swoim ekwipunku"));
        p.openInventory(inv);
    }

    public void openSettings(Player p) {
        Holder h = new Holder(Type.SETTINGS, null);
        Inventory inv = make(h, 27, "<dark_gray>Ustawienia");
        fillSettings(inv, p);
        p.openInventory(inv);
    }

    private void fillSettings(Inventory inv, Player p) {
        Option[] opts = Option.values();
        for (int i = 0; i < opts.length; i++) {
            Option o = opts[i];
            boolean on = plugin.settings().get(p.getUniqueId(), o);
            inv.setItem(11 + i, item(on ? Material.LIME_DYE : Material.GRAY_DYE,
                    (on ? "<green>" : "<red>") + o.label,
                    "<gray>" + o.desc,
                    "",
                    on ? "<green>Włączone" : "<red>Wyłączone",
                    "<yellow>Kliknij, aby przełączyć"));
        }
    }

    // ---------- events ----------

    @EventHandler
    public void onDrag(InventoryDragEvent e) {
        if (e.getInventory().getHolder() instanceof Holder) e.setCancelled(true);
    }

    @EventHandler
    public void onClose(InventoryCloseEvent e) {
        if (e.getInventory().getHolder() instanceof Holder) {
            pending.remove(e.getPlayer().getUniqueId());
        }
    }

    @EventHandler
    public void onClick(InventoryClickEvent e) {
        if (!(e.getInventory().getHolder() instanceof Holder h)) return;
        e.setCancelled(true);
        if (!(e.getWhoClicked() instanceof Player p)) return;
        Inventory clicked = e.getClickedInventory();
        if (clicked == null) return;

        if (h.type != Type.SETTINGS && !p.hasPermission("generatory.admin")) {
            p.closeInventory();
            return;
        }

        if (clicked != e.getView().getTopInventory()) {
            handleBottom(p, e.getCurrentItem());
            return;
        }

        int slot = e.getSlot();
        ClickType ct = e.getClick();
        Generator g = h.gen;

        switch (h.type) {
            case LIST -> {
                List<Generator> list = new ArrayList<>(plugin.gens().all());
                if (slot >= 0 && slot < list.size() && slot < 45) openEdit(p, list.get(slot));
            }
            case EDIT -> {
                switch (slot) {
                    case 10 -> openBlocks(p, g);
                    case 12 -> openPrices(p, g);
                    case 14 -> {
                        int delta = switch (ct) {
                            case LEFT -> 10;
                            case RIGHT -> -10;
                            case SHIFT_LEFT -> 60;
                            case SHIFT_RIGHT -> -60;
                            default -> 0;
                        };
                        if (delta != 0) {
                            g.interval = Math.max(5, g.interval + delta);
                            g.nextReset = System.currentTimeMillis() + g.interval * 1000L;
                            plugin.gens().save();
                            fillInterval(h.inv, g);
                        }
                    }
                    case 16 -> {
                        plugin.gens().regenNow(g);
                        plugin.msg(p, "Generator <white>" + g.name + "<gray> jest odnawiany.");
                    }
                    case 20 -> {
                        switch (ct) {
                            case LEFT -> {
                                if (!p.getWorld().getName().equals(g.world)) {
                                    plugin.msg(p, "<red>Musisz stać w tym samym świecie co generator.");
                                    return;
                                }
                                Location l = p.getLocation();
                                g.hx = l.getX();
                                g.hy = l.getY() + 1.5;
                                g.hz = l.getZ();
                                g.holo = true;
                                plugin.msg(p, "Hologram przeniesiony tutaj.");
                            }
                            case RIGHT -> g.holo = !g.holo;
                            case SHIFT_LEFT -> {
                                g.hx = Double.NaN;
                                plugin.msg(p, "Hologram wrócił nad środek generatora.");
                            }
                            default -> { return; }
                        }
                        plugin.gens().save();
                        plugin.holo().remove(g);
                        plugin.holo().update(g);
                        fillHolo(h.inv, g);
                    }
                    case 18 -> openList(p);
                    case 22 -> {
                        if (ct == ClickType.SHIFT_LEFT) {
                            plugin.gens().delete(g);
                            plugin.msg(p, "Usunięto generator <white>" + g.name + "<gray>.");
                            openList(p);
                        }
                    }
                    default -> { }
                }
            }
            case BLOCKS -> {
                if (slot == 45) { openEdit(p, g); return; }
                if (slot == 49) {
                    pending.put(p.getUniqueId(), new Pending(g, false));
                    plugin.msg(p, "Kliknij blok w swoim ekwipunku, aby dodać go do generatora.");
                    return;
                }
                List<Material> keys = new ArrayList<>(g.blocks.keySet());
                if (slot < 0 || slot >= keys.size() || slot >= 45) return;
                Material m = keys.get(slot);
                int w = g.blocks.get(m);
                switch (ct) {
                    case LEFT -> g.blocks.put(m, Math.min(1000, w + 10));
                    case RIGHT -> g.blocks.put(m, Math.max(1, w - 10));
                    case SHIFT_LEFT -> g.blocks.put(m, Math.min(1000, w + 1));
                    case SHIFT_RIGHT -> g.blocks.remove(m);
                    default -> { return; }
                }
                plugin.gens().save();
                openBlocks(p, g);
            }
            case PRICES -> {
                if (slot == 45) { openEdit(p, g); return; }
                if (slot == 49) {
                    pending.put(p.getUniqueId(), new Pending(g, true));
                    plugin.msg(p, "Kliknij blok w swoim ekwipunku, aby dodać go do cennika.");
                    return;
                }
                List<Material> keys = new ArrayList<>(g.prices.keySet());
                if (slot < 0 || slot >= keys.size() || slot >= 45) return;
                Material m = keys.get(slot);
                double v = g.prices.get(m);
                switch (ct) {
                    case LEFT -> g.prices.put(m, v + 1);
                    case RIGHT -> g.prices.put(m, Math.max(0, v - 1));
                    case SHIFT_LEFT -> g.prices.put(m, v + 10);
                    case SHIFT_RIGHT -> g.prices.put(m, Math.max(0, v - 10));
                    case DROP, CONTROL_DROP -> g.prices.remove(m);
                    default -> { return; }
                }
                plugin.gens().save();
                openPrices(p, g);
            }
            case SETTINGS -> {
                Option[] opts = Option.values();
                int idx = slot - 11;
                if (idx < 0 || idx >= opts.length) return;
                plugin.settings().toggle(p.getUniqueId(), opts[idx]);
                plugin.settings().save();
                fillSettings(h.inv, p);
            }
        }
    }

    private void handleBottom(Player p, ItemStack clickedItem) {
        Pending pd = pending.get(p.getUniqueId());
        if (pd == null || clickedItem == null) return;
        Material m = clickedItem.getType();
        if (m.isAir() || !m.isBlock()) {
            plugin.msg(p, "To nie jest blok.");
            return;
        }
        pending.remove(p.getUniqueId());
        if (pd.prices()) {
            pd.gen().prices.putIfAbsent(m, 1.0);
            plugin.gens().save();
            openPrices(p, pd.gen());
        } else {
            pd.gen().blocks.putIfAbsent(m, 10);
            plugin.gens().save();
            openBlocks(p, pd.gen());
        }
    }
}
