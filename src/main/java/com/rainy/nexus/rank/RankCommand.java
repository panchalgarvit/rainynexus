package com.rainy.nexus.rank;

import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public final class RankCommand implements CommandExecutor {

    private final RankModule m;

    RankCommand(RankModule m) {
        this.m = m;
    }

    @Override
    public boolean onCommand(CommandSender s, Command cmd, String label, String[] a) {
        if (!(s instanceof Player p)) {
            s.sendMessage("Players only.");
            return true;
        }
        if (!p.hasPermission("rainynexus.ranks.editor")) {
            p.sendMessage(m.plugin().msg("&cNo permission."));
            return true;
        }
        if (a.length > 0 && a[0].equalsIgnoreCase("setup")) {
            m.setupDefaults(p, () -> new RankListMenu(m, p, 0).open(p));
            return true;
        }
        new RankListMenu(m, p, 0).open(p);
        return true;
    }
}
