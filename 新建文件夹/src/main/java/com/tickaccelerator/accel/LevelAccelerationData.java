package com.tickaccelerator.accel;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Saved per level so that active accelerations survive world reloads.
 */
public final class LevelAccelerationData extends SavedData {
    public static final String DATA_NAME = "tickaccelerator_accelerations";

    public static final SavedData.Factory<LevelAccelerationData> FACTORY =
            new SavedData.Factory<>(LevelAccelerationData::new, LevelAccelerationData::load, DataFixTypes.LEVEL);

    private final Map<BlockPos, ActiveAcceleration> active = new LinkedHashMap<>();

    public static LevelAccelerationData get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(FACTORY, DATA_NAME);
    }

    public static LevelAccelerationData load(CompoundTag tag, HolderLookup.Provider registries) {
        LevelAccelerationData data = new LevelAccelerationData();
        ListTag list = tag.getList("Accelerations", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag entry = list.getCompound(i);
            if (!entry.contains("x", Tag.TAG_INT) || !entry.contains("y", Tag.TAG_INT)
                    || !entry.contains("z", Tag.TAG_INT) || !entry.contains("multiplier", Tag.TAG_INT)
                    || !entry.contains("endGameTime", Tag.TAG_LONG)) {
                continue;
            }
            int multiplier = entry.getInt("multiplier");
            if (Multiplier.byFactor(multiplier) == null) {
                continue;
            }
            BlockPos pos = new BlockPos(entry.getInt("x"), entry.getInt("y"), entry.getInt("z"));
            long endGameTime = entry.getLong("endGameTime");
            if (endGameTime < -1L) {
                continue;
            }
            data.active.put(pos, new ActiveAcceleration(multiplier, endGameTime));
        }
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        for (Map.Entry<BlockPos, ActiveAcceleration> entry : this.active.entrySet()) {
            CompoundTag saved = new CompoundTag();
            BlockPos pos = entry.getKey();
            saved.putInt("x", pos.getX());
            saved.putInt("y", pos.getY());
            saved.putInt("z", pos.getZ());
            saved.putInt("multiplier", entry.getValue().multiplier());
            saved.putLong("endGameTime", entry.getValue().endGameTime());
            list.add(saved);
        }
        tag.put("Accelerations", list);
        return tag;
    }

    /**
     * Live view used by the server tick loop and the manager. Callers must only mutate it on the server thread.
     */
    public Map<BlockPos, ActiveAcceleration> entries() {
        return this.active;
    }

    public ActiveAcceleration get(BlockPos pos) {
        return this.active.get(pos);
    }

    public void put(BlockPos pos, ActiveAcceleration acceleration) {
        this.active.put(pos.immutable(), acceleration);
        this.setDirty();
    }

    public boolean remove(BlockPos pos) {
        if (this.active.remove(pos) != null) {
            this.setDirty();
            return true;
        }
        return false;
    }
}
