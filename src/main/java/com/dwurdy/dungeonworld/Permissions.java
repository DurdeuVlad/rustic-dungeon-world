package com.dwurdy.dungeonworld;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.server.permission.PermissionAPI;
import net.neoforged.neoforge.server.permission.events.PermissionGatherEvent;
import net.neoforged.neoforge.server.permission.nodes.PermissionNode;
import net.neoforged.neoforge.server.permission.nodes.PermissionTypes;

/** Permission nodes for LuckPerms and similar mods. Without one, the operator level in {@link #LEVELS} decides. */
public final class Permissions {
    public static final String BYPASS = "bypass";
    static final Map<String, Integer> LEVELS = Map.ofEntries(
        Map.entry("enter", 0), Map.entry("leave", 0),
        Map.entry("portal", 2), Map.entry("resetcooldown", 2), Map.entry("end", 2), Map.entry("list", 2), Map.entry("repair", 2),
        Map.entry("nearest", 2), Map.entry("reset", 2), Map.entry("config", 2), Map.entry(BYPASS, 2));
    private static final Map<String, PermissionNode<Boolean>> NODES = new HashMap<>();

    private Permissions() {
    }

    static {
        LEVELS.forEach((name, level) -> NODES.put(name, new PermissionNode<>(DungeonWorld.ID, name, PermissionTypes.BOOLEAN,
            (player, id, context) -> player != null && player.hasPermissions(level))));
    }

    static void register(PermissionGatherEvent.Nodes event) {
        NODES.values().forEach(event::addNodes);
    }

    public static boolean has(ServerPlayer player, String name) {
        if (!player.isAddedToLevel()) {
            // The first command list is built before the player is in the world. LuckPerms does not know them
            // yet and throws, which would keep them from joining. login() sends the right list.
            return player.hasPermissions(LEVELS.get(name));
        }
        return PermissionAPI.getPermission(player, NODES.get(name));
    }

    /** Runs after the permission mod's own login listener. */
    static void login(PlayerEvent.PlayerLoggedInEvent event) {
        sendCommands(event.getEntity());
    }

    /** The list after a death is built too early as well. */
    static void respawn(PlayerEvent.PlayerRespawnEvent event) {
        sendCommands(event.getEntity());
    }

    private static void sendCommands(Player joined) {
        if (joined instanceof ServerPlayer player
            && LEVELS.entrySet().stream().anyMatch(node -> has(player, node.getKey()) != player.hasPermissions(node.getValue()))) {
            player.server.getCommands().sendCommands(player);
        }
    }

    public static boolean has(CommandSourceStack source, String name) {
        int level = LEVELS.get(name);
        boolean allowed = source.hasPermission(level);
        // The console, command blocks and functions act with their own level, also when they run something "as" a player.
        if (source.getEntity() instanceof ServerPlayer player && player.hasPermissions(level) == allowed) {
            return has(player, name);
        }
        return allowed;
    }
}
