package com.rainy.nexus;

import com.rainy.nexus.crate.CrateCommand;
import com.rainy.nexus.crate.CrateListener;
import com.rainy.nexus.crate.CrateManager;
import com.rainy.nexus.crate.KeysCommand;
import com.rainy.nexus.gui.ChatInput;
import com.rainy.nexus.gui.MenuListener;
import com.rainy.nexus.rank.RankModule;
import com.rainy.nexus.util.Text;
import net.kyori.adventure.text.Component;
import org.bukkit.plugin.java.JavaPlugin;

public final class RainyNexus extends JavaPlugin {

    private CrateManager crates;
    private ChatInput chatInput;
    private RankModule ranks;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        getLogger().info("RainyNexus v" + getPluginMeta().getVersion() + " | crafted by Rainy");

        getServer().getPluginManager().registerEvents(new MenuListener(), this);

        chatInput = new ChatInput(this);
        getServer().getPluginManager().registerEvents(chatInput, this);

        crates = new CrateManager(this);
        crates.load();
        getServer().getPluginManager().registerEvents(new CrateListener(this, crates), this);
        getServer().getPluginManager().registerEvents(crates.holograms(), this);

        var crateCmd = new CrateCommand(this, crates);
        getCommand("crate").setExecutor(crateCmd);
        getCommand("crate").setTabCompleter(crateCmd);
        getCommand("keys").setExecutor(new KeysCommand(this, crates));

        if (getServer().getPluginManager().isPluginEnabled("LuckPerms")) {
            ranks = new RankModule(this, chatInput);
            ranks.enable();
        } else {
            getLogger().warning("LuckPerms not found. /rankeditor disabled.");
        }
    }

    @Override
    public void onDisable() {
        if (crates != null) crates.shutdown();
    }

    public CrateManager crates() {
        return crates;
    }

    public Component msg(String s) {
        return Text.raw(getConfig().getString("prefix", "") + s);
    }
}
