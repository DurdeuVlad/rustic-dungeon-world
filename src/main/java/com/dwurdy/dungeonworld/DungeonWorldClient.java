package com.dwurdy.dungeonworld;

import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.common.NeoForge;

@Mod(value = "dungeonworld", dist = Dist.CLIENT)
public final class DungeonWorldClient {
    private static final ModConfigSpec SPEC;
    private static final ModConfigSpec.EnumValue<HudAnchor> HUD_ANCHOR;
    private static final ModConfigSpec.IntValue HUD_OFFSET;
    private static final ModConfigSpec.BooleanValue SHOW_POINTER;
    private static final ModConfigSpec.IntValue WARNING_SECONDS;
    private static final ModConfigSpec.ConfigValue<String> TIME_COLOR;
    private static final ModConfigSpec.ConfigValue<String> WARNING_COLOR;
    private static final ModConfigSpec.ConfigValue<String> POINTER_COLOR;
    private static final int LINE = 12;
    private static final int ARROW = 10;
    private static final ResourceLocation ARROW_TEXTURE = DungeonWorld.id("textures/gui/arrow.png");

    public enum HudAnchor {
        TOP, BOTTOM, HIDDEN
    }

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        HUD_ANCHOR = b.comment("Where the expedition timer sits. HIDDEN turns it off.").defineEnum("hudAnchor", HudAnchor.BOTTOM);
        HUD_OFFSET = b.comment("Distance in GUI pixels from that edge of the screen. Raise it if another mod draws in the same spot.").defineInRange("hudOffset", 82, 0, 1000);
        SHOW_POINTER = b.comment("Show the line with the way to the nearest extraction zone, if the server shares it.").define("hudPointer", true);
        TIME_COLOR = b.comment("Color of the timer, as #RRGGBB.").define("hudTimeColor", "#FFD480", DungeonSettings::isColor);
        WARNING_SECONDS = b.comment("The timer changes to the warning color when this many seconds are left. 0 never changes it.").defineInRange("hudWarningSeconds", 300, 0, 86400);
        WARNING_COLOR = b.comment("Warning color of the timer, as #RRGGBB.").define("hudWarningColor", "#FF6666", DungeonSettings::isColor);
        POINTER_COLOR = b.comment("Color of the line with the way to the extraction zone, as #RRGGBB.").define("hudPointerColor", "#8CFF8C", DungeonSettings::isColor);
        SPEC = b.build();
    }

    public DungeonWorldClient(ModContainer container) {
        container.registerConfig(ModConfig.Type.CLIENT, SPEC);
        container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);
        NeoForge.EVENT_BUS.addListener(DungeonWorldClient::hud);
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut event) -> {
            DungeonHudState.clear();
            DungeonRules.forget();
        });
    }

    private static void hud(RenderGuiEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || mc.options.hideGui || !DungeonWorld.dungeon(mc.level)
            || DungeonHudState.seconds == 0L || HUD_ANCHOR.get() == HudAnchor.HIDDEN) {
            return;
        }
        long seconds = Math.max(0L, DungeonHudState.seconds - (System.nanoTime() - DungeonHudState.receivedAt) / 1000000000L);
        GuiGraphics g = event.getGuiGraphics();
        BlockPos zone = SHOW_POINTER.get() ? DungeonHudState.zone : null;
        int lines = zone == null ? 1 : 2;
        int y = HUD_ANCHOR.get() == HudAnchor.TOP ? HUD_OFFSET.get() : g.guiHeight() - HUD_OFFSET.get() - (lines - 1) * LINE;
        line(mc, g, Component.translatable("dungeonworld.hud.time", DungeonWorld.clock(seconds)), y, opaque(seconds <= WARNING_SECONDS.get() ? WARNING_COLOR : TIME_COLOR), 0);
        if (zone != null) {
            double dx = zone.getX() + 0.5 - mc.player.getX();
            double dz = zone.getZ() + 0.5 - mc.player.getZ();
            int right = line(mc, g, Component.translatable("dungeonworld.hud.zone", Math.round(Math.hypot(dx, dz))), y + LINE, opaque(POINTER_COLOR), ARROW + 4);
            arrow(g, right - ARROW / 2.0f, y + LINE + 4.0f, DungeonHudState.turn(dx, dz, mc.player.getYRot()));
        }
    }

    private static int opaque(ModConfigSpec.ConfigValue<String> color) {
        return 0xFF000000 | DungeonSettings.color(color);
    }

    /** Draws a centered line with {@code extra} free pixels after the text. Returns the right end of the line. */
    private static int line(Minecraft mc, GuiGraphics g, Component text, int y, int color, int extra) {
        int width = mc.font.width(text) + extra;
        int x = (g.guiWidth() - width) / 2;
        g.fill(x - 4, y - 2, x + width + 4, y + LINE - 2, 0x99000000);
        g.drawString(mc.font, text, x, y, color, true);
        return x + width;
    }

    private static void arrow(GuiGraphics g, float centerX, float centerY, float degrees) {
        g.pose().pushPose();
        g.pose().translate(centerX, centerY, 0.0f);
        g.pose().mulPose(Axis.ZP.rotationDegrees(degrees));
        g.pose().translate(-ARROW / 2.0f, -ARROW / 2.0f, 0.0f);
        g.blit(ARROW_TEXTURE, 0, 0, ARROW, ARROW, 0.0f, 0.0f, 16, 16, 16, 16);
        g.pose().popPose();
    }
}
