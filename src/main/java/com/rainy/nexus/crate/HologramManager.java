package com.rainy.nexus.crate;

import com.rainy.nexus.RainyNexus;
import com.rainy.nexus.util.Text;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.JoinConfiguration;
import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.TextDisplay;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.world.ChunkLoadEvent;
import org.bukkit.event.world.ChunkUnloadEvent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Floating text above crate blocks. Entities are NOT persistent: they are never saved
 * to the world, so a crash or a removed plugin leaves no orphan entities behind.
 * They are rebuilt on enable, reload and chunk load.
 *
 * mode "armor-stand"  : works for Bedrock players (Geyser). Default.
 * mode "text-display" : nicer on Java. Bedrock rendering not confirmed.
 */
public final class HologramManager implements Listener {

    private final RainyNexus plugin;
    private final CrateManager mgr;
    private final Map<String, List<Entity>> holos = new HashMap<>();

    HologramManager(RainyNexus plugin, CrateManager mgr) {
        this.plugin = plugin;
        this.mgr = mgr;
    }

    private boolean enabled() {
        return plugin.getConfig().getBoolean("holograms.enabled", true);
    }

    public void refreshAll() {
        removeAll();
        if (!enabled()) return;
        for (CrateManager.BlockRef r : mgr.crateBlocks()) {
            if (r.world().isChunkLoaded(r.x() >> 4, r.z() >> 4)) spawn(r);
        }
    }

    void spawn(CrateManager.BlockRef r) {
        if (!enabled()) return;
        remove(r.key());
        double dy = plugin.getConfig().getDouble("holograms.y-offset", 1.6);
        Location base = new Location(r.world(), r.x() + 0.5, r.y() + dy, r.z() + 0.5);
        holos.put(r.key(), build(base, r.crate()));
    }

    void remove(String key) {
        List<Entity> l = holos.remove(key);
        if (l != null) for (Entity e : l) if (e.isValid()) e.remove();
    }

    public void removeAll() {
        for (List<Entity> l : holos.values()) for (Entity e : l) if (e.isValid()) e.remove();
        holos.clear();
    }

    private List<Component> lines(Crate c) {
        List<String> raw = c.hologram().isEmpty()
                ? plugin.getConfig().getStringList("holograms.default-lines")
                : c.hologram();
        if (raw.isEmpty()) raw = List.of("{name}");
        List<Component> out = new ArrayList<>();
        for (String l : raw) {
            out.add(Text.raw(l.replace("{name}", c.displayName())
                    .replace("{rewards}", String.valueOf(c.rewards().size()))));
        }
        return out;
    }

    private List<Entity> build(Location base, Crate c) {
        List<Component> lines = lines(c);
        String mode = plugin.getConfig().getString("holograms.mode", "armor-stand");

        if (mode.equalsIgnoreCase("text-display")) {
            Component text = Component.join(JoinConfiguration.newlines(), lines);
            TextDisplay td = base.getWorld().spawn(base, TextDisplay.class, t -> {
                t.text(text);
                t.setBillboard(Display.Billboard.CENTER);
                t.setShadowed(true);
                t.setBackgroundColor(Color.fromARGB(90, 0, 0, 0));
                t.setViewRange(0.5f);
                t.setPersistent(false);
            });
            return new ArrayList<>(List.of(td));
        }

        List<Entity> out = new ArrayList<>();
        double gap = 0.27;
        for (int i = 0; i < lines.size(); i++) {
            Location l = base.clone().add(0, (lines.size() - 1 - i) * gap, 0);
            Component line = lines.get(i);
            out.add(base.getWorld().spawn(l, ArmorStand.class, a -> {
                a.setVisible(false);
                a.setMarker(true);
                a.setSmall(true);
                a.setGravity(false);
                a.setBasePlate(false);
                a.setInvulnerable(true);
                a.setSilent(true);
                a.setCustomNameVisible(true);
                a.customName(line);
                a.setPersistent(false);
            }));
        }
        return out;
    }

    @EventHandler
    public void onChunkLoad(ChunkLoadEvent e) {
        if (!enabled()) return;
        Chunk ch = e.getChunk();
        // next tick: do not spawn entities from inside the chunk load event
        Bukkit.getScheduler().runTask(plugin, () -> {
            if (!ch.isLoaded()) return;
            for (CrateManager.BlockRef r : mgr.crateBlocks()) {
                if (!r.world().equals(ch.getWorld()) || (r.x() >> 4) != ch.getX() || (r.z() >> 4) != ch.getZ()) continue;
                List<Entity> cur = holos.get(r.key());
                boolean alive = cur != null && !cur.isEmpty() && cur.stream().allMatch(Entity::isValid);
                if (!alive) spawn(r);
            }
        });
    }

    @EventHandler
    public void onChunkUnload(ChunkUnloadEvent e) {
        Chunk ch = e.getChunk();
        // non-persistent entities vanish with the chunk. Only drop our references.
        holos.entrySet().removeIf(en -> {
            if (en.getValue().isEmpty()) return true;
            Location loc = en.getValue().get(0).getLocation();
            return loc.getWorld().equals(ch.getWorld())
                    && (loc.getBlockX() >> 4) == ch.getX()
                    && (loc.getBlockZ() >> 4) == ch.getZ();
        });
    }
}
