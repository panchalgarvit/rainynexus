package com.rainy.nexus.rank;

import com.rainy.nexus.gui.Menu;
import com.rainy.nexus.util.Items;
import com.rainy.nexus.util.Text;
import net.luckperms.api.model.group.Group;
import net.luckperms.api.node.NodeType;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class RankListMenu extends Menu {

    public RankListMenu(RankModule m, Player viewer, int page) {
        super(6, Text.raw("&8Rank Editor"));

        List<Group> groups = m.sortedGroups();
        int pages = Math.max(1, (groups.size() + 44) / 45);
        int pg = Math.min(Math.max(page, 0), pages - 1);

        for (int i = 0; i < 45; i++) {
            int idx = pg * 45 + i;
            if (idx >= groups.size()) break;
            Group g = groups.get(idx);
            String name = g.getName();
            String prefix = RankModule.prefixOf(g);
            List<String> lore = new ArrayList<>();
            lore.add("&7Prefix: " + (prefix.isEmpty() ? "&8none" : prefix));
            lore.add("&7Weight: &f" + g.getWeight().orElse(0));
            List<String> parents = RankModule.parentsOf(g);
            lore.add("&7Parents: &f" + (parents.isEmpty() ? "none" : String.join(", ", parents)));
            lore.add("&7Permissions: &f" + g.getNodes(NodeType.PERMISSION).size());
            lore.add("");
            lore.add("&eClick to edit");
            set(i, Items.make(Material.NAME_TAG, 1, "&f" + name, lore),
                    e -> new GroupMenu(m, viewer, name).open(viewer));
        }

        if (pg > 0) {
            set(45, Items.make(Material.ARROW, 1, "&7Previous page", null),
                    e -> new RankListMenu(m, viewer, pg - 1).open(viewer));
        }
        if (pg < pages - 1) {
            set(53, Items.make(Material.ARROW, 1, "&7Next page", null),
                    e -> new RankListMenu(m, viewer, pg + 1).open(viewer));
        }

        Runnable back = () -> new RankListMenu(m, viewer, 0).open(viewer);

        set(48, Items.make(Material.PLAYER_HEAD, 1, "&bSet a player's rank",
                        List.of("&7Replaces their current rank.", "&7Type: &f<player> <group>")),
                e -> m.input().ask(viewer, "&7Type: &f<player> <group>", text -> {
                    String[] a = text.split("\\s+");
                    if (a.length != 2) {
                        viewer.sendMessage(m.plugin().msg("&cNeed exactly: <player> <group>"));
                        back.run();
                        return;
                    }
                    m.assign(viewer, a[0], a[1], back);
                }, back));

        set(49, Items.make(Material.EMERALD, 1, "&aCreate group", List.of("&7Click, then type a name")),
                e -> m.input().ask(viewer, "&7Type the new group name:", text -> {
                    String n = text.toLowerCase(Locale.ROOT);
                    if (!n.matches("[a-z0-9_-]{1,32}")) {
                        viewer.sendMessage(m.plugin().msg("&cName must be a-z 0-9 _ - (max 32)."));
                        back.run();
                        return;
                    }
                    m.audit(viewer, "created group " + n);
                    m.lp().getGroupManager().createAndLoadGroup(n).whenComplete((g, ex) ->
                            Bukkit.getScheduler().runTask(m.plugin(), () -> new GroupMenu(m, viewer, n).open(viewer)));
                }, back));

        set(50, Items.make(Material.BEACON, 1, "&6Create Re-VilleeSMP ranks",
                        List.of("&7Creates member > mvp > god > titan >",
                                "&7eternalmist > admin > owner with prefixes",
                                "&7and weights. 'default' inherits 'member'.",
                                "", "&eShift + right-click to run")),
                e -> {
                    if (!(e.isShiftClick() && e.isRightClick())) {
                        viewer.sendMessage(m.plugin().msg("&7Shift + right-click to confirm."));
                        return;
                    }
                    m.setupDefaults(viewer, back);
                });
    }
}
