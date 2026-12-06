package com.rainy.nexus.crate;

import com.rainy.nexus.RainyNexus;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

public final class CrateManager {

    private final RainyNexus plugin;
    private final Map<String, Crate> crates = new LinkedHashMap<>();
    private final Map<String, String> blocks = new HashMap<>(); // "world;x;y;z" -> crate id
    private final Map<UUID, CrateAnimation> active = new HashMap<>();
    private final KeyStore keys;
    private final File blocksFile;
    private final HologramManager holograms;

    /** A registered crate block. */
    public record BlockRef(World world, int x, int y, int z, Crate crate) {
        public String key() {
            return world.getName() + ";" + x + ";" + y + ";" + z;
        }
    }

    public CrateManager(RainyNexus plugin) {
        this.plugin = plugin;
        this.keys = new KeyStore(plugin);
        this.holograms = new HologramManager(plugin, this);
        this.blocksFile = new File(plugin.getDataFolder(), "blocks.yml");
        loadBlocks();
    }

    // ---------- config ----------

    public void load() {
        File f = new File(plugin.getDataFolder(), "crates.yml");
        if (!f.exists()) plugin.saveResource("crates.yml", false);
        YamlConfiguration y = YamlConfiguration.loadConfiguration(f);
        crates.clear();

        ConfigurationSection root = y.getConfigurationSection("crates");
        if (root == null) {
            plugin.getLogger().warning("crates.yml has no 'crates' section.");
            return;
        }

        boolean spawnerCrateTaken = false;
        for (String id : root.getKeys(false)) {
            ConfigurationSection cs = root.getConfigurationSection(id);
            if (cs == null) continue;
            if (!id.matches("[a-z0-9_]+")) {
                plugin.getLogger().warning("Crate id '" + id + "' invalid (a-z 0-9 _). Skipped.");
                continue;
            }

            boolean allow = cs.getBoolean("allow-spawners", false);
            if (allow && spawnerCrateTaken) {
                plugin.getLogger().warning("[" + id + "] second allow-spawners crate. Spawner rewards here will be skipped.");
                allow = false;
            }
            if (allow) spawnerCrateTaken = true;

            List<Reward> rewards = new ArrayList<>();
            ConfigurationSection rs = cs.getConfigurationSection("rewards");
            if (rs != null) {
                for (String rid : rs.getKeys(false)) {
                    ConfigurationSection r = rs.getConfigurationSection(rid);
                    if (r == null) continue;
                    Reward reward = Reward.parse(plugin, id, allow, rid, r);
                    if (reward != null) rewards.add(reward);
                }
            }
            if (rewards.isEmpty()) {
                plugin.getLogger().warning("[" + id + "] no valid rewards. Crate skipped.");
                continue;
            }

            Material icon = Material.matchMaterial(cs.getString("icon", "CHEST"));
            double total = rewards.stream().mapToDouble(Reward::weight).sum();
            crates.put(id, new Crate(id, cs.getString("display-name", id), icon == null ? Material.CHEST : icon,
                    allow, List.copyOf(rewards), total, cs.getStringList("hologram")));
        }
        plugin.getLogger().info("Loaded " + crates.size() + " crates.");
        holograms.refreshAll();
    }

    public Crate crate(String id) {
        return id == null ? null : crates.get(id.toLowerCase(Locale.ROOT));
    }

    public HologramManager holograms() {
        return holograms;
    }

    public List<BlockRef> crateBlocks() {
        List<BlockRef> out = new ArrayList<>();
        blocks.forEach((k, cid) -> {
            Crate c = crates.get(cid);
            String[] p = k.split(";");
            if (c == null || p.length != 4) return;
            World w = Bukkit.getWorld(p[0]);
            if (w == null) return;
            try {
                out.add(new BlockRef(w, Integer.parseInt(p[1]), Integer.parseInt(p[2]), Integer.parseInt(p[3]), c));
            } catch (NumberFormatException ignored) {
                // bad line in blocks.yml, skip
            }
        });
        return out;
    }

    public Collection<Crate> crates() {
        return crates.values();
    }

    // ---------- crate blocks ----------

    private static String key(Block b) {
        return b.getWorld().getName() + ";" + b.getX() + ";" + b.getY() + ";" + b.getZ();
    }

    public Crate crateAt(Block b) {
        String id = blocks.get(key(b));
        return id == null ? null : crates.get(id);
    }

    public void setBlock(Block b, Crate c) {
        blocks.put(key(b), c.id());
        saveBlocks();
        holograms.spawn(new BlockRef(b.getWorld(), b.getX(), b.getY(), b.getZ(), c));
    }

    public boolean removeBlock(Block b) {
        boolean had = blocks.remove(key(b)) != null;
        if (had) {
            saveBlocks();
            holograms.remove(key(b));
        }
        return had;
    }

    private void loadBlocks() {
        if (!blocksFile.exists()) return;
        YamlConfiguration y = YamlConfiguration.loadConfiguration(blocksFile);
        for (String line : y.getStringList("blocks")) {
            int i = line.lastIndexOf('|');
            if (i > 0) blocks.put(line.substring(0, i), line.substring(i + 1));
        }
    }

    private void saveBlocks() {
        YamlConfiguration y = new YamlConfiguration();
        List<String> out = new ArrayList<>();
        blocks.forEach((k, v) -> out.add(k + "|" + v));
        y.set("blocks", out);
        try {
            plugin.getDataFolder().mkdirs();
            y.save(blocksFile);
        } catch (IOException ex) {
            plugin.getLogger().severe("Could not save blocks.yml: " + ex);
        }
    }

    // ---------- keys ----------

    public int keyCount(UUID u, String crate) {
        return keys.get(u, crate);
    }

    public Map<String, Integer> keysOf(UUID u) {
        return keys.all(u);
    }

    public void addKeys(UUID u, String crate, int n) {
        keys.add(u, crate, n);
    }

    // ---------- opening ----------

    public void open(Player p, Crate crate) {
        UUID id = p.getUniqueId();
        if (active.containsKey(id)) {
            p.sendMessage(plugin.msg("&cFinish your current crate first."));
            return;
        }
        if (!keys.take(id, crate.id(), 1)) {
            p.sendMessage(plugin.msg("&cYou need a key for " + crate.displayName() + "&c."));
            p.playSound(p.getLocation(), "minecraft:entity.villager.no", 1f, 1f);
            return;
        }
        try {
            Reward win = crate.roll();
            CrateAnimation anim = new CrateAnimation(plugin, this, p, crate, win);
            active.put(id, anim);
            anim.start();
        } catch (RuntimeException ex) {
            active.remove(id);
            keys.add(id, crate.id(), 1); // refund
            plugin.getLogger().severe("Crate open failed, key refunded: " + ex);
            p.sendMessage(plugin.msg("&cSomething broke. Your key was refunded."));
        }
    }

    void ended(UUID id) {
        active.remove(id);
    }

    /** Skip the animation and hand out the reward now (player quit, shutdown). */
    public void finishFor(UUID id) {
        CrateAnimation a = active.get(id);
        if (a != null) a.finish();
    }

    public void shutdown() {
        for (CrateAnimation a : new ArrayList<>(active.values())) a.finish();
        holograms.removeAll();
        keys.shutdown();
    }
}
