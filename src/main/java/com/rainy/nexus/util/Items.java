package com.rainy.nexus.util;

import org.bukkit.Material;
import org.bukkit.block.CreatureSpawner;
import org.bukkit.entity.EntityType;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.BlockStateMeta;
import org.bukkit.inventory.meta.ItemMeta;
import net.kyori.adventure.text.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class Items {

    private Items() {}

    public static ItemStack make(Material m, int amount, String name, List<String> lore) {
        ItemStack it = new ItemStack(m, Math.max(1, amount));
        ItemMeta meta = it.getItemMeta();
        if (meta == null) return it;
        if (name != null) meta.displayName(Text.c(name));
        if (lore != null && !lore.isEmpty()) meta.lore(lore.stream().map(Text::c).toList());
        it.setItemMeta(meta);
        return it;
    }

    public static ItemStack addLore(ItemStack it, List<String> extra) {
        ItemMeta meta = it.getItemMeta();
        if (meta == null) return it;
        List<Component> lore = meta.lore() == null ? new ArrayList<>() : new ArrayList<>(meta.lore());
        for (String s : extra) lore.add(Text.c(s));
        meta.lore(lore);
        it.setItemMeta(meta);
        return it;
    }

    public static ItemStack glow(ItemStack it) {
        ItemMeta meta = it.getItemMeta();
        if (meta == null) return it;
        meta.setEnchantmentGlintOverride(true);
        it.setItemMeta(meta);
        return it;
    }

    public static ItemStack spawner(EntityType type) {
        ItemStack it = new ItemStack(Material.SPAWNER);
        if (it.getItemMeta() instanceof BlockStateMeta meta && meta.getBlockState() instanceof CreatureSpawner cs) {
            cs.setSpawnedType(type);
            meta.setBlockState(cs);
            meta.displayName(Text.c("&6" + pretty(type.name()) + " Spawner"));
            it.setItemMeta(meta);
        }
        return it;
    }

    /** ZOMBIFIED_PIGLIN -> Zombified Piglin */
    public static String pretty(String enumName) {
        StringBuilder sb = new StringBuilder();
        for (String part : enumName.toLowerCase(Locale.ROOT).split("_")) {
            if (part.isEmpty()) continue;
            if (sb.length() > 0) sb.append(' ');
            sb.append(Character.toUpperCase(part.charAt(0))).append(part.substring(1));
        }
        return sb.toString();
    }
}
