package com.rainy.nexus.crate;

import com.rainy.nexus.RainyNexus;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

/** Virtual keys, stored in keys.yml. Main-thread access only. Writes are async + atomic. */
public final class KeyStore {

    private final RainyNexus plugin;
    private final File file;
    private final Map<UUID, Map<String, Integer>> data = new HashMap<>();
    private final ExecutorService io = Executors.newSingleThreadExecutor();

    public KeyStore(RainyNexus plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "keys.yml");
        load();
    }

    private void load() {
        if (!file.exists()) return;
        YamlConfiguration y = YamlConfiguration.loadConfiguration(file);
        for (String uid : y.getKeys(false)) {
            ConfigurationSection cs = y.getConfigurationSection(uid);
            if (cs == null) continue;
            try {
                Map<String, Integer> m = new HashMap<>();
                for (String crate : cs.getKeys(false)) m.put(crate, cs.getInt(crate));
                data.put(UUID.fromString(uid), m);
            } catch (IllegalArgumentException ex) {
                plugin.getLogger().warning("keys.yml: bad uuid " + uid);
            }
        }
    }

    public int get(UUID u, String crate) {
        Map<String, Integer> m = data.get(u);
        return m == null ? 0 : m.getOrDefault(crate, 0);
    }

    public Map<String, Integer> all(UUID u) {
        return data.getOrDefault(u, Map.of());
    }

    public void add(UUID u, String crate, int n) {
        data.computeIfAbsent(u, k -> new HashMap<>()).merge(crate, n, Integer::sum);
        save();
    }

    public boolean take(UUID u, String crate, int n) {
        if (get(u, crate) < n) return false;
        data.get(u).merge(crate, -n, Integer::sum);
        save();
        return true;
    }

    private void save() {
        YamlConfiguration y = new YamlConfiguration();
        data.forEach((uid, m) -> m.forEach((crate, n) -> {
            if (n > 0) y.set(uid + "." + crate, n);
        }));
        String text = y.saveToString();
        io.execute(() -> {
            try {
                plugin.getDataFolder().mkdirs();
                Path tmp = file.toPath().resolveSibling("keys.yml.tmp");
                Files.writeString(tmp, text);
                Files.move(tmp, file.toPath(), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (IOException ex) {
                plugin.getLogger().severe("Could not save keys.yml: " + ex);
            }
        });
    }

    public void shutdown() {
        io.shutdown();
        try {
            io.awaitTermination(10, TimeUnit.SECONDS);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
        }
    }
}
