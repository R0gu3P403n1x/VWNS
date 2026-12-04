package com.phoenixalexander.VWNS.events;

import com.phoenixalexander.VWNS.Config;
import com.phoenixalexander.VWNS.VWNS;
import com.phoenixalexander.VWNS.data.VWNSWorldData;
import com.serilum.areas.neoforge.api.AreaEnterEvent;
import net.blay09.mods.waystones.api.MutableWaystone;
import net.blay09.mods.waystones.api.Waystone;
import net.blay09.mods.waystones.api.WaystonesAPI;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.server.ServerLifecycleHooks;

import java.util.Comparator;
import java.util.Optional;
import java.util.Set;

@EventBusSubscriber(modid = VWNS.MODID)
public final class VWNSHandler {
    private static final Set<ResourceLocation> WAYSTONE_BLOCKS = Set.of(
            ResourceLocation.fromNamespaceAndPath("waystones", "waystone"),
            ResourceLocation.fromNamespaceAndPath("waystones", "mossy_waystone"),
            ResourceLocation.fromNamespaceAndPath("waystones", "sandy_waystone"),
            ResourceLocation.fromNamespaceAndPath("waystones", "stone_brick_waystone"),
            ResourceLocation.fromNamespaceAndPath("waystones", "nether_brick_waystone"),
            ResourceLocation.fromNamespaceAndPath("waystones", "end_stone_brick_waystone")
    );

    private static final Comparator<BlockPos> TIE_BREAKER = Comparator
            .<BlockPos>comparingInt(pos -> pos.getY())
            .thenComparingInt(pos -> pos.getX())
            .thenComparingInt(pos -> pos.getZ());

    private VWNSHandler() {}

    @SubscribeEvent
    public static void onAreaEnter(AreaEnterEvent event) {
        try {
            if (event == null) {
                return;
            }

            String areaName = event.getAreaName();
            if (areaName == null || areaName.isBlank()) {
                return;
            }
            String trimmedName = areaName.trim();

            MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
            if (server == null) {
                return;
            }

            Player player = event.getPlayer();
            Level playerLevel = (player != null) ? player.level() : null;
            ServerLevel targetLevel = (playerLevel != null)
                    ? server.getLevel(playerLevel.dimension())
                    : server.overworld();
            if (targetLevel == null) {
                targetLevel = server.overworld();
            }

            BlockPos playerPos = (player != null) ? player.blockPosition().immutable() : BlockPos.ZERO;
            BlockPos rawSignPos = event.getSignPos();
            BlockPos searchOrigin = (rawSignPos != null && !rawSignPos.equals(BlockPos.ZERO))
                    ? rawSignPos.immutable()
                    : playerPos;

            int eventRadius = Math.max(0, event.getRadius());
            final ServerLevel levelFinal = targetLevel;
            final BlockPos originFinal = searchOrigin;
            final BlockPos fallbackFinal = playerPos;

            server.execute(() -> processAreaSync(levelFinal, originFinal, fallbackFinal, eventRadius, trimmedName));
        } catch (Throwable t) {
            VWNS.LOGGER.error("VWNS error handling AreaEnterEvent", t);
        }
    }

    private static void processAreaSync(ServerLevel level, BlockPos searchOrigin, BlockPos fallbackPos,
                                        int eventRadius, String villageName) {
        try {
            if (level == null || searchOrigin == null || searchOrigin.equals(BlockPos.ZERO)) {
                return;
            }

            VWNSWorldData worldData = VWNSWorldData.get(level);
            if (worldData.isProcessed(searchOrigin)) {
                return;
            }

            int searchRadius = Math.max(Config.waystoneSearchRadius, eventRadius);
            Optional<BlockPos> closestWaystone = findClosestSurfaceWaystone(level, searchOrigin, searchRadius);
            if (closestWaystone.isEmpty() && fallbackPos != null && !fallbackPos.equals(BlockPos.ZERO)
                    && !searchOrigin.equals(fallbackPos)) {
                closestWaystone = findClosestSurfaceWaystone(level, fallbackPos, searchRadius);
            }

            if (closestWaystone.isEmpty()) {
                return;
            }

            BlockPos waystonePos = closestWaystone.get();
            Optional<Waystone> optionalWaystone = WaystonesAPI.getWaystoneAt(level, waystonePos);
            if (optionalWaystone.isEmpty()) {
                return;
            }

            if (applyWaystoneName(optionalWaystone.get(), waystonePos, villageName)) {
                worldData.markProcessed(searchOrigin);
            }
        } catch (Throwable t) {
            VWNS.LOGGER.error("VWNS error syncing waystone for area '{}'", villageName, t);
        }
    }

    private static Optional<BlockPos> findClosestSurfaceWaystone(ServerLevel level, BlockPos center, int radius) {
        int minX = center.getX() - radius;
        int maxX = center.getX() + radius;
        int minZ = center.getZ() - radius;
        int maxZ = center.getZ() + radius;

        int minChunkX = SectionPos.blockToSectionCoord(minX);
        int maxChunkX = SectionPos.blockToSectionCoord(maxX);
        int minChunkZ = SectionPos.blockToSectionCoord(minZ);
        int maxChunkZ = SectionPos.blockToSectionCoord(maxZ);

        BlockPos bestSurfacePos = null;
        double bestSurfaceDistSqr = Double.MAX_VALUE;

        BlockPos bestAnyPos = null;
        double bestAnyDistSqr = Double.MAX_VALUE;

        double maxDistSqr = (double) radius * radius;

        for (int cx = minChunkX; cx <= maxChunkX; cx++) {
            for (int cz = minChunkZ; cz <= maxChunkZ; cz++) {
                LevelChunk loadedChunk = level.getChunkSource().getChunkNow(cx, cz);
                if (loadedChunk == null) {
                    continue;
                }
                for (BlockPos pos : loadedChunk.getBlockEntitiesPos()) {
                    double dx = pos.getX() - center.getX();
                    double dz = pos.getZ() - center.getZ();
                    double horizDistSqr = dx * dx + dz * dz;
                    if (horizDistSqr > maxDistSqr) {
                        continue;
                    }

                    BlockState state = loadedChunk.getBlockState(pos);
                    ResourceLocation blockId = BuiltInRegistries.BLOCK.getKey(state.getBlock());
                    if (!WAYSTONE_BLOCKS.contains(blockId)) {
                        continue;
                    }

                    BlockPos basePos = isWaystoneBlock(level.getBlockState(pos.below())) ? pos.below() : pos;
                    double distSqr = basePos.distSqr(center);

                    if (bestAnyPos == null
                            || distSqr < bestAnyDistSqr
                            || (distSqr == bestAnyDistSqr && TIE_BREAKER.compare(basePos, bestAnyPos) < 0)) {
                        bestAnyPos = basePos.immutable();
                        bestAnyDistSqr = distSqr;
                    }

                    if (hasAirAbove(level, basePos)
                            && (bestSurfacePos == null
                            || distSqr < bestSurfaceDistSqr
                            || (distSqr == bestSurfaceDistSqr && TIE_BREAKER.compare(basePos, bestSurfacePos) < 0))) {
                        bestSurfacePos = basePos.immutable();
                        bestSurfaceDistSqr = distSqr;
                    }
                }
            }
        }

        return Optional.ofNullable(bestSurfacePos != null ? bestSurfacePos : bestAnyPos);
    }

    private static boolean hasAirAbove(ServerLevel level, BlockPos basePos) {
        BlockPos topPos = isWaystoneBlock(level.getBlockState(basePos.above())) ? basePos.above() : basePos;
        return level.getBlockState(topPos.above()).isAir();
    }

    private static boolean isWaystoneBlock(BlockState state) {
        return WAYSTONE_BLOCKS.contains(BuiltInRegistries.BLOCK.getKey(state.getBlock()));
    }

    private static boolean applyWaystoneName(Waystone waystone, BlockPos waystonePos, String villageName) {
        if (waystone.hasName() && !waystone.wasGenerated() && !Config.overwriteExistingWaystoneName) {
            return true;
        }

        if (!(waystone instanceof MutableWaystone mutableWaystone)) {
            VWNS.LOGGER.warn("VWNS waystone at {} is not mutable ({}); cannot sync name '{}'",
                    waystonePos, waystone.getClass().getName(), villageName);
            return true;
        }

        mutableWaystone.setName(Component.literal(villageName));
        VWNS.LOGGER.info("VWNS named waystone at {} '{}'", waystonePos, villageName);
        return true;
    }
}