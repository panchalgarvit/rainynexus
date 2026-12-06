package com.rainy.nexus.crate;

import com.rainy.nexus.RainyNexus;
import com.rainy.nexus.gui.Menu;
import com.rainy.nexus.util.Items;
import com.rainy.nexus.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.scheduler.BukkitTask;

import java.util.ArrayList;
import java.util.List;

/**
 * Roulette strip. Reward is rolled BEFORE the animation, so closing the GUI,
 * quitting, or a restart can never lose or change the prize. The key is taken
 * once, at open.
 */
public final class CrateAnimation extends Menu {

    private static final int STRIP = 34;
    private static final int WINDOW = 9;
    private static final int MAX_OFFSET = STRIP - WINDOW;

    private final RainyNexus plugin;
    private final CrateManager mgr;
    private final Player player;
    private final Crate crate;
    private final Reward winner;
    private final List<ItemStack> strip = new ArrayList<>(STRIP);

    private int offset = 0;
    private boolean done = false;
    private BukkitTask task;

    CrateAnimation(RainyNexus plugin, CrateManager mgr, Player player, Crate crate, Reward winner) {
        super(3, Text.raw(crate.displayName()));
        this.plugin = plugin;
        this.mgr = mgr;
        this.player = player;
        this.crate = crate;
        this.winner = winner;

        // winner lands in the centre slot (index 4 of the window) at the last offset
        for (int i = 0; i < STRIP; i++) {
            strip.add(i == STRIP - 5 ? winner.icon().clone() : crate.roll().icon().clone());
        }

        ItemStack filler = Items.make(Material.GRAY_STAINED_GLASS_PANE, 1, " ", null);
        for (int i = 0; i < 27; i++) set(i, filler.clone(), null);
        set(4, Items.make(Material.LIME_STAINED_GLASS_PANE, 1, "&a▼", null), null);
        set(22, Items.make(Material.LIME_STAINED_GLASS_PANE, 1, "&a▲", null), null);
    }

    void start() {
        open(player);
        tick();
    }

    private void tick() {
        if (done) return;
        for (int i = 0; i < WINDOW; i++) inv.setItem(9 + i, strip.get(offset + i).clone());
        player.playSound(player.getLocation(), "minecraft:block.note_block.hat", 0.6f, 1.3f);

        if (offset >= MAX_OFFSET) {
            task = Bukkit.getScheduler().runTaskLater(plugin, this::finish, 12L);
            return;
        }
        long delay = 2 + Math.round(8.0 * offset / MAX_OFFSET); // 2 ticks -> 10 ticks, slows down
        offset++;
        task = Bukkit.getScheduler().runTaskLater(plugin, this::tick, delay);
    }

    /** Safe to call more than once. Gives the reward exactly once. */
    void finish() {
        if (done) return;
        done = true;
        if (task != null) task.cancel();
        mgr.ended(player.getUniqueId());

        winner.give(plugin, player);
        inv.setItem(13, winner.icon().clone());

        player.sendMessage(plugin.msg("&7You won &f" + winner.label() + "&7!"));
        player.playSound(player.getLocation(), "minecraft:entity.player.levelup", 1f, 1f);
        if (winner.broadcast()) {
            Bukkit.broadcast(plugin.msg("&e" + player.getName() + " &7won &f" + winner.label()
                    + " &7from " + crate.displayName() + "&7!"));
        }

        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (player.isOnline() && player.getOpenInventory().getTopInventory().getHolder(false) == this) {
                player.closeInventory();
            }
        }, 30L);
    }

    @Override
    public void onClose(Player p) {
        if (!done) finish(); // closed early: prize now
    }
}
