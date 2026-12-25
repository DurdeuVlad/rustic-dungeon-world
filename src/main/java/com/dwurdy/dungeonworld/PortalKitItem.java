package com.dwurdy.dungeonworld;

import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

/** Craftable way to a dungeon portal, so survival worlds and packs don't need an operator. */
public final class PortalKitItem extends Item {
    public PortalKitItem(Item.Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        if (context.getPlayer() == null || !context.getPlayer().mayBuild()) {
            return InteractionResult.PASS;
        }
        if (!(context.getPlayer() instanceof ServerPlayer player)) {
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        String problem = place(player, context);
        if (problem != null) {
            player.displayClientMessage(Component.translatable("dungeonworld.portal." + problem), true);
            return InteractionResult.FAIL;
        }
        DungeonWorld.prepareLanding(player);
        level.playSound(null, context.getClickedPos(), SoundEvents.END_PORTAL_FRAME_FILL, SoundSource.BLOCKS, 1.0f, 0.8f);
        player.displayClientMessage(Component.translatable("dungeonworld.portal.created"), true);
        if (!player.getAbilities().instabuild) {
            context.getItemInHand().shrink(1);
        }
        return InteractionResult.CONSUME;
    }

    /** Returns the message key suffix of what went wrong, or null when the portal stands. */
    private static String place(ServerPlayer player, UseOnContext context) {
        if (!DungeonWorld.PORTAL_KITS.get()) {
            return "kits_disabled";
        }
        if (!player.level().dimension().equals(Level.OVERWORLD)) {
            return "overworld_only";
        }
        BlockPos clicked = context.getClickedPos();
        BlockPos ground = player.level().getBlockState(clicked).canBeReplaced() ? clicked : clicked.relative(context.getClickedFace());
        // The step starts at the clicked block and the frame stands two blocks behind it, facing the player.
        Direction facing = context.getHorizontalDirection().getOpposite();
        BlockPos corner = PortalStructure.at(ground, facing, -1, 0, -2);
        return switch (PortalStructure.buildCrafted(player, corner, facing)) {
            case BUILT -> null;
            case NO_SPACE -> "need_space";
            case TOO_CLOSE -> "too_close";
            case PROTECTED -> "protected";
        };
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("item.dungeonworld.portal_kit.tooltip").withStyle(ChatFormatting.GRAY));
        lines.add(Component.translatable("item.dungeonworld.portal_kit.tooltip2").withStyle(ChatFormatting.GRAY));
    }
}
