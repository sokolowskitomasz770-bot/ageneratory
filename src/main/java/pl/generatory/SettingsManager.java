package pl.generatory;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.*;

public class SettingsManager {
    public enum Option {
        AUTO_SELL("Auto-sprzedaż", "Wykopane bloki sprzedają się od razu", false),
        AUTO_PICKUP("Auto-zbieranie", "Drop trafia prosto do ekwipunku", true),
        SOUND("Dźwięk", "Dźwięk po wykopaniu bloku", true),
        EARN_MSG("Komunikat o zarobku", "Pokazuje zarobek nad paskiem ekwipunku", true),
        FULL_WARN("Ostrzeżenie o pełnym eq", "Informuje, gdy ekwipunek jest pełny", true);

        public final String label;
        public final String desc;
        public final boolean def;

        Option(String label, String desc, boolean def) {
            this.label = label;
            this.desc = desc;
            this.def = def;
        }
    }

    private final GeneratoryPlugin plugin;
    private final File file;
    private final Map<UUID, Map<Option, Boolean>> data = new HashMap<>();

    public SettingsManager(GeneratoryPlugin plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "settings.yml");
    }

    public boolean get(UUID id, Option o) {
        Map<Option, Boolean> m = data.get(id);
        if (m == null) return o.def;
        return m.getOrDefault(o, o.def);
    }

    public boolean toggle(UUID id, Option o) {
        boolean now = !get(id, o);
        data.computeIfAbsent(id, k -> new EnumMap<>(Option.class)).put(o, now);
        return now;
    }

    public void load() {
        data.clear();
        if (!file.exists()) return;
        YamlConfiguration c = YamlConfiguration.loadConfiguration(file);
        for (String key : c.getKeys(false)) {
            UUID id;
            try {
                id = UUID.fromString(key);
            } catch (IllegalArgumentException ex) {
                continue;
            }
            ConfigurationSection s = c.getConfigurationSection(key);
            if (s == null) continue;
            Map<Option, Boolean> m = new EnumMap<>(Option.class);
            for (Option o : Option.values()) {
                if (s.contains(o.name())) m.put(o, s.getBoolean(o.name()));
            }
            data.put(id, m);
        }
    }

    public void save() {
        YamlConfiguration c = new YamlConfiguration();
        for (Map.Entry<UUID, Map<Option, Boolean>> e : data.entrySet()) {
            for (Map.Entry<Option, Boolean> o : e.getValue().entrySet()) {
                c.set(e.getKey() + "." + o.getKey().name(), o.getValue());
            }
        }
        try {
            plugin.getDataFolder().mkdirs();
            c.save(file);
        } catch (IOException ex) {
            plugin.getLogger().warning("Nie udało się zapisać settings.yml: " + ex.getMessage());
        }
    }
}
