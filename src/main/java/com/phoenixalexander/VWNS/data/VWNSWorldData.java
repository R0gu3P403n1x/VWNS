package com.phoenixalexander.VWNS.data;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.LongTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.HashSet;
import java.util.Set;

public class VWNSWorldData extends SavedData {
    private static final String DATA_NAME = "vwns_state";
    private final Set<Long> processedVillages = new HashSet<>();

    public static VWNSWorldData get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(
                new Factory<>(VWNSWorldData::new, VWNSWorldData::load),
                DATA_NAME
        );
    }

    public boolean isProcessed(BlockPos villageCenter) {
        return processedVillages.contains(villageCenter.asLong());
    }

    public void markProcessed(BlockPos villageCenter) {
        if (processedVillages.add(villageCenter.asLong())) {
            setDirty();
        }
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        for (long packedPos : processedVillages) {
            list.add(LongTag.valueOf(packedPos));
        }
        tag.put("processedVillages", list);
        return tag;
    }

    public static VWNSWorldData load(CompoundTag tag, HolderLookup.Provider registries) {
        VWNSWorldData data = new VWNSWorldData();
        ListTag list = tag.getList("processedVillages", Tag.TAG_LONG);
        for (Tag entry : list) {
            if (entry instanceof LongTag longTag) {
                data.processedVillages.add(longTag.getAsLong());
            }
        }
        return data;
    }
}