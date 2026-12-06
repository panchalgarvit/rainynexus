package com.rainy.nexus.rank;

import com.rainy.nexus.gui.Menu;
import com.rainy.nexus.util.Items;
import com.rainy.nexus.util.Text;
import net.luckperms.api.model.group.Group;
import net.luckperms.api.node.types.InheritanceNode;
import org.bukkit.Material;
import org.bukkit.entity.Player;

import java.util.HashSet;
import java.util.List;

/** Click a group to add or remove it as a parent of the edited group. Max 45 groups shown. */
public final class ParentsMenu extends Menu {

    public ParentsMenu(RankModule m, Player viewer, String name) {
        super(6, Text.raw("&8Parents of &f" + name));

        Group g = m.lp().getGroupManager().getGroup(name);
        if (g == null) return;
        List<String> current = RankModule.parentsOf(g);
        Runnable reopen = () -> new ParentsMenu(m, viewer, name).open(viewer);

        int slot = 0;
        for (Group other : m.sortedGroups()) {
            if (slot >= 45) break;
            String on = other.getName();
            if (on.equals(name)) continue;
            boolean isParent = current.contains(on);
            var item = Items.make(isParent ? Material.LIME_DYE : Material.GRAY_DYE, 1, "&f" + on,
                    List.of(isParent ? "&aParent: yes" : "&7Parent: no", "", "&eClick to toggle"));
            if (isParent) Items.glow(item);
            set(slot++, item, e -> {
                if (isParent) {
                    m.audit(viewer, "removed parent " + on + " from " + name);
                    m.edit(viewer, name, gr -> gr.data().remove(InheritanceNode.builder(on).build()), reopen);
                } else {
                    if (m.inherits(on, name, new HashSet<>())) {
                        viewer.sendMessage(m.plugin().msg("&cThat would create a loop."));
                        return;
                    }
                    m.audit(viewer, "added parent " + on + " to " + name);
                    m.edit(viewer, name, gr -> gr.data().add(InheritanceNode.builder(on).build()), reopen);
                }
            });
        }

        set(49, Items.make(Material.ARROW, 1, "&7Back", null),
                e -> new GroupMenu(m, viewer, name).open(viewer));
    }
}
