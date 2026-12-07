package com.rainy.nexus.rank;

import com.rainy.nexus.RainyNexus;
import com.rainy.nexus.gui.ChatInput;
import net.luckperms.api.LuckPerms;
import net.luckperms.api.LuckPermsProvider;
import net.luckperms.api.model.group.Group;
import net.luckperms.api.model.group.GroupManager;
import net.luckperms.api.node.NodeType;
import net.luckperms.api.node.types.InheritanceNode;
import net.luckperms.api.node.types.PrefixNode;
import net.luckperms.api.node.types.SuffixNode;
import net.luckperms.api.node.types.WeightNode;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;

/** In-game editor on top of the LuckPerms API. LuckPerms stays the permission engine. */
public final class RankModule {

    private record Rank(String name, int weight, String prefix) {}

    private final RainyNexus plugin;
    private final LuckPerms lp;
    private final ChatInput input;

    public RankModule(RainyNexus plugin, ChatInput input) {
        this.plugin = plugin;
        this.input = input;
        this.lp = LuckPermsProvider.get();
    }

    public RainyNexus plugin() { return plugin; }
    public LuckPerms lp() { return lp; }
    public ChatInput input() { return input; }

    public void enable() {
        var cmd = new RankCommand(this);
        plugin.getCommand("rankeditor").setExecutor(cmd);
    }

    // ---------- read helpers ----------

    public List<Group> sortedGroups() {
        List<Group> l = new ArrayList<>(lp.getGroupManager().getLoadedGroups());
        l.sort(Comparator.comparingInt((Group g) -> g.getWeight().orElse(0)).reversed().thenComparing(Group::getName));
        return l;
    }

    public static String prefixOf(Group g) {
        return g.getNodes(NodeType.PREFIX).stream()
                .max(Comparator.comparingInt(PrefixNode::getPriority))
                .map(PrefixNode::getMetaValue).orElse("");
    }

    public static String suffixOf(Group g) {
        return g.getNodes(NodeType.SUFFIX).stream()
                .max(Comparator.comparingInt(SuffixNode::getPriority))
                .map(SuffixNode::getMetaValue).orElse("");
    }

    public static List<String> parentsOf(Group g) {
        return g.getNodes(NodeType.INHERITANCE).stream().map(InheritanceNode::getGroupName).sorted().toList();
    }

    /** True if group "from" inherits "target" (or is it), directly or through parents. */
    public boolean inherits(String from, String target, Set<String> seen) {
        if (from.equals(target)) return true;
        if (!seen.add(from)) return false;
        Group g = lp.getGroupManager().getGroup(from);
        if (g == null) return false;
        for (InheritanceNode n : g.getNodes(NodeType.INHERITANCE)) {
            if (inherits(n.getGroupName(), target, seen)) return true;
        }
        return false;
    }

    public static boolean dangerous(String key) {
        String k = key.toLowerCase(Locale.ROOT);
        return k.equals("*") || k.equals("luckperms.*") || k.startsWith("rainynexus.ranks.");
    }

    // ---------- write helpers (run inside modifyGroup) ----------

    public static void setWeight(Group g, int weight) {
        g.data().clear(NodeType.WEIGHT::matches);
        g.data().add(WeightNode.builder(weight).build());
    }

    public static void setPrefix(Group g, String value, int priority) {
        g.data().clear(NodeType.PREFIX::matches);
        if (value != null && !value.isBlank()) g.data().add(PrefixNode.builder(value, priority).build());
    }

    public static void setSuffix(Group g, String value, int priority) {
        g.data().clear(NodeType.SUFFIX::matches);
        if (value != null && !value.isBlank()) g.data().add(SuffixNode.builder(value, priority).build());
    }

    // ---------- async plumbing ----------

    public void audit(Player p, String what) {
        plugin.getLogger().info("[RankEditor] " + p.getName() + " " + what);
    }

    /** Modify a group, then run "then" on the main thread. */
    public void edit(Player p, String group, Consumer<Group> action, Runnable then) {
        lp.getGroupManager().modifyGroup(group, action).whenComplete((v, ex) ->
                Bukkit.getScheduler().runTask(plugin, () -> {
                    if (ex != null) {
                        plugin.getLogger().warning("Rank edit failed: " + ex);
                        p.sendMessage(plugin.msg("&cEdit failed. See console."));
                    }
                    then.run();
                }));
    }

    /** Set the player's rank: replaces all group parents except "default". */
    public void assign(Player admin, String playerName, String groupName, Runnable then) {
        Group g = lp.getGroupManager().getGroup(groupName.toLowerCase(Locale.ROOT));
        if (g == null) {
            admin.sendMessage(plugin.msg("&cNo such group."));
            then.run();
            return;
        }
        Player online = Bukkit.getPlayerExact(playerName);
        OfflinePlayer target = online != null ? online : Bukkit.getOfflinePlayerIfCached(playerName);
        if (target == null) {
            admin.sendMessage(plugin.msg("&cUnknown player (never joined?)."));
            then.run();
            return;
        }
        String gname = g.getName();
        audit(admin, "set rank of " + playerName + " to " + gname);
        lp.getUserManager().modifyUser(target.getUniqueId(), user -> {
            user.data().clear(n -> n instanceof InheritanceNode inh && !inh.getGroupName().equals("default"));
            if (!gname.equals("default")) user.data().add(InheritanceNode.builder(gname).build());
        }).whenComplete((v, ex) -> Bukkit.getScheduler().runTask(plugin, () -> {
            admin.sendMessage(plugin.msg(ex == null
                    ? "&aRank of &f" + playerName + " &ais now &f" + gname + "&a."
                    : "&cFailed. See console."));
            if (ex != null) plugin.getLogger().warning("assign failed: " + ex);
            then.run();
        }));
    }

    /** Create the Re-VilleeSMP rank chain and make "default" inherit "member". */
    public void setupDefaults(Player admin, Runnable then) {
        List<Rank> ranks = List.of(
                new Rank("member", 10, "&7[Member] "),
                new Rank("mvp", 20, "&a[MVP] "),
                new Rank("god", 30, "&6[God] "),
                new Rank("titan", 40, "&c[Titan] "),
                new Rank("eternalmist", 50, "&d[EternalMist] "),
                new Rank("admin", 60, "&4[Admin] "),
                new Rank("owner", 70, "&4&l[Owner] "));

        GroupManager gm = lp.getGroupManager();
        CompletableFuture<Void> chain = CompletableFuture.completedFuture(null);
        String parent = null;
        for (Rank r : ranks) {
            final String par = parent;
            chain = chain
                    .thenCompose(v -> gm.createAndLoadGroup(r.name()))
                    .thenCompose(g -> gm.modifyGroup(r.name(), grp -> {
                        setWeight(grp, r.weight());
                        setPrefix(grp, r.prefix(), r.weight());
                        if (par != null) grp.data().add(InheritanceNode.builder(par).build());
                    }));
            parent = r.name();
        }
        chain = chain.thenCompose(v -> gm.modifyGroup("default",
                g -> g.data().add(InheritanceNode.builder("member").build())));

        audit(admin, "ran rank setup");
        chain.whenComplete((v, ex) -> Bukkit.getScheduler().runTask(plugin, () -> {
            if (ex != null) {
                plugin.getLogger().warning("setup failed: " + ex);
                admin.sendMessage(plugin.msg("&cSetup failed. See console."));
            } else {
                admin.sendMessage(plugin.msg("&aRanks created. &7Edit them in the menu."));
            }
            then.run();
        }));
    }
}
