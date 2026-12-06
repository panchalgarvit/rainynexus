package com.rainy.nexus.rank;

import com.rainy.nexus.gui.Menu;
import com.rainy.nexus.util.Items;
import com.rainy.nexus.util.Text;
import net.luckperms.api.model.group.Group;
import net.luckperms.api.node.NodeType;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;

import java.util.List;

public final class GroupMenu extends Menu {

    public GroupMenu(RankModule m, Player viewer, String name) {
        super(5, Text.raw("&8Group: &f" + name));

        Group g = m.lp().getGroupManager().getGroup(name);
        if (g == null) {
            set(22, Items.make(Material.BARRIER, 1, "&cGroup not found", List.of("&7Click to go back")),
                    e -> new RankListMenu(m, viewer, 0).open(viewer));
            return;
        }

        Runnable reopen = () -> new GroupMenu(m, viewer, name).open(viewer);
        int weight = g.getWeight().orElse(0);
        String prefix = RankModule.prefixOf(g);
        String suffix = RankModule.suffixOf(g);
        int prio = Math.max(1, weight);

        set(10, Items.make(Material.NAME_TAG, 1, "&ePrefix",
                        List.of("&7Now: " + (prefix.isEmpty() ? "&8none" : prefix + "&7(preview)"),
                                "", "&eLeft-click: change", "&eRight-click: clear")),
                e -> {
                    if (e.isRightClick()) {
                        m.audit(viewer, "cleared prefix of " + name);
                        m.edit(viewer, name, gr -> RankModule.setPrefix(gr, "", prio), reopen);
                    } else {
                        m.input().ask(viewer, "&7Type the new prefix. Use the ampersand for colors. A space is added at the end.",
                                text -> {
                                    m.audit(viewer, "set prefix of " + name + " to " + text);
                                    m.edit(viewer, name, gr -> RankModule.setPrefix(gr, text + " ", prio), reopen);
                                }, reopen);
                    }
                });

        set(11, Items.make(Material.OAK_SIGN, 1, "&eSuffix",
                        List.of("&7Now: " + (suffix.isEmpty() ? "&8none" : suffix + "&7(preview)"),
                                "", "&eLeft-click: change", "&eRight-click: clear")),
                e -> {
                    if (e.isRightClick()) {
                        m.audit(viewer, "cleared suffix of " + name);
                        m.edit(viewer, name, gr -> RankModule.setSuffix(gr, "", prio), reopen);
                    } else {
                        m.input().ask(viewer, "&7Type the new suffix. A space is added at the start.",
                                text -> {
                                    m.audit(viewer, "set suffix of " + name + " to " + text);
                                    m.edit(viewer, name, gr -> RankModule.setSuffix(gr, " " + text, prio), reopen);
                                }, reopen);
                    }
                });

        set(13, Items.make(Material.ANVIL, 1, "&eWeight: &f" + weight,
                        List.of("&7Higher weight wins prefix + meta conflicts.",
                                "", "&eLeft: +10   Right: -10", "&eShift: 1 instead of 10")),
                e -> {
                    int step = e.isShiftClick() ? 1 : 10;
                    int nw = Math.max(0, weight + (e.isRightClick() ? -step : step));
                    m.audit(viewer, "set weight of " + name + " to " + nw);
                    m.edit(viewer, name, gr -> {
                        String p = RankModule.prefixOf(gr);
                        String s = RankModule.suffixOf(gr);
                        RankModule.setWeight(gr, nw);
                        int np = Math.max(1, nw);
                        if (!p.isEmpty()) RankModule.setPrefix(gr, p, np);
                        if (!s.isEmpty()) RankModule.setSuffix(gr, s, np);
                    }, reopen);
                });

        set(15, Items.make(Material.LEAD, 1, "&eParents (inheritance)",
                        List.of("&7Now: &f" + String.join(", ", RankModule.parentsOf(g)), "", "&eClick to edit")),
                e -> new ParentsMenu(m, viewer, name).open(viewer));

        set(16, Items.make(Material.BOOK, 1, "&ePermissions",
                        List.of("&7Count: &f" + g.getNodes(NodeType.PERMISSION).size(), "", "&eClick to edit")),
                e -> new PermissionsMenu(m, viewer, name, 0).open(viewer));

        set(28, Items.make(Material.PLAYER_HEAD, 1, "&bGive this rank to a player",
                        List.of("&7Replaces their current rank.")),
                e -> m.input().ask(viewer, "&7Type the player name:",
                        text -> m.assign(viewer, text, name, reopen), reopen));

        if (!name.equals("default")) {
            set(34, Items.make(Material.TNT, 1, "&cDelete group",
                            List.of("&7Players in it lose it.", "", "&cShift + right-click to delete")),
                    e -> {
                        if (!(e.isShiftClick() && e.isRightClick())) {
                            viewer.sendMessage(m.plugin().msg("&7Shift + right-click to delete."));
                            return;
                        }
                        Group gr = m.lp().getGroupManager().getGroup(name);
                        if (gr == null) return;
                        m.audit(viewer, "deleted group " + name);
                        m.lp().getGroupManager().deleteGroup(gr).whenComplete((v, ex) ->
                                Bukkit.getScheduler().runTask(m.plugin(), () -> new RankListMenu(m, viewer, 0).open(viewer)));
                    });
        }

        set(40, Items.make(Material.ARROW, 1, "&7Back", null),
                e -> new RankListMenu(m, viewer, 0).open(viewer));
    }
}
