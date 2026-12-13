package com.jamesyusuke.pccrusher.time;

import java.util.HashSet;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.Vec3;

/** Only record tiles erased by a cast, including across a server stop mid-attack. */
final class BrokenTiles extends SavedData {
    private static final Factory<BrokenTiles> FACTORY = new Factory<>(BrokenTiles::new, (tag, registries) -> {
        BrokenTiles floor = new BrokenTiles();
        for (long id : tag.getLongArray("tiles")) floor.tiles.add(BlockPos.of(id));
        return floor;
    });
    private final Set<BlockPos> tiles = new HashSet<>();

    static BrokenTiles get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(FACTORY, "pc_crusher_broken_dial");
    }

    void shatter(ServerLevel level, Vec3 center) {
        if (level.dimension() != Era.ZERO_HOUR.key || !level.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING)) return;
        BlockPos origin = BlockPos.containing(center.x, Era.FLOOR, center.z);
        for (BlockPos cursor : BlockPos.betweenClosed(origin.offset(-4, 0, -4), origin.offset(4, 0, 4))) {
            int x = cursor.getX(), z = cursor.getZ();
            if (x * x + z * z > 21 * 21 || cursor.distSqr(origin) > 16 || !level.hasChunkAt(cursor)) continue;
            if (level.getBlockState(cursor).is(ChronoHall.tile(x, z))
                    && level.getBlockState(cursor.below()).is(Blocks.RED_STAINED_GLASS)
                    && level.setBlock(cursor, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS)) {
                tiles.add(cursor.immutable());
                setDirty();
            }
        }
    }

    void rewind(ServerLevel level) {
        if (level.dimension() != Era.ZERO_HOUR.key || tiles.isEmpty()) return;
        tiles.removeIf(pos -> {
            if (!level.hasChunkAt(pos)) return false;
            if (level.isEmptyBlock(pos) && level.getBlockState(pos.below()).is(Blocks.RED_STAINED_GLASS)) {
                level.setBlockAndUpdate(pos, ChronoHall.tile(pos.getX(), pos.getZ()).defaultBlockState());
            }
            return true;
        });
        setDirty();
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putLongArray("tiles", tiles.stream().mapToLong(BlockPos::asLong).toArray());
        return tag;
    }
}
