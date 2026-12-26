package com.dwurdy.dungeonworld;

import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * The settings a client has to know: which blocks can be broken and placed (it decides by itself whether
 * to start digging) and the sky colors. Sent on login and whenever they change.
 */
public record DungeonRules(List<String> placeable, List<String> breakable, int dayColor, int nightColor) implements CustomPacketPayload {
    public static final Type<DungeonRules> TYPE = new Type<>(DungeonWorld.id("rules"));
    public static final StreamCodec<RegistryFriendlyByteBuf, DungeonRules> CODEC = StreamCodec.composite(
        ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()), DungeonRules::placeable,
        ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()), DungeonRules::breakable,
        ByteBufCodecs.INT, DungeonRules::dayColor,
        ByteBufCodecs.INT, DungeonRules::nightColor,
        DungeonRules::new);
    /** What a server without this packet does. */
    private static final DungeonRules DEFAULT = new DungeonRules(List.of("minecraft:ladder", "minecraft:scaffolding"), List.of(), 0xFF8C24, 0x38060C);

    private static DungeonRules sent;
    private static volatile DungeonRules received = DEFAULT;
    private static volatile IdList receivedPlaceable = new IdList(DEFAULT.placeable);
    private static volatile IdList receivedBreakable = new IdList(DEFAULT.breakable);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    private static DungeonRules current() {
        return new DungeonRules(List.copyOf(DungeonSettings.PLACEABLE_BLOCKS.get()), List.copyOf(DungeonSettings.BREAKABLE_BLOCKS.get()),
            DungeonSettings.color(DungeonSettings.DAY_COLOR), DungeonSettings.color(DungeonSettings.NIGHT_COLOR));
    }

    static void login(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            send(player, current());
        }
    }

    /** Picks up changes from the command and from edits of the file alike. */
    static void tick(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        if (server.getTickCount() % 20 != 0) {
            return;
        }
        DungeonRules now = current();
        if (!now.equals(sent)) {
            sent = now;
            server.getPlayerList().getPlayers().forEach(player -> send(player, now));
        }
    }

    /** Players with an older version of the mod can still join and just don't get this. */
    private static void send(ServerPlayer player, DungeonRules rules) {
        if (player.connection.hasChannel(TYPE)) {
            PacketDistributor.sendToPlayer(player, rules);
        }
    }

    static void receive(DungeonRules rules) {
        receivedPlaceable = new IdList(rules.placeable);
        receivedBreakable = new IdList(rules.breakable);
        received = rules;
    }

    static void forget() {
        receive(DEFAULT);
    }

    static DungeonRules client() {
        return received;
    }

    /** A torch on a wall is a block of its own, but whoever lists minecraft:torch means both. So the block of the item counts too. */
    private static boolean matches(IdList list, Block block) {
        return listed(list, block) || block.asItem() instanceof BlockItem item && item.getBlock() != block && listed(list, item.getBlock());
    }

    private static boolean listed(IdList list, Block block) {
        return list.matches(BuiltInRegistries.BLOCK.getKey(block), tag -> block.builtInRegistryHolder().is(TagKey.create(Registries.BLOCK, tag)));
    }

    public static boolean placeable(Level level, Block block) {
        return matches(level.isClientSide ? receivedPlaceable : DungeonSettings.PLACEABLE.get(), block);
    }

    /** False for everything that is not a block, such as buckets and item frames. */
    public static boolean placeable(Level level, ItemStack stack) {
        return stack.getItem() instanceof BlockItem item && placeable(level, item.getBlock());
    }

    public static boolean breakable(Level level, Block block) {
        return matches(level.isClientSide ? receivedBreakable : DungeonSettings.BREAKABLE.get(), block);
    }
}
