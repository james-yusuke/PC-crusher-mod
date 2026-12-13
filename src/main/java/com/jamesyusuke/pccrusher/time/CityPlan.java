package com.jamesyusuke.pccrusher.time;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.entity.SignText;
import net.minecraft.world.level.block.state.BlockState;

// One immutable-after-construction plan per era. Sparse horizontal slices avoid storing the
// empty sky above each street. Decoration workers never write to neighboring chunks.
final class CityPlan {
    private static final int BASE = -6;
    private static final int LAYERS = 256 - Era.FLOOR - BASE;
    private final Map<Long, BlockState[][]> chunks = new HashMap<>();
    private final Map<Long, Map<BlockPos, SignText>> signs = new HashMap<>();

    void label(int x, int y, int z, SignText text) {
        signs.computeIfAbsent(ChunkPos.asLong(x >> 4, z >> 4), unused -> new HashMap<>())
                .put(new BlockPos(x & 15, y, z & 15), text);
    }

    void set(int x, int y, int z, BlockState state) {
        long key = ChunkPos.asLong(x >> 4, z >> 4);
        BlockState[][] chunk = chunks.computeIfAbsent(key, unused -> new BlockState[LAYERS][]);
        if (chunk[y - BASE] == null) {
            chunk[y - BASE] = new BlockState[256];
        }
        chunk[y - BASE][(x & 15) | ((z & 15) << 4)] = state;
    }

    void place(WorldGenLevel level, ChunkPos local, ChunkPos pos) {
        place(level, local, pos, Era.FLOOR);
    }

    void place(WorldGenLevel level, ChunkPos local, ChunkPos pos, int floor) {
        BlockState[][] chunk = chunks.get(local.toLong());
        if (chunk == null) {
            return;
        }
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (int layer = 0; layer < chunk.length; layer++) {
            BlockState[] slice = chunk[layer];
            if (slice == null) continue;
            for (int i = 0; i < slice.length; i++) {
                if (slice[i] != null) {
                    cursor.set(pos.getMinBlockX() + (i & 15), floor + BASE + layer, pos.getMinBlockZ() + (i >> 4));
                    level.setBlock(cursor, slice[i], Block.UPDATE_CLIENTS);
                }
            }
        }
        // The sign has no live level during decoration. Load its initial data without sending updates.
        var labels = signs.get(local.toLong());
        if (labels == null) return;
        var registries = level.registryAccess();
        var ops = registries.createSerializationContext(NbtOps.INSTANCE);
        labels.forEach((relative, text) -> {
            BlockPos target = relative.offset(pos.getMinBlockX(), floor, pos.getMinBlockZ());
            if (level.getBlockEntity(target) instanceof SignBlockEntity sign) {
                CompoundTag tag = new CompoundTag();
                tag.put("front_text", SignText.DIRECT_CODEC.encodeStart(ops, text).getOrThrow());
                tag.putBoolean("is_waxed", true);
                sign.loadCustomOnly(tag, registries);
            }
        });
    }
}
