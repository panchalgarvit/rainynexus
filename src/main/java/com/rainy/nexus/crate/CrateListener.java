package com.rainy.nexus.crate;

import com.rainy.nexus.RainyNexus;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockExplodeEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.EquipmentSlot;

public final class CrateListener implements Listener {

    private final RainyNexus plugin;
    private final CrateManager mgr;

    public CrateListener(RainyNexus plugin, CrateManager mgr) {
        this.plugin = plugin;
        this.mgr = mgr;
    }

    @EventHandler
    public void onInteract(PlayerInteractEvent e) {
        if (e.getHand() != EquipmentSlot.HAND) return;
        Block b = e.getClickedBlock();
        if (b == null) return;
        Action a = e.getAction();
        if (a != Action.RIGHT_CLICK_BLOCK && a != Action.LEFT_CLICK_BLOCK) return;
        Crate crate = mgr.crateAt(b);
        if (crate == null) return;

        e.setCancelled(true);
        Player p = e.getPlayer();
        if (!p.hasPermission("rainynexus.crates.use")) return;
        if (a == Action.RIGHT_CLICK_BLOCK) mgr.open(p, crate);
        else new PreviewMenu(crate).open(p);
    }

    @EventHandler
    public void onBreak(BlockBreakEvent e) {
        if (mgr.crateAt(e.getBlock()) == null) return;
        e.setCancelled(true);
        e.getPlayer().sendMessage(plugin.msg("&cUse &f/crate remove &cwhile looking at it."));
    }

    @EventHandler
    public void onExplode(EntityExplodeEvent e) {
        e.blockList().removeIf(b -> mgr.crateAt(b) != null);
    }

    @EventHandler
    public void onBlockExplode(BlockExplodeEvent e) {
        e.blockList().removeIf(b -> mgr.crateAt(b) != null);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent e) {
        mgr.finishFor(e.getPlayer().getUniqueId());
    }
}
