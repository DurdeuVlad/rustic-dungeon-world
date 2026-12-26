package com.dwurdy.dungeonworld.commands;

import com.dwurdy.dungeonworld.DungeonWorld;
import com.dwurdy.dungeonworld.Ending;
import com.dwurdy.dungeonworld.ExtractionFinder;
import com.dwurdy.dungeonworld.Landing;
import com.dwurdy.dungeonworld.Permissions;
import com.dwurdy.dungeonworld.Texts;
import com.dwurdy.dungeonworld.WeeklyReset;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

/** The {@code /dungeonworld} command tree. Everything except the player's own status works from the console. */
public final class DungeonWorldCommands {
    private static final int DEFAULT_RADIUS = 160;
    private static final int MAX_RADIUS = 512;

    private DungeonWorldCommands() {
    }

    public static void register(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("dungeonworld")
            .executes(c -> status(c.getSource().getPlayerOrException()))
            .then(Commands.literal("leave").requires(s -> Permissions.has(s, "leave"))
                .executes(c -> leave(c.getSource().getPlayerOrException())))
            .then(Commands.literal("portal").requires(s -> Permissions.has(s, "portal"))
                .executes(c -> DungeonWorld.createPortal(c.getSource().getPlayerOrException())))
            .then(Commands.literal("resetcooldown").requires(s -> Permissions.has(s, "resetcooldown"))
                .executes(c -> resetCooldown(c.getSource(), c.getSource().getPlayerOrException()))
                .then(Commands.argument("player", EntityArgument.player())
                    .executes(c -> resetCooldown(c.getSource(), EntityArgument.getPlayer(c, "player")))))
            .then(Commands.literal("end").requires(s -> Permissions.has(s, "end"))
                .then(Commands.argument("player", EntityArgument.player())
                    .executes(c -> end(c.getSource(), EntityArgument.getPlayer(c, "player")))))
            .then(Commands.literal("list").requires(s -> Permissions.has(s, "list"))
                .executes(c -> list(c.getSource())))
            .then(Commands.literal("repair").requires(s -> Permissions.has(s, "repair"))
                .executes(c -> repair(c.getSource())))
            .then(Commands.literal("nearest").requires(s -> Permissions.has(s, "nearest"))
                .executes(c -> nearest(c.getSource(), DEFAULT_RADIUS))
                .then(Commands.argument("radius", IntegerArgumentType.integer(1, MAX_RADIUS))
                    .executes(c -> nearest(c.getSource(), IntegerArgumentType.getInteger(c, "radius")))))
            .then(Commands.literal("reset").requires(s -> Permissions.has(s, "reset"))
                .executes(c -> reply(c.getSource(), WeeklyReset.describe(c.getSource().getServer())))
                .then(Commands.literal("now")
                    .executes(c -> resetNow(c.getSource()))))
            .then(ConfigCommand.create()));
    }

    private static MutableComponent tr(String key, Object... args) {
        return Texts.of(key, args);
    }

    private static int reply(CommandSourceStack source, Component text) {
        source.sendSuccess(() -> text, false);
        return 1;
    }

    private static int fail(CommandSourceStack source, Component text) {
        source.sendFailure(text);
        return 0;
    }

    private static String left(long until, long now) {
        return DungeonWorld.clock((until - now + 999L) / 1000L);
    }

    private static int status(ServerPlayer p) {
        CompoundTag d = DungeonWorld.data(p);
        long now = System.currentTimeMillis();
        if (d.getLong("endsAt") > now) {
            DungeonWorld.message(p, "status.running", left(d.getLong("endsAt"), now));
        } else if (d.getLong("cooldownUntil") > now) {
            DungeonWorld.message(p, "status.cooldown", left(d.getLong("cooldownUntil"), now));
        } else {
            DungeonWorld.message(p, "status.ready");
        }
        return 1;
    }

    private static int leave(ServerPlayer p) {
        long endsAt = DungeonWorld.data(p).getLong("endsAt");
        if (endsAt == 0L) {
            DungeonWorld.message(p, "status.not_running");
            return 0;
        }
        DungeonWorld.finish(p, tr("run.left"), Math.min(System.currentTimeMillis(), endsAt), Ending.LEFT);
        return 1;
    }

    private static int end(CommandSourceStack source, ServerPlayer target) {
        long endsAt = DungeonWorld.data(target).getLong("endsAt");
        if (endsAt == 0L) {
            return fail(source, tr("admin.not_running", target.getDisplayName()));
        }
        DungeonWorld.finish(target, tr("run.ended_by_operator"), Math.min(System.currentTimeMillis(), endsAt), Ending.ENDED_BY_OPERATOR);
        return reply(source, tr("admin.ended", target.getDisplayName()));
    }

    private static int list(CommandSourceStack source) {
        long now = System.currentTimeMillis();
        int shown = 0;
        for (ServerPlayer other : source.getServer().getPlayerList().getPlayers()) {
            CompoundTag d = DungeonWorld.data(other);
            if (d.getLong("endsAt") > now) {
                shown += reply(source, tr("admin.list_running", other.getDisplayName(), left(d.getLong("endsAt"), now)).withStyle(ChatFormatting.YELLOW));
            } else if (d.getLong("cooldownUntil") > now) {
                shown += reply(source, tr("admin.list_cooldown", other.getDisplayName(), left(d.getLong("cooldownUntil"), now)).withStyle(ChatFormatting.GRAY));
            }
        }
        if (shown == 0) {
            reply(source, tr("admin.list_empty"));
        }
        return shown;
    }

    private static int repair(CommandSourceStack source) {
        ServerLevel dungeon = source.getServer().getLevel(DungeonWorld.DIMENSION);
        if (dungeon == null) {
            return fail(source, tr("admin.dimension_missing"));
        }
        if (!Landing.prepare(dungeon)) {
            return fail(source, tr("admin.preparing"));
        }
        Landing.reset(dungeon);
        BlockPos pos = Landing.place(dungeon);
        return pos == null ? fail(source, tr("admin.repair_failed")) : reply(source, tr("admin.repaired", pos.toShortString()));
    }

    private static int nearest(CommandSourceStack source, int radius) {
        ServerLevel dungeon = source.getServer().getLevel(DungeonWorld.DIMENSION);
        if (dungeon == null) {
            return fail(source, tr("admin.dimension_missing"));
        }
        BlockPos origin = BlockPos.containing(source.getPosition());
        reply(source, tr("nearest.searching", radius));
        ExtractionFinder.find(dungeon, origin, radius, found -> {
            if (found.isEmpty()) {
                source.sendFailure(tr("nearest.none", radius));
                return;
            }
            BlockPos pos = found.get();
            String at = pos.getX() + " " + pos.getY() + " " + pos.getZ();
            Component link = Component.literal("[" + at + "]").withStyle(style -> style
                .withColor(ChatFormatting.GREEN)
                .withClickEvent(new ClickEvent(ClickEvent.Action.SUGGEST_COMMAND, "/execute in dungeonworld:dungeon run tp @s " + at)));
            int blocks = (int) Math.hypot(pos.getX() - origin.getX(), pos.getZ() - origin.getZ());
            reply(source, tr("nearest.found", link, blocks));
        });
        return 1;
    }

    private static int resetNow(CommandSourceStack source) {
        return switch (WeeklyReset.requestNow(source.getServer())) {
            case FAILED -> fail(source, tr("reset.now_failed"));
            case NEXT_START -> reply(source, tr("reset.now_next"));
            case STOPPING -> reply(source, tr("reset.now_stop"));
        };
    }

    private static int resetCooldown(CommandSourceStack source, ServerPlayer target) {
        DungeonWorld.data(target).remove("cooldownUntil");
        DungeonWorld.message(target, "admin.cooldown_reset");
        if (source.getEntity() != target) {
            reply(source, tr("admin.cooldown_reset_other", target.getDisplayName()));
        }
        return 1;
    }
}
