package com.rainy.nexus.util;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.Bukkit;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/** Startup banner. Art lives in resources/banner.txt so no Java escaping is needed. */
public final class Banner {

    private static final TextColor FROM = TextColor.color(0x0CD0FB);
    private static final TextColor TO = TextColor.color(0xFF81BE);

    private Banner() {}

    public static void print(JavaPlugin plugin) {
        List<String> lines = new ArrayList<>();
        try (InputStream in = plugin.getResource("banner.txt")) {
            if (in != null) {
                lines.addAll(new String(in.readAllBytes(), StandardCharsets.UTF_8).lines().toList());
            }
        } catch (IOException ex) {
            lines.add("RAINY");
        }
        lines.add("");
        lines.add("  RainyNexus v" + plugin.getPluginMeta().getVersion() + "  |  crafted by Rainy");
        lines.add("");

        int width = lines.stream().mapToInt(String::length).max().orElse(1);
        for (String line : lines) {
            Bukkit.getConsoleSender().sendMessage(gradient(line, width));
        }
    }

    private static Component gradient(String s, int width) {
        TextComponent.Builder b = Component.text();
        for (int i = 0; i < s.length(); i++) {
            float t = width <= 1 ? 0f : (float) i / (width - 1);
            b.append(Component.text(String.valueOf(s.charAt(i)), TextColor.lerp(t, FROM, TO)));
        }
        return b.build();
    }
}
