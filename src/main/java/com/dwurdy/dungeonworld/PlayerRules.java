package com.dwurdy.dungeonworld;

import com.mojang.logging.LogUtils;
import java.util.List;
import java.util.UUID;
import java.util.regex.Pattern;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.CommandEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;

/** PvP, items on death, blocked commands, reward commands and the strength of monsters. */
public final class PlayerRules {
    private static final String KEPT = "keptInventory";
    private static final UUID HEALTH = UUID.fromString("7d0c5a52-6f3e-4b0e-9d0b-5d1f0a9b1c44");
    private static final Pattern PLAIN_NAME = Pattern.compile("[A-Za-z0-9_.-]+");

    private PlayerRules() {
    }

    /** Cancelled here and not in {@link #damage}, so the victim is not even pushed. */
    static void attack(LivingAttackEvent event) {
        if (event.getEntity() instanceof ServerPlayer victim && DungeonWorld.dungeon(victim.level())
            && attacker(event.getSource()) instanceof Player attacker && attacker != victim && !DungeonSettings.PVP.get()) {
            event.setCanceled(true);
        }
    }

    static void damage(LivingHurtEvent event) {
        if (event.getEntity() instanceof ServerPlayer victim && DungeonWorld.dungeon(victim.level())
            && attacker(event.getSource()) instanceof Enemy && DungeonSettings.MOB_DAMAGE_PERCENT.get() != 100) {
            event.setAmount(event.getAmount() * DungeonSettings.MOB_DAMAGE_PERCENT.get() / 100.0f);
        }
    }

    /** Whoever is behind the damage: the shooter of an arrow, the owner of a wolf. */
    private static Entity attacker(DamageSource source) {
        Entity attacker = source.getEntity();
        return attacker instanceof OwnableEntity pet && pet.getOwner() != null ? pet.getOwner() : attacker;
    }

    static void joinLevel(EntityJoinLevelEvent event) {
        int percent = DungeonSettings.MOB_HEALTH_PERCENT.get();
        if (percent == 100 || event.getLevel().isClientSide || !(event.getEntity() instanceof Mob mob) || !(mob instanceof Enemy) || !DungeonWorld.dungeon(event.getLevel())) {
            return;
        }
        AttributeInstance health = mob.getAttribute(Attributes.MAX_HEALTH);
        if (health != null && health.getModifier(HEALTH) == null) {
            float share = mob.getHealth() / mob.getMaxHealth();
            health.addPermanentModifier(new AttributeModifier(HEALTH, "Dungeon World monster health", percent / 100.0 - 1.0, AttributeModifier.Operation.MULTIPLY_TOTAL));
            mob.setHealth(mob.getMaxHealth() * share);
        }
    }

    public static boolean keepsItems(Player player) {
        return player instanceof ServerPlayer && DungeonWorld.dungeon(player.level()) && DungeonSettings.KEEP_INVENTORY.get();
    }

    /** Remembered from death to respawn: the setting may change in between, and the player respawns in another dimension. */
    public static void markKept(Player player) {
        DungeonWorld.data((ServerPlayer) player).putBoolean(KEPT, true);
    }

    public static boolean kept(ServerPlayer died) {
        return DungeonWorld.data(died).getBoolean(KEPT);
    }

    static void clearKept(ServerPlayer respawned) {
        DungeonWorld.data(respawned).remove(KEPT);
    }

    static void command(CommandEvent event) {
        CommandSourceStack source = event.getParseResults().getContext().getSource();
        if (!(source.getEntity() instanceof ServerPlayer player) || !DungeonWorld.dungeon(player.level())) {
            return;
        }
        List<? extends String> blocked = DungeonSettings.BLOCKED_COMMANDS.get();
        if (blocked.isEmpty()) {
            return;
        }
        String line = event.getParseResults().getReader().getString();
        // Commands other mods run in the name of a player are not typed by the player and pass.
        if (source.hasPermission(2) && !player.hasPermissions(2) || Permissions.has(player, Permissions.BYPASS)) {
            return;
        }
        if (blocks(blocked, line)) {
            event.setCanceled(true);
            DungeonWorld.message(player, "run.command_blocked");
        }
    }

    static boolean blocks(List<? extends String> blocked, String line) {
        String typed = words(line);
        if (typed.equals(DungeonWorld.ID) || typed.startsWith(DungeonWorld.ID + " ")) {
            return false;
        }
        for (String entry : blocked) {
            String rule = words(entry);
            if (rule.equals("*") || !rule.isEmpty() && (typed.equals(rule) || typed.startsWith(rule + " "))) {
                return true;
            }
        }
        return false;
    }

    private static String words(String command) {
        String text = command.strip();
        return (text.startsWith("/") ? text.substring(1) : text).replaceAll("\\s+", " ").toLowerCase(java.util.Locale.ROOT);
    }

    static void run(ServerPlayer player, List<? extends String> commands) {
        if (commands.isEmpty()) {
            return;
        }
        MinecraftServer server = player.server;
        CommandSourceStack source = server.createCommandSourceStack().withPermission(server.getFunctionCompilationLevel()).withSuppressedOutput();
        for (String command : commands) {
            try {
                server.getCommands().performPrefixedCommand(source, fill(command, player.getGameProfile().getName(), player.getStringUUID()));
            } catch (RuntimeException e) {
                LogUtils.getLogger().error("Dungeon World: the command \"{}\" from the config failed", command, e);
            }
        }
    }

    /** On an offline-mode server someone can be called "@a"; such a name is replaced by the id. */
    static String fill(String command, String name, String uuid) {
        return command.replace("%player%", PLAIN_NAME.matcher(name).matches() ? name : uuid).replace("%uuid%", uuid);
    }
}
