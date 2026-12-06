package com.rainy.nexus.crate;

import org.bukkit.Material;

import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

public record Crate(
        String id,
        String displayName,
        Material icon,
        boolean allowSpawners,
        List<Reward> rewards,
        double total,
        List<String> hologram) {

    public Reward roll() {
        double r = ThreadLocalRandom.current().nextDouble(total);
        for (Reward w : rewards) {
            r -= w.weight();
            if (r < 0) return w;
        }
        return rewards.get(rewards.size() - 1);
    }
}
