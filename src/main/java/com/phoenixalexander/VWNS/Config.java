package com.phoenixalexander.VWNS;

import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.config.ModConfigEvent;
import net.neoforged.neoforge.common.ModConfigSpec;

@EventBusSubscriber(modid = VWNS.MODID)
public class Config {
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    public static final ModConfigSpec.IntValue WAYSTONE_SEARCH_RADIUS = BUILDER
            .comment("Horizontal radius in blocks around a village center or [Area] sign to search for a waystone. Only the single closest waystone is affected.")
            .defineInRange("waystoneSearchRadius", 96, 16, 256);

    public static final ModConfigSpec.BooleanValue OVERWRITE_EXISTING_WAYSTONE_NAME = BUILDER
            .comment("Whether to rename a waystone if it already has a custom name.")
            .define("overwriteExistingWaystoneName", false);

    static final ModConfigSpec SPEC = BUILDER.build();

    public static int waystoneSearchRadius;
    public static boolean overwriteExistingWaystoneName;

    @SubscribeEvent
    static void onLoad(final ModConfigEvent event) {
        waystoneSearchRadius = WAYSTONE_SEARCH_RADIUS.get();
        overwriteExistingWaystoneName = OVERWRITE_EXISTING_WAYSTONE_NAME.get();
    }
}