package com.rainy.nexus.crate;

import com.rainy.nexus.gui.Menu;
import com.rainy.nexus.util.Items;
import com.rainy.nexus.util.Text;

import java.util.List;
import java.util.Locale;

public final class PreviewMenu extends Menu {

    public PreviewMenu(Crate crate) {
        super(6, Text.raw(crate.displayName() + " &8Rewards"));
        int slot = 0;
        for (Reward r : crate.rewards()) {
            if (slot >= 54) break; // no paging yet
            double pct = r.weight() / crate.total() * 100.0;
            set(slot++, Items.addLore(r.icon().clone(),
                    List.of("", "&7Chance: &f" + String.format(Locale.ROOT, "%.2f", pct) + "%")), null);
        }
    }
}
