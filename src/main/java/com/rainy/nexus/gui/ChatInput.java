package com.rainy.nexus.gui;

import com.rainy.nexus.RainyNexus;
import io.papermc.paper.event.player.AsyncChatEvent;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

/** Ask a player to type one chat line. The line never reaches public chat. */
public final class ChatInput implements Listener {

    private record Pending(Consumer<String> onInput, Runnable onCancel) {}

    private final RainyNexus plugin;
    private final Map<UUID, Pending> pending = new ConcurrentHashMap<>();

    public ChatInput(RainyNexus plugin) {
        this.plugin = plugin;
    }

    /** Call on the main thread. Callbacks also run on the main thread. */
    public void ask(Player p, String prompt, Consumer<String> onInput, Runnable onCancel) {
        pending.put(p.getUniqueId(), new Pending(onInput, onCancel));
        Bukkit.getScheduler().runTask(plugin, () -> p.closeInventory());
        p.sendMessage(plugin.msg(prompt + " &8(type &ccancel &8to abort)"));
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onChat(AsyncChatEvent e) {
        Pending pd = pending.remove(e.getPlayer().getUniqueId());
        if (pd == null) return;
        e.setCancelled(true);
        String text = PlainTextComponentSerializer.plainText().serialize(e.message()).trim();
        Bukkit.getScheduler().runTask(plugin, () -> {
            if (text.equalsIgnoreCase("cancel")) pd.onCancel().run();
            else pd.onInput().accept(text);
        });
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent e) {
        pending.remove(e.getPlayer().getUniqueId());
    }
}
