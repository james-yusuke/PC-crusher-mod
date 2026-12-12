package com.jamesyusuke.pccrusher.boss;

import com.jamesyusuke.pccrusher.island.Landmark;
import com.jamesyusuke.pccrusher.island.SpawnIsland;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public enum BossArena {
    FORT(Landmark.FORT, BossKind.BULWARK, -7, -34, Blocks.STONE_BRICKS, Blocks.CUT_COPPER, Blocks.WAXED_OXIDIZED_CUT_COPPER),
    MAZE(Landmark.MAZE, BossKind.STALKER, 56, -36, Blocks.DEEPSLATE_BRICKS, Blocks.POLISHED_BLACKSTONE_BRICKS, Blocks.AMETHYST_BLOCK),
    TEMPLE(Landmark.TEMPLE, BossKind.SUNKEEPER, -72, -85, Blocks.SMOOTH_SANDSTONE, Blocks.CUT_SANDSTONE, Blocks.WAXED_CUT_COPPER),
    GLACIAL_CAVE(Landmark.CAVE_ONE, BossKind.GLACIER, 146, 101, Blocks.POLISHED_DIORITE, Blocks.PACKED_ICE, Blocks.BLUE_ICE),
    WINTER_CAVE(Landmark.CAVE_TWO, BossKind.WINTERBLADE, 4, 91, Blocks.QUARTZ_BRICKS, Blocks.POLISHED_DEEPSLATE, Blocks.BLUE_ICE),
    FORGE(null, BossKind.FORGE_WARDEN, 71, -125, Blocks.POLISHED_BLACKSTONE_BRICKS, Blocks.NETHER_BRICKS, Blocks.SHROOMLIGHT),
    ECLIPSE(null, BossKind.ECLIPSE_KING, -105, -146, Blocks.POLISHED_BLACKSTONE, Blocks.DEEPSLATE_TILES, Blocks.CRYING_OBSIDIAN),
    RUSH(null, null, 10, -193, Blocks.DEEPSLATE_TILES, Blocks.PURPUR_BLOCK, Blocks.SEA_LANTERN);

    private static final BossArena[] ARENAS = values();
    private static final int HALF_SIZE = 16;

    static BossArena byId(int id) {
        return id >= 0 && id < ARENAS.length ? ARENAS[id] : null;
    }

    final BossKind boss;
    private final Landmark landmark;
    final int x;
    final int z;
    private final Block floor;
    private final Block trim;
    private final Block accent;

    BossArena(Landmark landmark, BossKind boss, int x, int z, Block floor, Block trim, Block accent) {
        this.landmark = landmark;
        this.boss = boss;
        this.x = x;
        this.z = z;
        this.floor = floor;
        this.trim = trim;
        this.accent = accent;
    }

    public static Block surfaceAt(int x, int z) {
        for (BossArena arena : ARENAS) {
            int dx = x - arena.x;
            int dz = z - arena.z;
            if (dx >= -HALF_SIZE && dx < HALF_SIZE && dz >= -HALF_SIZE && dz < HALF_SIZE) {
                return arena.surface(dx, dz);
            }
        }
        return Blocks.GRASS_BLOCK;
    }

    private Block surface(int dx, int dz) {
        int ax = Math.abs(2 * dx + 1);
        int az = Math.abs(2 * dz + 1);
        int squaredRadius = ax * ax + az * az;
        if ((ax == 27 && az == 27) || ax + az == 12 || (squaredRadius >= 461 && squaredRadius <= 533)) {
            return accent;
        }
        if (ax >= 29 || az >= 29 || ((ax == 1 || az == 1) && ax + az >= 24)) {
            return trim;
        }
        return floor;
    }

    BlockPos center() {
        return new BlockPos(x, SpawnIsland.SURFACE_Y + 1, z);
    }

    AABB bounds() {
        int y = center().getY();
        return new AABB(x - HALF_SIZE, y - 2, z - HALF_SIZE, x + HALF_SIZE, y + 10, z + HALF_SIZE);
    }

    public Area areaAt(BlockPos pos) {
        if (bounds().contains(Vec3.atBottomCenterOf(pos))) {
            return Area.ARENA;
        }
        return landmark != null && landmark.containsStagePosition(pos) ? Area.LANDMARK : null;
    }

    public boolean contains(BlockPos pos) {
        return areaAt(pos) != null;
    }

    public enum Area {
        ARENA,
        LANDMARK
    }
}
