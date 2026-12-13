package com.jamesyusuke.pccrusher.time;

import static net.minecraft.core.Direction.*;
import static net.minecraft.world.level.block.Blocks.*;

import net.minecraft.world.level.block.Block;

/** Shops at pavement level, a public mezzanine at +8 and an office tower above it. */
final class NeonTower extends Plot {
    private record Cladding(Block metal, Block trim, Block light, Block glass, Block lens) {}
    private static final Cladding[] PALETTE = {
            new Cladding(BLACK_CONCRETE, CYAN_CONCRETE, SEA_LANTERN, BLUE_STAINED_GLASS, CYAN_STAINED_GLASS),
            new Cladding(POLISHED_BLACKSTONE, MAGENTA_CONCRETE, PEARLESCENT_FROGLIGHT, PURPLE_STAINED_GLASS,
                    MAGENTA_STAINED_GLASS),
            new Cladding(GRAY_CONCRETE, LIGHT_BLUE_CONCRETE, SEA_LANTERN, GRAY_STAINED_GLASS, LIGHT_BLUE_STAINED_GLASS),
            new Cladding(DEEPSLATE_TILES, ORANGE_CONCRETE, SHROOMLIGHT, BLACK_STAINED_GLASS, ORANGE_STAINED_GLASS)};
    // Backlit shop signs: star, moon, flower, sky.
    private static final int[][] SIGNS = {{62, 34, 62, 34, 62, 8, 62, 72, 62, 8, 127},
            {62, 34, 34, 62, 34, 34, 62, 34, 34, 66, 6}, {20, 127, 20, 0, 34, 100, 50, 36, 42, 34, 30},
            {8, 127, 65, 20, 34, 0, 62, 8, 8, 8, 127}};

    private final Cladding c;
    private final int type;
    private final int height;

    NeonTower(Plot site, int variant, int floors) {
        super(site);
        type = variant % 4;
        c = PALETTE[(variant / 4) % 4];
        height = 12 + 4 * floors;
    }

    void build() {
        fill(-6, 1, -6, 6, 1, 6, AIR);
        for (int y = 0; y <= height; y++) {
            boolean base = y < 12;
            int r = radius(y);
            int cut = base ? 2 : type == 1 ? 4 : type == 2 ? 1 : 2;
            boolean floor = y % 4 == 0;
            Block metal = !base && type == 2 && y % 12 == 0 ? QUARTZ_BRICKS : c.metal;
            deck(0, y, 0, r, cut, floor ? 0 : 1, floor ? metal : c.glass);
            if (floor) {
                p(0, y, 0, c.light);
                for (int i : new int[] {-3, 3}) {
                    p(i, y, 1, c.light);
                    p(1, y, i, c.light);
                }
            }
            if (y == 4 || y == 8 || y == 12 || y == height || type == 1 && y % 12 == 0) {
                deck(0, y, 0, r + 1, cut + 1, 1, c.trim);
                deck(0, y - 1, 0, r, cut, 1, c.light);
            }
            if (!base && type == 3 && y % 12 == 0) {
                deck(0, y, 0, r + 1, cut + 1, 1, SMOOTH_QUARTZ);
                for (int x = -3; x <= 3; x++) {
                    leaf(x, y + 1, r + 1, AZALEA_LEAVES);
                }
            }
            for (int s : new int[] {-1, 1}) {
                for (int side : new int[] {-1, 1}) {
                    int u = s * (r - cut);
                    p(u, y, side * r, metal);
                    p(side * r, y, u, metal);
                    if (!base && (type == 0 || type == 2)) {
                        p(u, y, side * (r + 1), s == 1 ? c.light : c.trim);
                        p(u, y, side * (r + 2), s == 1 ? c.lens : c.metal);
                    }
                    if (y > 0 && y % 4 == 2 && (y / 4 + side * 3 + s) % 3 != 0) {
                        p(s * 2, y, side * (r - 1), c.light);
                    }
                }
                if (type == 0 || base) {
                    p(r * s, y, 0, c.trim);
                    p((r + 1) * s, y, 0, c.light);
                } else if (type == 1) {
                    int offset = Math.round(3 * (float) Math.sin(y * 0.19));
                    p(r * s, y, offset, c.light);
                    p((r + 1) * s, y, offset, c.lens);
                } else if (type == 2) {
                    int q = 4 - Math.abs(y % 16 - 8);
                    p(r * s, y, q, c.light);
                    p(r * s, y, q + 1, c.trim);
                }
            }
        }
        for (int s : new int[] {-1, 1}) {
            // Street entrances. Mezzanine doors are cut only where a footbridge meets a tower.
            fill(-1, 1, s * 7, 1, 3, s * 7, AIR);
            row(-2, 2, 4, s * 8, c.light);
            row(-2, 2, 3, s * 8, c.lens);
        }
        roof();
        lobby();
        sign();
        ladder(-3, -2, 1, height, DEEPSLATE_TILES);
    }

    private int radius(int y) {
        if (y <= 12) return 7;
        return switch (type) {
            case 0 -> y > height - 12 ? 4 : 6;
            case 1 -> 7;
            case 2 -> y > height - 8 ? 5 : 6;
            default -> y > height - 8 ? 4 : y > height - 20 ? 5 : 7;
        };
    }

    private void roof() {
        int r = radius(height);
        if (type == 2) {
            for (int i = -4; i <= 4; i++) {
                int top = height + 7 + i;
                fill(i, height + 1, -3, i, top, 3, c.glass);
                line(i, top, -3, i, top, 3, c.light);
                p(i, top + 1, 0, c.lens);
            }
        } else if (type == 1) {
            for (int i = 1; i <= 7; i++) {
                deck(0, height + i, 0, 4, 2, 1, i % 4 == 0 ? c.light : c.lens);
            }
            deck(0, height + 8, 0, 6, 3, 1, c.light);
            deck(0, height + 9, 0, 6, 3, 1, c.trim);
        } else {
            for (int y = 1; y <= 9; y++) {
                deck(0, height + y, 0, Math.max(1, r - y / 2 - 1), 1, 1, y % 3 == 1 ? c.light : c.metal);
            }
        }
        post(0, 0, height + 1, height + 12, c.trim);
        post(0, 0, height + 13, height + 16, END_ROD);
        p(0, height + 17, 0, REDSTONE_BLOCK);
        // A landing around the access hatch on each roof.
        fill(-3, height + 1, -2, -2, height + 3, -1, AIR);
        fill(-3, height, -2, -2, height, -1, c.metal);
    }

    private void lobby() {
        // Open the first two storeys into a galleried entrance. Both axes remain walkable.
        fill(-2, 4, -3, 2, 4, 3, AIR);
        for (int s : new int[] {-1, 1}) {
            for (int z = -3; z <= 3; z++) {
                p(s * 3, 4, z, c.light);
                p(s * 3, 5, z, c.lens);
                if (z % 2 == 0) {
                    p(5 * s, 5, z, QUARTZ_BRICKS);
                    leaf(5 * s, 6, z, FLOWERING_AZALEA_LEAVES);
                }
            }
            row(-2, 2, 5, s * 4, c.lens);
            row(-2, 2, 4, s * 4, c.trim);
            for (int z : new int[] {-4, 4}) {
                post(4 * s, z, 1, 7, SMOOTH_QUARTZ);
                post(4 * s, z - Integer.signum(z), 1, 7, c.light);
                p(3 * s, 1, z, CHISELED_TUFF);
                leaf(3 * s, 2, z, AZALEA_LEAVES);
            }
            for (int z = -2; z <= 2; z++) {
                p(s * 3, 0, z, c.trim);
                if (s > 0) {
                    p(5, 1, z, c.metal);
                    p(5, 2, z, c.light);
                    p(5, 3, z, z % 2 == 0 ? c.lens : c.metal);
                    p(3, 1, z, SMOOTH_QUARTZ);
                    if (z % 2 == 0) p(3, 2, z, c.lens);
                } else if (z != -2) {
                    stair(-5, 1, z, WARPED_STAIRS, WEST, false);
                    p(-3, 1, z, SMOOTH_QUARTZ_SLAB);
                }
            }
            line(s, 0, -6, s, 0, 6, c.light);
        }
        deck(0, 7, 0, 2, 1, 1, c.light);
        deck(0, 6, 0, 1, 1, 1, c.lens);
        post(0, 0, 5, 7, END_ROD);
        p(0, 4, 0, c.light);
        for (int y = 8; y < height; y += 4) {
            int r = Math.min(radius(y), radius(y + 3)) - 2;
            int room = y == 8 ? 0 : (type + y / 4) % 5;
            for (int side : new int[] {-1, 1}) {
                // Leave an unobstructed aisle at z=0 for the skybridges.
                for (int u = -r; u <= r; u++) {
                    if (side < 0 && u <= -2) continue;
                    if (u == 0 || Math.abs(u) == 1) {
                        p(u, y + 3, side * r, c.light);
                        continue;
                    }
                    if (Math.abs(u) > r - 1 && r > 2) continue;
                    int x = side * r;
                    switch (room) {
                        case 0 -> { // cafe and window benches
                            stair(x, y + 1, u, CRIMSON_STAIRS, side < 0 ? WEST : EAST, false);
                            p(x - side, y + 1, u, DARK_OAK_FENCE);
                            p(x - side, y + 2, u, WHITE_CARPET);
                        }
                        case 1 -> { // workstations
                            p(x, y + 1, u, SMOOTH_QUARTZ);
                            p(x, y + 2, u, u % 2 == 0 ? c.lens : BLACK_CONCRETE);
                            if (u % 2 == 0 && r >= 3) {
                                stair(x - side * 2, y + 1, u, POLISHED_BLACKSTONE_STAIRS, side > 0 ? WEST : EAST, false);
                            }
                        }
                        case 2 -> post(x, u, y + 1, y + 3, BOOKSHELF);
                        case 3 -> { // server racks
                            post(x, u, y + 1, y + 3, POLISHED_BLACKSTONE);
                            p(x - side, y + 2, u, c.light);
                            p(x - side, y + 1, u, CHISELED_COPPER);
                        }
                        default -> {
                            p(x, y + 1, u, POLISHED_TUFF);
                            leaf(x, y + 2, u, u % 2 == 0 ? AZALEA_LEAVES : FLOWERING_AZALEA_LEAVES);
                        }
                    }
                }
            }
            if (r > 2) {
                for (int z : new int[] {-r, r}) {
                    for (int x = -1; x <= 1; x++) {
                        if (room == 2 || room == 4) stair(x, y + 1, z, WARPED_STAIRS, z > 0 ? SOUTH : NORTH, false);
                        else p(x, y + 1, z, SMOOTH_QUARTZ_SLAB);
                    }
                }
            }
            if (y != 8) row(-1, 1, y, 0, room % 2 == 0 ? c.trim : DARK_OAK_PLANKS);
        }
    }

    private void sign() {
        int[] glyph = SIGNS[type];
        int z = 9;
        for (int y = 6; y < 19; y++) {
            for (int i = -4; i <= 4; i++) {
                boolean lit = y > 6 && y < 18 && Math.abs(i) <= 3 && (glyph[17 - y] & (1 << (3 - i))) != 0;
                boolean edge = y == 6 || y == 18 || Math.abs(i) == 4;
                p(i, y, z - 1, BLACK_CONCRETE);
                p(i, y, z, lit ? c.light : edge ? c.trim : BLACK_CONCRETE);
                if (lit) p(i, y, z + 1, c.lens);
            }
        }
        for (int s : new int[] {-1, 1}) {
            line(s * 3, 18, 5, s * 3, 18, 9, c.metal);
            line(s * 3, 6, 6, s * 3, 6, 9, c.metal);
        }
    }
}
