package com.jamesyusuke.pccrusher.time;

import static net.minecraft.world.level.block.Blocks.*;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.SignText;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.Half;

/** Local building coordinates. Positive Z is the street-facing facade, Y=0 is pavement. */
class Plot {
    final CityPlan plan;
    private final int x0, z0;
    private final Rotation rotation;
    private final int dx, dz;

    Plot(CityPlan plan, int x, int z, Rotation rotation) {
        this.plan = plan;
        this.x0 = x;
        this.z0 = z;
        this.rotation = rotation;
        Direction right = rotation.rotate(Direction.EAST);
        dx = right.getStepX();
        dz = right.getStepZ();
    }

    Plot(Plot site) {
        this(site.plan, site.x0, site.z0, site.rotation);
    }

    Plot at(int x, int z, Rotation turn) {
        return new Plot(plan, x0 + dx * x - dz * z, z0 + dz * x + dx * z, rotation.getRotated(turn));
    }

    // This plan is shared across worlds. Its vanilla blocks can be rotated without a LevelAccessor.
    @SuppressWarnings("deprecation")
    void p(int x, int y, int z, BlockState state) {
        plan.set(x0 + dx * x - dz * z, y, z0 + dz * x + dx * z, state.rotate(rotation));
    }

    void p(int x, int y, int z, Block block) {
        p(x, y, z, block.defaultBlockState());
    }

    void fill(int x1, int y1, int z1, int x2, int y2, int z2, Block block) {
        for (int y = y1; y <= y2; y++) {
            for (int z = z1; z <= z2; z++) {
                for (int x = x1; x <= x2; x++) p(x, y, z, block);
            }
        }
    }

    void post(int x, int z, int base, int top, Block b) {
        for (int y = base; y <= top; y++) p(x, y, z, b);
    }

    void row(int left, int right, int y, int z, Block b) {
        for (int x = left; x <= right; x++) p(x, y, z, b);
    }

    void line(int x, int y, int z, int u, int v, int w, Block block) {
        int n = Math.max(1, Math.max(Math.abs(x - u), Math.max(Math.abs(y - v), Math.abs(z - w))));
        for (int i = 0; i <= n; i++) {
            float t = i / (float) n;
            p(x + Math.round((u - x) * t), y + Math.round((v - y) * t), z + Math.round((w - z) * t), block);
        }
    }

    // A chamfered footprint. Thickness zero fills it, one gives just the exterior skin.
    void deck(int x, int y, int z, int radius, int cut, int thickness, Block block) {
        for (int i = -radius; i <= radius; i++) {
            for (int j = -radius; j <= radius; j++) {
                int a = Math.max(Math.abs(i), Math.abs(j));
                int b = Math.abs(i) + Math.abs(j);
                if (b <= 2 * radius - cut
                        && (thickness == 0 || a > radius - thickness || b > 2 * radius - cut - thickness)) {
                    p(x + i, y, z + j, block);
                }
            }
        }
    }

    void stair(int x, int y, int z, Block block, Direction facing, boolean inverted) {
        p(x, y, z,
                block.defaultBlockState()
                        .setValue(BlockStateProperties.HORIZONTAL_FACING, facing)
                        .setValue(BlockStateProperties.HALF, inverted ? Half.TOP : Half.BOTTOM));
    }

    void shutter(int x, int y, int z, Block block, Direction facing) {
        p(x, y, z,
                block.defaultBlockState()
                        .setValue(BlockStateProperties.HORIZONTAL_FACING, facing)
                        .setValue(BlockStateProperties.OPEN, true));
    }

    void leaf(int x, int y, int z, Block block) {
        p(x, y, z, block.defaultBlockState().setValue(BlockStateProperties.PERSISTENT, true));
    }

    void pendant(int x, int y, int z, int length, boolean blue) {
        post(x, z, y + 1, y + length, CHAIN);
        p(x, y, z, (blue ? SOUL_LANTERN : LANTERN).defaultBlockState().setValue(BlockStateProperties.HANGING, true));
    }

    void ladder(int x, int z, int from, int to, Block support) {
        post(x, z - 1, from, to, support);
        for (int y = from; y <= to; y++) {
            p(x, y, z, LADDER.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH));
        }
    }

    void sign(int x, int y, int z, SignText text) {
        p(x, y, z, DARK_OAK_WALL_SIGN.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH));
        plan.label(x0 + dx * x - dz * z, y, z0 + dz * x + dx * z, text);
    }

    static int pattern(int x, int y, int z) {
        int n = 73471 * x + 91243 * z + y * 15731;
        n = (n ^ n >>> 13) * 0x45d9f3b;
        return (n ^ n >>> 16) & 0x7fffffff;
    }

    static Block stone(int x, int y, int z) {
        return switch (pattern(x, y, z) % 11) {
            case 0 -> CRACKED_STONE_BRICKS;
            case 1 -> y < 4 ? MOSSY_STONE_BRICKS : ANDESITE;
            case 2, 3 -> STONE;
            default -> STONE_BRICKS;
        };
    }
}
