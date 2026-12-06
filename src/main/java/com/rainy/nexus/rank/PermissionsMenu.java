package com.rainy.nexus.rank;

import com.rainy.nexus.gui.Menu;
import com.rainy.nexus.util.Items;
import com.rainy.nexus.util.Text;
import net.luckperms.api.model.group.Group;
import net.luckperms.api.node.Node;
import net.luckperms.api.node.NodeType;
import net.luckperms.api.node.types.PermissionNode;
import org.bukkit.Material;
import org.bukkit.entity.Player;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;

public final class PermissionsMenu extends Menu {

    public PermissionsMenu(RankModule m, Player viewer, String name, int page) {
        super(6, Text.raw("&8Permissions: &f" + name));

        Group g = m.lp().getGroupManager().getGroup(name);
        if (g == null) return;

        List<PermissionNode> nodes = g.getNodes(NodeType.PERMISSION).stream()
                .sorted(Comparator.comparing(PermissionNode::getPermission)).toList();
        int pages = Math.max(1, (nodes.size() + 44) / 45);
        int pg = Math.min(Math.max(page, 0), pages - 1);
        Runnable reopen = () -> new PermissionsMenu(m, viewer, name, pg).open(viewer);

        for (int i = 0; i < 45; i++) {
            int idx = pg * 45 + i;
            if (idx >= nodes.size()) break;
            PermissionNode n = nodes.get(idx);
            String key = n.getKey();
            boolean val = n.getValue();
            set(i, Items.make(val ? Material.LIME_DYE : Material.RED_DYE, 1, "&f" + key,
                            List.of(val ? "&aTrue" : "&cFalse", "", "&eLeft-click: toggle", "&eRight-click: remove")),
                    e -> {
                        if (e.isRightClick()) {
                            m.audit(viewer, "removed " + key + " from " + name);
                            m.edit(viewer, name, gr -> gr.data().clear(
                                    x -> NodeType.PERMISSION.matches(x) && x.getKey().equals(key)), reopen);
                        } else {
                            m.audit(viewer, "set " + key + "=" + !val + " on " + name);
                            m.edit(viewer, name, gr -> {
                                gr.data().clear(x -> NodeType.PERMISSION.matches(x) && x.getKey().equals(key));
                                gr.data().add(Node.builder(key).value(!val).build());
                            }, reopen);
                        }
                    });
        }

        if (pg > 0) {
            set(45, Items.make(Material.ARROW, 1, "&7Previous page", null),
                    e -> new PermissionsMenu(m, viewer, name, pg - 1).open(viewer));
        }
        if (pg < pages - 1) {
            set(53, Items.make(Material.ARROW, 1, "&7Next page", null),
                    e -> new PermissionsMenu(m, viewer, name, pg + 1).open(viewer));
        }
        set(48, Items.make(Material.ARROW, 1, "&7Back", null),
                e -> new GroupMenu(m, viewer, name).open(viewer));

        set(49, Items.make(Material.EMERALD, 1, "&aAdd permission",
                        List.of("&7Type: &fnode &7or &fnode false")),
                e -> m.input().ask(viewer, "&7Type: &fpermission.node &7[true|false]", text -> {
                    String[] a = text.split("\\s+");
                    String key = a[0];
                    boolean value = !(a.length > 1 && a[1].equalsIgnoreCase("false"));
                    if (RankModule.dangerous(key) && !viewer.hasPermission("rainynexus.ranks.dangerous")) {
                        viewer.sendMessage(m.plugin().msg("&cThat node needs rainynexus.ranks.dangerous."));
                        reopen.run();
                        return;
                    }
                    m.audit(viewer, "added " + key + "=" + value + " to " + name);
                    m.edit(viewer, name, gr -> {
                        gr.data().clear(x -> NodeType.PERMISSION.matches(x) && x.getKey().equals(key.toLowerCase(Locale.ROOT)));
                        gr.data().add(Node.builder(key).value(value).build());
                    }, reopen);
                }, reopen));
    }
}
