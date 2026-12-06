package com.rainy.nexus.crate;

import com.rainy.nexus.RainyNexus;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public final class KeysCommand implements CommandExecutor {

    private final RainyNexus plugin;
    private final CrateManager mgr;

    public KeysCommand(RainyNexus plugin, CrateManager mgr) {
        this.plugin = plugin;
        this.mgr = mgr;
    }

    @Override
    public boolean onCommand(CommandSender s, Command cmd, String label, String[] a) {
        if (!(s instanceof Player p)) {
            s.sendMessage(plugin.msg("&cPlayers only."));
            return true;
        }
        s.sendMessage(plugin.msg("&7Your keys:"));
        for (Crate c : mgr.crates()) {
            s.sendMessage(plugin.msg(c.displayName() + " &8- &f" + mgr.keyCount(p.getUniqueId(), c.id())));
        }
        return true;
    }
}
