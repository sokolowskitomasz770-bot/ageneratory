package pl.generatory;

import net.kyori.adventure.text.minimessage.MiniMessage;
import net.milkbowl.vault.economy.Economy;
import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.command.CommandSender;
import org.bukkit.plugin.RegisteredServiceProvider;
import org.bukkit.plugin.java.JavaPlugin;

public class GeneratoryPlugin extends JavaPlugin {
    private GeneratorManager gens;
    private SettingsManager settings;
    private HologramManager holo;
    private WandListener wands;
    private Menus menus;
    private NamespacedKey wandKey;
    private Economy econ;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        wandKey = new NamespacedKey(this, "wand");
        gens = new GeneratorManager(this);
        settings = new SettingsManager(this);
        gens.load();
        settings.load();
        holo = new HologramManager(this);
        wands = new WandListener(this);
        menus = new Menus(this);

        Bukkit.getPluginManager().registerEvents(wands, this);
        Bukkit.getPluginManager().registerEvents(menus, this);
        Bukkit.getPluginManager().registerEvents(new BreakListener(this), this);

        Commands cmds = new Commands(this);
        getCommand("ageneratory").setExecutor(cmds);
        getCommand("ageneratory").setTabCompleter(cmds);
        getCommand("ustawienia").setExecutor(cmds);

        gens.start();

        if (econ() == null) {
            getLogger().warning("Nie znaleziono Vault/ekonomii - auto-sprzedaż nie będzie działać.");
        }
    }

    @Override
    public void onDisable() {
        if (holo != null) holo.removeAll();
        if (gens != null) gens.save();
        if (settings != null) settings.save();
    }

    public Economy econ() {
        if (econ == null) {
            RegisteredServiceProvider<Economy> rsp = getServer().getServicesManager().getRegistration(Economy.class);
            if (rsp != null) econ = rsp.getProvider();
        }
        return econ;
    }

    public void msg(CommandSender to, String text) {
        to.sendMessage(MiniMessage.miniMessage().deserialize("<dark_gray>[<aqua>Generatory</aqua>]</dark_gray> <gray>" + text));
    }

    public GeneratorManager gens() { return gens; }
    public SettingsManager settings() { return settings; }
    public HologramManager holo() { return holo; }
    public WandListener wands() { return wands; }
    public Menus menus() { return menus; }
    public NamespacedKey wandKey() { return wandKey; }
}
