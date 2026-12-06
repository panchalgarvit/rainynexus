package com.rainy.nexus.crate;

import com.rainy.nexus.RainyNexus;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.block.Block;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class CrateCommand implements TabExecutor {

    private final RainyNexus plugin;
    private final CrateManager mgr;

    public CrateCommand(RainyNexus plugin, CrateManager mgr) {
        this.plugin = plugin;
        this.mgr = mgr;
    }

    private boolean admin(CommandSender s) {
        if (s.hasPermission("rainynexus.crates.admin")) return true;
        s.sendMessage(plugin.msg("&cNo permission."));
        return false;
    }

    @Override
    public boolean onCommand(CommandSender s, Command cmd, String label, String[] a) {
        if (a.length == 0) {
            s.sendMessage(plugin.msg("&7/crate &fpreview|give|set|remove|list|reload"));
            return true;
        }
        switch (a[0].toLowerCase(Locale.ROOT)) {
            case "list" -> {
                StringBuilder sb = new StringBuilder();
                mgr.crates().forEach(c -> sb.append(c.id()).append(' '));
                s.sendMessage(plugin.msg("&7Crates: &f" + sb));
            }
            case "preview" -> {
                if (!(s instanceof Player p)) {
                    s.sendMessage(plugin.msg("&cPlayers only."));
                    return true;
                }
                Crate c = a.length > 1 ? mgr.crate(a[1]) : null;
                if (c == null) {
                    s.sendMessage(plugin.msg("&cUsage: /crate preview <crate>"));
                    return true;
                }
                new PreviewMenu(c).open(p);
            }
            case "reload" -> {
                if (!admin(s)) return true;
                plugin.reloadConfig();
                mgr.load();
                s.sendMessage(plugin.msg("&aReloaded config.yml and crates.yml."));
            }
            case "give" -> {
                if (!admin(s)) return true;
                if (a.length < 3) {
                    s.sendMessage(plugin.msg("&cUsage: /crate give <player> <crate> [amount]"));
                    return true;
                }
                OfflinePlayer t = resolve(a[1]);
                Crate c = mgr.crate(a[2]);
                if (t == null) {
                    s.sendMessage(plugin.msg("&cUnknown player (never joined?)."));
                    return true;
                }
                if (c == null) {
                    s.sendMessage(plugin.msg("&cUnknown crate."));
                    return true;
                }
                int amt = 1;
                if (a.length > 3) {
                    try {
                        amt = Integer.parseInt(a[3]);
                    } catch (NumberFormatException ex) {
                        s.sendMessage(plugin.msg("&cAmount must be a number."));
                        return true;
                    }
                }
                if (amt < 1 || amt > 10000) {
                    s.sendMessage(plugin.msg("&cAmount must be 1-10000."));
                    return true;
                }
                mgr.addKeys(t.getUniqueId(), c.id(), amt);
                s.sendMessage(plugin.msg("&7Gave &f" + amt + "x " + c.displayName() + " &7key to &f" + a[1] + "&7."));
                Player on = t.getPlayer();
                if (on != null) on.sendMessage(plugin.msg("&7You got &f" + amt + "x " + c.displayName() + " &7key."));
            }
            case "set" -> {
                if (!admin(s)) return true;
                if (!(s instanceof Player p)) {
                    s.sendMessage(plugin.msg("&cPlayers only."));
                    return true;
                }
                Crate c = a.length > 1 ? mgr.crate(a[1]) : null;
                Block b = p.getTargetBlockExact(6);
                if (c == null || b == null) {
                    s.sendMessage(plugin.msg("&cUsage: /crate set <crate> while looking at a block."));
                    return true;
                }
                mgr.setBlock(b, c);
                s.sendMessage(plugin.msg("&aBlock is now a " + c.displayName() + "&a."));
            }
            case "remove" -> {
                if (!admin(s)) return true;
                if (!(s instanceof Player p)) {
                    s.sendMessage(plugin.msg("&cPlayers only."));
                    return true;
                }
                Block b = p.getTargetBlockExact(6);
                if (b != null && mgr.removeBlock(b)) s.sendMessage(plugin.msg("&aCrate block removed."));
                else s.sendMessage(plugin.msg("&cLook at a crate block."));
            }
            default -> s.sendMessage(plugin.msg("&cUnknown subcommand."));
        }
        return true;
    }

    private OfflinePlayer resolve(String name) {
        Player on = Bukkit.getPlayerExact(name);
        return on != null ? on : Bukkit.getOfflinePlayerIfCached(name);
    }

    @Override
    public List<String> onTabComplete(CommandSender s, Command cmd, String label, String[] a) {
        List<String> out = new ArrayList<>();
        if (a.length == 1) {
            out.addAll(List.of("preview", "give", "set", "remove", "list", "reload"));
        } else if (a.length == 2 && a[0].equalsIgnoreCase("give")) {
            Bukkit.getOnlinePlayers().forEach(p -> out.add(p.getName()));
        } else if ((a.length == 2 && (a[0].equalsIgnoreCase("set") || a[0].equalsIgnoreCase("preview")))
                || (a.length == 3 && a[0].equalsIgnoreCase("give"))) {
            mgr.crates().forEach(c -> out.add(c.id()));
        }
        String last = a[a.length - 1].toLowerCase(Locale.ROOT);
        out.removeIf(x -> !x.toLowerCase(Locale.ROOT).startsWith(last));
        return out;
    }
}
