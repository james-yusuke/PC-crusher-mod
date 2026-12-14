package com.jamesyusuke.pccrusher.time;

import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexBuffer;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.util.IdentityHashMap;
import java.util.Random;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;

/** Snapshot only exposed voxel faces and the new faces along fault lines. UV2 stores each
 * fragment's pivot instead of lightmap coordinates. The GPU moves each piece as a rigid body. */
final class FractureMesh {
    private static final int SIZE = 144;
    private static final int DEPTH = 6;
    private static final int HEIGHT = 44;
    private static final int MAX_QUADS = 180_000;
    private static final Direction[] FACES = Direction.values();
    private final long[] columns = new long[SIZE * SIZE];
    private final int[] pivots = new int[SIZE * SIZE];
    private final IdentityHashMap<BlockState, TextureAtlasSprite> sprites = new IdentityHashMap<>();
    private final Minecraft mc = Minecraft.getInstance();
    private final TextureAtlasSprite turf = mc.getTextureAtlas(InventoryMenu.BLOCK_ATLAS)
            .apply(ResourceLocation.withDefaultNamespace("block/grass_block_top"));
    private int quads;

    static VertexBuffer capture(ClientLevel level, BlockPos origin) {
        return new FractureMesh().build(level, origin);
    }

    private VertexBuffer build(ClientLevel level, BlockPos origin) {
        var pos = new BlockPos.MutableBlockPos();
        int x0 = origin.getX() - SIZE / 2, z0 = origin.getZ() - 90;
        for (int i = 0; i < columns.length; i++) {
            int x = i % SIZE, z = i / SIZE;
            pos.set(x0 + x, origin.getY(), z0 + z);
            var chunk = level.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4);
            if (chunk == null) continue;
            pivots[i] = pivot(x, z);
            for (int k = 0; k < HEIGHT; k++) {
                pos.setY(origin.getY() + k - DEPTH);
                BlockState block = chunk.getBlockState(pos);
                if (!block.isAir() && block.getRenderShape() == RenderShape.MODEL) columns[i] |= 1L << k;
            }
        }
        var out = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.BLOCK);
        for (int i = 0; i < columns.length && quads < MAX_QUADS; i++) {
            int x = i % SIZE, z = i / SIZE;
            long voxels = columns[i];
            if (voxels == 0) continue;
            for (Direction face : FACES) {
                int nx = x + face.getStepX(), nz = z + face.getStepZ(), j = nx + SIZE * nz;
                long exposed = voxels;
                if (face == Direction.UP) exposed &= ~(voxels >>> 1);
                else if (face == Direction.DOWN) exposed &= ~(voxels << 1);
                else if (nx >= 0 && nz >= 0 && nx < SIZE && nz < SIZE && pivots[i] == pivots[j]) exposed &= ~columns[j];
                while (exposed != 0) {
                    int k = Long.numberOfTrailingZeros(exposed);
                    exposed &= exposed - 1;
                    pos.set(x0 + x, origin.getY() + k - DEPTH, z0 + z);
                    BlockState state = level.getBlockState(pos);
                    boolean grass = state.is(Blocks.GRASS_BLOCK) && face == Direction.UP;
                    TextureAtlasSprite sprite = grass ? turf : sprite(state);
                    int color = grass || state.is(BlockTags.LEAVES)
                            ? mc.getBlockColors().getColor(state, level, pos, 0) : 0xffffff;
                    quad(out, face, x - SIZE / 2, k - DEPTH, z - 90, 1, sprite, color, pivots[i]);
                }
            }
        }
        // Smaller chips peel off ahead of their parent slabs. Their motion uses a separate impulse.
        Random rng = new Random(3819);
        for (int i = 0; i < 1250; i++) {
            int col = rng.nextInt(columns.length);
            if (columns[col] == 0) continue;
            int y = 63 - Long.numberOfLeadingZeros(columns[col]) - DEPTH;
            int x = col % SIZE - SIZE / 2, z = col / SIZE - 90;
            float size = .12F + rng.nextFloat() * .54F;
            TextureAtlasSprite chip = sprite((i % 4 == 0 ? Blocks.GLOWSTONE : Blocks.STONE).defaultBlockState());
            for (Direction face : FACES) quad(out, face, x, y, z, size, chip, 0xffffff, pivots[col] + 512);
        }
        var mesh = out.build();
        if (mesh == null) return null;
        var vbo = new VertexBuffer(VertexBuffer.Usage.STATIC);
        vbo.bind();
        vbo.upload(mesh);
        VertexBuffer.unbind();
        return vbo;
    }

    private TextureAtlasSprite sprite(BlockState state) {
        return sprites.computeIfAbsent(state, s -> mc.getBlockRenderer().getBlockModel(s).getParticleIcon());
    }

    // Jittered Voronoi cells give the fracture boundaries a stair-stepped Minecraft silhouette.
    private static int pivot(int x, int z) {
        int min = Integer.MAX_VALUE, result = 0;
        for (int a = x / 7 - 1; a <= x / 7 + 1; a++) {
            for (int b = z / 7 - 1; b <= z / 7 + 1; b++) {
                int seed = (a * 73428767) ^ (b * 912931);
                seed ^= seed >>> 11;
                int u = 7 * a + (seed & 7), v = 7 * b + ((seed >>> 8) & 7);
                int dist = (x - u) * (x - u) + (z - v) * (z - v);
                if (dist < min) {
                    min = dist;
                    result = (u - SIZE / 2 + 128) | ((v - 90 + 128) << 16);
                }
            }
        }
        return result;
    }

    private void quad(BufferBuilder out, Direction dir, float x, float y, float z, float size,
            TextureAtlasSprite sprite, int color, int pivot) {
        quads++;
        int dx = dir.getStepX(), dy = dir.getStepY(), dz = dir.getStepZ();
        // Right and up axes form a right-handed basis with the face normal.
        float rx = dy != 0 ? 1 : dz, rz = -dx, uy = 1 - Math.abs(dy), uz = -dy;
        float h = size * .5F;
        for (int i = 0; i < 4; i++) {
            float a = i == 0 || i == 3 ? -h : h, b = i < 2 ? -h : h;
            // Mark only outer corners of a shard, so the glow traces the actual breaks.
            int edge = 0;
            if (dy == 1 && size == 1) {
                int col = ((int) z + 90) * SIZE + (int) x + SIZE / 2;
                int nx = col + (a < 0 ? -1 : 1);
                int nz = col + (b < 0 ? SIZE : -SIZE);
                if (nx < 0 || nx >= pivots.length || nz < 0 || nz >= pivots.length
                        || pivots[nx] != pivot || pivots[nz] != pivot) edge = 255;
            }
            out.addVertex(x + h * (1 + dx) + a * rx, y + h * (1 + dy) + b * uy, z + h * (1 + dz) + a * rz + b * uz)
                    .setColor((edge << 24) | (color & 0xffffff))
                    .setUv(a < 0 ? sprite.getU0() : sprite.getU1(), b < 0 ? sprite.getV1() : sprite.getV0())
                    .setLight(pivot).setNormal(dx, dy, dz);
        }
    }
}
