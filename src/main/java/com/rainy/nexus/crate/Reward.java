package com.rainy.nexus.crate;

import com.rainy.nexus.RainyNexus;
import com.rainy.nexus.util.Items;
import com.rainy.nexus.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.logging.Logger;

public record Reward(
        String id,
        String label,
        double weight,
        ItemStack icon,
        List<ItemStack> items,
        List<String> commands,
        EntityType spawner,
        Map<String, Integer> keys,
        boolean broadcast) {

    public void give(RainyNexus plugin, Player p) {
        for (ItemStack it : items) hand(p, it.clone());
        if (spawner != null) hand(p, Items.spawner(spawner));
        for (String c : commands) {
            Bukkit.dispatchCommand(Bukkit.getConsoleSender(), c.replace("{player}", p.getName()));
        }
        keys.forEach((crate, n) -> plugin.crates().addKeys(p.getUniqueId(), crate, n));
    }

    private static void hand(Player p, ItemStack it) {
        p.getInventory().addItem(it).values()
                .forEach(left -> p.getWorld().dropItemNaturally(p.getLocation(), left));
    }

    /**
     * Parse one reward. Returns null (with a console warning) when invalid.
     * Spawner rewards are refused unless allowSpawners is true.
     */
    static Reward parse(RainyNexus plugin, String crateId, boolean allowSpawners, String id, ConfigurationSection s) {
        Logger log = plugin.getLogger();
        String where = crateId + "/" + id;

        double weight = s.getDouble("chance", 1.0);
        if (weight <= 0) {
            log.warning("[" + where + "] chance must be > 0. Skipped.");
            return null;
        }

        List<ItemStack> items = new ArrayList<>();
        for (Map<?, ?> m : s.getMapList("items")) {
            Material mat = Material.matchMaterial(String.valueOf(m.get("material")));
            if (mat == null || mat.isAir()) {
                log.warning("[" + where + "] bad material " + m.get("material") + ". Skipped.");
                return null;
            }
            if (mat == Material.SPAWNER && !allowSpawners) {
                log.warning("[" + where + "] SPAWNER item outside the spawner crate. Skipped.");
                return null;
            }
            int amount = m.get("amount") instanceof Number n ? n.intValue() : 1;
            String name = m.get("name") instanceof String str ? str : null;
            List<String> lore = new ArrayList<>();
            if (m.get("lore") instanceof List<?> l) for (Object o : l) lore.add(String.valueOf(o));

            ItemStack it = Items.make(mat, amount, name, lore);
            if (m.get("enchants") instanceof Map<?, ?> em) {
                ItemMeta meta = it.getItemMeta();
                for (Map.Entry<?, ?> en : em.entrySet()) {
                    Enchantment ench = Registry.ENCHANTMENT.get(
                            NamespacedKey.minecraft(String.valueOf(en.getKey()).toLowerCase(Locale.ROOT)));
                    if (ench == null) {
                        log.warning("[" + where + "] unknown enchant " + en.getKey() + ". Ignored.");
                        continue;
                    }
                    int lvl = en.getValue() instanceof Number n2 ? Math.min(n2.intValue(), ench.getMaxLevel()) : 1;
                    meta.addEnchant(ench, Math.max(1, lvl), false);
                }
                it.setItemMeta(meta);
            }
            items.add(it);
        }

        EntityType spawnerType = null;
        String sp = s.getString("spawner");
        if (sp != null) {
            if (!allowSpawners) {
                log.warning("[" + where + "] spawner reward outside the spawner crate. Skipped.");
                return null;
            }
            try {
                spawnerType = EntityType.valueOf(sp.toUpperCase(Locale.ROOT));
            } catch (IllegalArgumentException ex) {
                log.warning("[" + where + "] unknown entity " + sp + ". Skipped.");
                return null;
            }
        }

        List<String> commands = s.getStringList("commands");
        if (!allowSpawners) {
            for (String c : commands) {
                if (c.toLowerCase(Locale.ROOT).contains("spawner")) {
                    log.warning("[" + where + "] command mentions spawner outside the spawner crate. Skipped.");
                    return null;
                }
            }
        }

        Map<String, Integer> keys = new HashMap<>();
        ConfigurationSection ks = s.getConfigurationSection("keys");
        if (ks != null) for (String k : ks.getKeys(false)) keys.put(k.toLowerCase(Locale.ROOT), Math.max(1, ks.getInt(k, 1)));

        if (items.isEmpty() && commands.isEmpty() && spawnerType == null && keys.isEmpty()) {
            log.warning("[" + where + "] reward gives nothing. Skipped.");
            return null;
        }

        String name = s.getString("name");
        ItemStack icon;
        String iconName = s.getString("icon");
        if (spawnerType != null) {
            icon = Items.spawner(spawnerType);
        } else if (iconName != null) {
            Material im = Material.matchMaterial(iconName);
            if (im == null || im.isAir()) {
                log.warning("[" + where + "] bad icon " + iconName + ". Skipped.");
                return null;
            }
            icon = new ItemStack(im);
        } else if (!items.isEmpty()) {
            icon = items.get(0).clone();
        } else {
            icon = new ItemStack(Material.CHEST);
        }
        if (name != null || !s.getStringList("lore").isEmpty()) {
            ItemMeta meta = icon.getItemMeta();
            if (name != null) meta.displayName(Text.c(name));
            List<String> lore = s.getStringList("lore");
            if (!lore.isEmpty()) meta.lore(lore.stream().map(Text::c).toList());
            icon.setItemMeta(meta);
        }

        String label = name != null ? name
                : spawnerType != null ? "&6" + Items.pretty(spawnerType.name()) + " Spawner"
                : id;

        return new Reward(id, label, weight, icon, items, commands, spawnerType, keys, s.getBoolean("broadcast", false));
    }
}
