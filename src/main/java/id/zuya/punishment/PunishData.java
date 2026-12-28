package id.zuya.punishment;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.util.*;

public final class PunishData {

    public static final class Entry {
        public final long time;
        public final String type;
        public final String reason;
        public final String staff;
        public final long until;

        public Entry(long time, String type, String reason, String staff, long until) {
            this.time = time; this.type = type; this.reason = reason; this.staff = staff; this.until = until;
        }
    }

    private final JavaPlugin plugin;
    private final File file;
    private final YamlConfiguration yaml;

    public PunishData(JavaPlugin plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "punishments.yml");
        this.yaml = YamlConfiguration.loadConfiguration(file);
    }

    public void save() {
        try { yaml.save(file); }
        catch (IOException e) { plugin.getLogger().severe("Gagal simpan punishments.yml: " + e.getMessage()); }
    }

    public boolean isBanned(UUID id) { return yaml.getBoolean(path(id) + ".ban.active", false); }
    public long banUntil(UUID id) { return yaml.getLong(path(id) + ".ban.until", 0L); }

    public void ban(UUID id, String name, String reason, String staff, long until) {
        yaml.set(path(id) + ".ban.active", true);
        yaml.set(path(id) + ".ban.reason", reason);
        yaml.set(path(id) + ".ban.staff", staff);
        yaml.set(path(id) + ".ban.until", until);
        addHistory(id, new Entry(System.currentTimeMillis(), until == 0 ? "BAN" : "TEMPBAN", reason, staff, until));
        save();
    }

    public void unban(UUID id, String staff) {
        yaml.set(path(id) + ".ban.active", false);
        yaml.set(path(id) + ".ban.until", 0L);
        addHistory(id, new Entry(System.currentTimeMillis(), "UNBAN", "-", staff, 0L));
        save();
    }

    public boolean isMuted(UUID id) {
        if (!yaml.getBoolean(path(id) + ".mute.active", false)) return false;
        long until = yaml.getLong(path(id) + ".mute.until", 0L);
        if (until > 0 && System.currentTimeMillis() > until) {
            yaml.set(path(id) + ".mute.active", false);
            save();
            return false;
        }
        return true;
    }

    public void mute(UUID id, String name, String reason, String staff, long until) {
        yaml.set(path(id) + ".mute.active", true);
        yaml.set(path(id) + ".mute.reason", reason);
        yaml.set(path(id) + ".mute.staff", staff);
        yaml.set(path(id) + ".mute.until", until);
        addHistory(id, new Entry(System.currentTimeMillis(), until == 0 ? "MUTE" : "TEMPMUTE", reason, staff, until));
        save();
    }

    public void unmute(UUID id, String staff) {
        yaml.set(path(id) + ".mute.active", false);
        yaml.set(path(id) + ".mute.until", 0L);
        addHistory(id, new Entry(System.currentTimeMillis(), "UNMUTE", "-", staff, 0L));
        save();
    }

    public void warn(UUID id, String name, String reason, String staff) {
        addHistory(id, new Entry(System.currentTimeMillis(), "WARN", reason, staff, 0L));
        save();
    }

    public void addHistory(UUID id, Entry e) {
        List<Map<String, Object>> list = new ArrayList<>();
        ConfigurationSection sec = yaml.getConfigurationSection(path(id) + ".history");
        if (sec != null) {
            for (String k : sec.getKeys(false)) {
                ConfigurationSection item = sec.getConfigurationSection(k);
                if (item == null) continue;
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("time", item.getLong("time"));
                m.put("type", item.getString("type"));
                m.put("reason", item.getString("reason"));
                m.put("staff", item.getString("staff"));
                m.put("until", item.getLong("until"));
                list.add(m);
            }
        }
        Map<String, Object> ne = new LinkedHashMap<>();
        ne.put("time", e.time); ne.put("type", e.type); ne.put("reason", e.reason);
        ne.put("staff", e.staff); ne.put("until", e.until);
        list.add(ne);

        int limit = plugin.getConfig().getInt("history-limit", 50);
        while (list.size() > limit) list.remove(0);

        yaml.set(path(id) + ".history", null);
        for (int i = 0; i < list.size(); i++) {
            Map<String, Object> m = list.get(i);
            String base = path(id) + ".history." + i + ".";
            yaml.set(base + "time", m.get("time"));
            yaml.set(base + "type", m.get("type"));
            yaml.set(base + "reason", m.get("reason"));
            yaml.set(base + "staff", m.get("staff"));
            yaml.set(base + "until", m.get("until"));
        }
    }

    public List<Entry> history(UUID id) {
        List<Entry> out = new ArrayList<>();
        ConfigurationSection sec = yaml.getConfigurationSection(path(id) + ".history");
        if (sec == null) return out;
        for (String k : sec.getKeys(false)) {
            ConfigurationSection item = sec.getConfigurationSection(k);
            if (item == null) continue;
            out.add(new Entry(
                item.getLong("time"),
                item.getString("type", "?"),
                item.getString("reason", "-"),
                item.getString("staff", "-"),
                item.getLong("until", 0L)
            ));
        }
        out.sort(Comparator.comparingLong(e -> e.time));
        return out;
    }

    private static String path(UUID id) { return "players." + id; }
}
