package com.jamesyusuke.pccrusher.time;

import static net.minecraft.core.Direction.*;
import static net.minecraft.world.level.block.Blocks.*;

import net.minecraft.world.level.block.Block;

/** The north end of the square. The same clockwork survives in three very different structures. */
final class ClockHall extends Plot {
    ClockHall(Plot site) {
        super(site);
    }

    void build(Era era) {
        if (era == Era.FUTURE) {
            observatory();
        } else {
            arcade(era == Era.CONFLUENCE);
            if (era == Era.PAST) {
                belfry();
            } else {
                sanctuary();
            }
        }
    }

    private void arcade(boolean garden) {
        Block pavement = garden ? MOSSY_STONE_BRICKS : POLISHED_ANDESITE;
        fill(-19, 1, -14, 19, 1, 12, AIR);
        for (int x = -19; x <= 19; x++) {
            for (int z = -14; z <= 12; z++) {
                if (Math.abs(x) <= 2) {
                    p(x, 0, z, Math.abs(x) == 2 ? SMOOTH_SANDSTONE : garden ? CYAN_WOOL : RED_WOOL);
                } else {
                    p(x, 0, z, (x + z) % 4 == 0 ? CHISELED_STONE_BRICKS : pavement);
                }
            }
        }
        for (int s : new int[] {-1, 1}) {
            int x = s * 14;
            for (int y = 1; y <= 13; y++) {
                for (int z = -14; z <= 6; z++) {
                    boolean window = Math.floorMod(z, 5) < 3 && y > 3 && y < 10;
                    p(x, y, z, window ? (garden ? CYAN_STAINED_GLASS : LIGHT_BLUE_STAINED_GLASS) : stone(x, y, z));
                }
                row(-14, 14, y, -14, y % 5 == 0 ? POLISHED_TUFF : STONE_BRICKS);
            }
            for (int z = -12; z <= 6; z += 5) {
                post(s * 15, z, 1, 10, TUFF_BRICKS);
                stair(s * 15, 11, z, STONE_BRICK_STAIRS, s > 0 ? WEST : EAST, false);
                post(s * 7, z, 1, 15, POLISHED_BASALT);
                for (int k = 0; k < 5; k++) {
                    post(s * (7 - k), z, 11 + k, 12 + k, STONE_BRICKS);
                }
                p(s * 7, 2, z + 1, CHISELED_STONE_BRICKS);
                p(s * 7, 3, z + 1, LANTERN);
                for (int k = 0; k < 3; k++) {
                    post(s * 13, z + k, 1, 4, BOOKSHELF);
                    stair(s * (3 + k), 1, z, DARK_OAK_STAIRS, SOUTH, false);
                }
            }
            for (int i = 0; i < 8; i++) {
                fill(s * (16 - i), 12 + i, -15, s * (16 - i), 12 + i, 7, garden ? WEATHERED_COPPER : DEEPSLATE_TILES);
            }
            for (int x1 = 4; x1 <= 9; x1++) {
                int col = x1 * s;
                for (int y = 1; y <= 12; y++) {
                    p(col, y, 10, x1 == 6 ? POLISHED_TUFF : stone(col, y, 10));
                }
                if (x1 <= 6) {
                    post(col, 12, 1, 10 - (x1 - 4), x1 == 5 ? CALCITE : TUFF_BRICKS);
                    p(col, 1, 13, CHISELED_TUFF_BRICKS);
                    stair(col, 2, 13, TUFF_BRICK_STAIRS, NORTH, false);
                }
            }
            // Three nested archivolts frame the entrance without closing off the central aisle.
            for (int i = 0; i < 5; i++) {
                int ax = s * (4 - i);
                int ay = 7 + i;
                post(ax, 10, ay, 13, STONE_BRICKS);
                stair(ax, ay, 11, STONE_BRICK_STAIRS, s > 0 ? EAST : WEST, true);
                p(ax, ay + 1, 12, SMOOTH_SANDSTONE);
                p(ax, ay + 2, 12, POLISHED_TUFF);
                stair(ax, ay + 3, 12, TUFF_BRICK_STAIRS, s > 0 ? WEST : EAST, false);
            }
            pendant(s * 5, 5, 13, 2, garden);
            p(s * 5, 8, 13, POLISHED_TUFF);
            for (int y : new int[] {6, 11}) {
                for (int z = -10; z <= 3; z += 6) {
                    line(s * 7, y + 1, z, s * 5, y + 1, z, SPRUCE_FENCE);
                    pendant(s * 5, y - 1, z, 1, garden);
                }
            }
        }
        for (int z : new int[] {-12, -6, 0, 6}) {
            row(-7, 7, 17, z, POLISHED_TUFF);
            if (!garden) {
                post(0, z, 10, 16, CHAIN);
                deck(0, 9, z, 2, 1, 1, DARK_OAK_PLANKS);
                row(-2, 2, 9, z, DARK_OAK_PLANKS);
                for (int side : new int[] {-1, 1}) {
                    pendant(2 * side, 8, z, 0, false);
                    pendant(0, 8, z + side * 2, 0, false);
                }
                p(0, 8, z, OCHRE_FROGLIGHT);
            }
        }
        if (!garden) {
            // Close the triangular gable behind the rose window, up to the pitched roof.
            for (int x = -13; x <= 13; x++) {
                int top = 27 - Math.abs(x);
                post(x, -14, 14, top, STONE_BRICKS);
                if (top > 18) {
                    p(x, top, -15, POLISHED_TUFF);
                    if (Math.abs(x) == 2) post(x, -14, 20, 23, OCHRE_FROGLIGHT);
                }
            }
        }
        for (int i = -5; i <= 5; i++) {
            for (int j = -5; j <= 5; j++) {
                int r = i * i + j * j;
                if (r > 28) continue;
                p(i, j + 9, -15, SEA_LANTERN);
                p(i, j + 9, -14,
                        r > 21 || i == 0 || j == 0           ? POLISHED_TUFF
                                : Math.abs(i) == Math.abs(j) ? YELLOW_STAINED_GLASS
                                : r > 10                     ? BLUE_STAINED_GLASS
                                                             : RED_STAINED_GLASS);
            }
        }
        row(-3, 3, 1, -12, POLISHED_ANDESITE);
        p(0, 2, -12, LECTERN);
        for (int x : new int[] {-3, 3}) {
            post(x, -12, 2, 3, STONE_BRICK_WALL);
            p(x, 4, -12, OCHRE_FROGLIGHT);
        }
        if (!garden) {
            fill(-8, 18, -14, 8, 18, 8, DARK_OAK_PLANKS);
            for (int x = -9; x <= 9; x++) {
                fill(x, 28 - Math.abs(x), -16, x, 28 - Math.abs(x), 0, PRISMARINE_BRICKS);
            }
            ladder(-6, -10, 1, 18, DARK_OAK_LOG);
        }
    }

    private void belfry() {
        for (int s : new int[] {-1, 1}) {
            spire(s * 13, 8, 5, s < 0 ? 24 : 21, 15);
            spire(s * 12, -12, 4, 29, 12);
            spire(s * 7, 11, 2, 26, 9);
            for (int y = 12; y <= 33; y++) {
                for (int z = -3; z <= 10; z++) {
                    p(s * 8, y, z, y % 7 == 0 ? POLISHED_TUFF : stone(s * 8, y, z));
                }
            }
            // Forked red-and-gold standards below the side belfries.
            for (int i = -1; i <= 1; i++) {
                int x = s * 13 + i;
                post(x, 14, 6 - Math.abs(i), 14, RED_WOOL);
                p(x, 12 - Math.abs(i), 14, YELLOW_WOOL);
                p(x, 8 + Math.abs(i), 14, YELLOW_WOOL);
            }
            row(s * 13 - 2, s * 13 + 2, 15, 14, DARK_OAK_FENCE);
            for (int x : new int[] {s * 5, s * 7}) {
                post(x, 11, 27, 38, POLISHED_TUFF);
                post(x, 11, 39, 41, DARK_PRISMARINE);
                p(x, 42, 11, LIGHTNING_ROD);
            }
        }
        fill(-7, 12, 10, 7, 33, 10, STONE_BRICKS);
        fill(-7, 19, -3, 7, 33, -3, TUFF_BRICKS);
        for (int y : new int[] {29, 32, 34}) {
            deck(0, y, 4, 9, 3, 1, y == 32 ? CUT_SANDSTONE : DEEPSLATE_BRICKS);
        }
        for (int i = -5; i <= 5; i += 2) {
            post(i, 11, 29, 33, DARK_OAK_FENCE);
            post(i, 10, 30, 32, OCHRE_FROGLIGHT);
        }
        for (int i = 0; i <= 7; i++) {
            deck(0, 35 + i, 4, 9 - i, Math.max(0, 3 - i / 3), 1, i == 0 ? DEEPSLATE_TILES : DARK_PRISMARINE);
        }
        spire(0, 4, 3, 46, 12);
        post(0, 4, 58, 63, DARK_OAK_FENCE);
        row(1, 5, 62, 4, RED_WOOL);
        row(1, 4, 61, 4, RED_WOOL);
        row(4, 7, 60, 4, RED_WOOL);
        dial(20, 12, 8, false);
    }

    private void spire(int x, int z, int r, int h, int cap) {
        int cut = r / 2;
        for (int y = x == 0 ? 40 : 1; y <= h; y++) {
            deck(x, y, z, r, cut, 1, y % 6 == 0 ? POLISHED_TUFF : STONE_BRICKS);
            if (y == 2 || y == h - 7 || y == h - 1 || y == h) {
                deck(x, y, z, r + 1, cut + 1, 1, y == h ? DEEPSLATE_TILES : TUFF_BRICKS);
            }
            for (int side : new int[] {-1, 1}) {
                if (y > 4 && y % 7 < 4 || y > h - 7 && y < h - 1) {
                    p(x, y, z + side * r, OCHRE_FROGLIGHT);
                    p(x + side * r, y, z, OCHRE_FROGLIGHT);
                }
                for (int j : new int[] {-1, 1}) {
                    p(x + side * (r - cut), y, z + j * r, y % 6 == 0 ? CHISELED_STONE_BRICKS : POLISHED_BASALT);
                }
            }
        }
        for (int i = 0; i < cap; i++) {
            int size = (int) Math.round((r + 1.2) * Math.pow(1 - i / (double) cap, 1.6));
            deck(x, h + i + 1, z, size, size / 2, 0, i == 0 || i == cap - 3 ? DEEPSLATE_TILES : DARK_PRISMARINE);
            if (size > 1) {
                for (int s : new int[] {-1, 1}) {
                    p(x + s * size, h + i + 1, z, WEATHERED_COPPER);
                    p(x, h + i + 1, z + s * size, WEATHERED_COPPER);
                }
            }
        }
        p(x, h + cap + 1, z, GILDED_BLACKSTONE);
        p(x, h + cap + 2, z, LIGHTNING_ROD);
    }

    private void dial(int h, int z, int radius, boolean neon) {
        Block edge = neon ? CYAN_CONCRETE : YELLOW_TERRACOTTA;
        Block light = neon ? SEA_LANTERN : OCHRE_FROGLIGHT;
        for (int x = -radius - 1; x <= radius + 1; x++) {
            for (int y = -radius - 1; y <= radius + 1; y++) {
                double r = Math.hypot(x, y);
                if (r > radius + 1) continue;
                int depth = r > radius - 1.2 ? 1 : 0;
                Block face = r > radius     ? POLISHED_BLACKSTONE
                        : r > radius - 1.2  ? edge
                        : r > radius - 2.1  ? (neon ? BLUE_STAINED_GLASS : CUT_SANDSTONE)
                        : r < radius * 0.49 ? POLISHED_BLACKSTONE
                        : neon              ? BLUE_TERRACOTTA
                                            : GRAY_TERRACOTTA;
                if (r > radius - 0.5 && (x == 0 || y == 0 || Math.abs(x) == Math.abs(y))) face = light;
                p(x, h + y, z + depth, face);
                p(x, h + y, z - 1, DEEPSLATE_TILES);
            }
        }
        for (int i = 0; i < 12; i++) {
            double theta = i * Math.PI / 6;
            int x = (int) Math.round((radius - 2.3) * Math.cos(theta));
            int y = (int) Math.round((radius - 2.3) * Math.sin(theta));
            p(x, h + y, z + 1, light);
            if (radius > 6 && i % 3 == 0) p(x - Integer.signum(x), h + y - Integer.signum(y), z + 1, light);
            if (i % 3 == 0) p(x + Integer.signum(x) * 2, h + y + Integer.signum(y) * 2, z + 2, light);
        }
        int hand = radius / 2;
        line(0, h, z + 1, 1 - hand, h + hand - 1, z + 1, light);
        line(0, h, z + 1, hand, h + hand / 2, z + 1, neon ? PEARLESCENT_FROGLIGHT : SMOOTH_SANDSTONE);
        p(0, h, z + 2, neon ? AMETHYST_BLOCK : RAW_GOLD_BLOCK);
        p(0, h, z + 3, light);
    }

    private void observatory() {
        // A sunken-looking glass nave between two swept pylons. The clear gap frames the dial.
        for (int z = -14; z <= 14; z++) {
            for (int x = -18; x <= 18; x++) {
                p(x, 0, z,
                        Math.abs(x) == 4 || Math.abs(x) == 12 ? SEA_LANTERN
                                : (x + z) % 4 == 0            ? POLISHED_BLACKSTONE
                                                              : DEEPSLATE_TILES);
            }
        }
        for (int s : new int[] {-1, 1}) {
            for (int y = 1; y <= 70; y++) {
                int x = s * (15 + (int) Math.round(4 * Math.sin((y - 7) * Math.PI / 38)) - Math.max(0, y - 52) / 5);
                int r = y < 8 ? 6 : y < 39 ? 5 : y < 54 ? 4 : y < 64 ? 2 : 1;
                deck(x, y, 0, r, r / 2, y % 5 == 0 ? 0 : 1, y % 5 == 0 ? POLISHED_BLACKSTONE : BLUE_STAINED_GLASS);
                p(x, y, r + 1, BLACK_CONCRETE);
                p(x - s, y, r + 1, SEA_LANTERN);
                p(x + s, y, r + 1, QUARTZ_BRICKS);
                line(x + s * r, y, 0, x + s * r, y, r / 2, PURPLE_CONCRETE);
                p(x + s * (r + 1), y, 0, PEARLESCENT_FROGLIGHT);
                if (y % 9 == 0 && y < 52) deck(x, y, 0, r + 1, r / 2 + 1, 1, CYAN_CONCRETE);
            }
            int tip = s * 9;
            post(tip, 0, 70, 79, END_ROD);
            p(tip, 80, 0, PEARLESCENT_FROGLIGHT);
            for (int i = 0; i <= 18; i++) {
                int x = s * (6 + i / 2);
                int y = 1 + i;
                fill(x - 1, y, 4, x + 1, y, 12, POLISHED_BLACKSTONE);
                p(x, y, 13, SEA_LANTERN);
                p(x - s, y, 13, CYAN_STAINED_GLASS);
                if (i % 3 == 0) p(x + s, y, 13, QUARTZ_BRICKS);
            }
            for (int z : new int[] {-10, -4, 2, 8}) {
                post(7 * s, z, 1, 10, SMOOTH_QUARTZ);
                post(7 * s, z + 1, 2, 8, SEA_LANTERN);
                stair(6 * s, 9, z, QUARTZ_STAIRS, s == 1 ? EAST : WEST, true);
                row(-7, 7, 10, z, SMOOTH_QUARTZ);
            }
            for (int j = 0; j < 3; j++) {
                fill(-7, 10, -9 + j * 6, 7, 10, -5 + j * 6, LIGHT_BLUE_STAINED_GLASS);
                fill(s * 5 - 1, 1, -9 + j * 6, s * 5 + 1, 1, -7 + j * 6, POLISHED_BLACKSTONE);
                p(s * 5, 2, -8 + j * 6, SEA_LANTERN);
                p(s * 5, 3, -8 + j * 6, CYAN_STAINED_GLASS);
            }
        }
        dial(25, 10, 8, true);
        orbit(25, 11, 13, 0, false);
        orbit(25, 9, 16, 1, false);
        for (int i = 0; i < 4; i++) {
            int r = 16 + i;
            deck(0, 46 + i, 0, r, 9, 1, i == 0 || i == 3 ? SMOOTH_QUARTZ : i == 1 ? SEA_LANTERN : CYAN_STAINED_GLASS);
        }
        for (int y = 12; y < 46; y++) {
            int w = y < 17 || y > 40 ? 2 : 1;
            row(-w, w, y, 0, y % 6 == 0 ? PEARLESCENT_FROGLIGHT : MAGENTA_STAINED_GLASS);
        }
        // Recessed counters and alternating strips of light lead into the concourse.
        for (int s : new int[] {-1, 1}) {
            for (int z = -8; z <= 8; z += 4) {
                p(3 * s, 0, z, PEARLESCENT_FROGLIGHT);
                p(3 * s, 9, z, SEA_LANTERN);
                for (int j = -1; j <= 1; j++) {
                    stair(s * 5, 1, z + j, QUARTZ_STAIRS, s == 1 ? EAST : WEST, false);
                }
            }
        }
    }

    private void orbit(int y, int z, int radius, int tilt, boolean broken) {
        for (int x = -radius - 1; x <= radius + 1; x++) {
            for (int j = -radius - 1; j <= radius + 1; j++) {
                double r = Math.hypot(x, j);
                if (Math.abs(r - radius) > 1.15) continue;
                if (broken && (x > 2 && x < 7 && j > 0 || x < -6 && j > -6 && j < 0)) continue;
                int depth = z + tilt * x / 3;
                p(x, y + j, depth - 1, POLISHED_BLACKSTONE);
                p(x, y + j, depth,
                        r < radius ? (tilt == 0 ? SEA_LANTERN : PEARLESCENT_FROGLIGHT)
                                   : (tilt == 0               ? CYAN_CONCRETE
                                                     : broken ? WAXED_CUT_COPPER
                                                              : MAGENTA_CONCRETE));
                if (r > radius && (x % 5 == 0 || j % 5 == 0)) p(x, y + j, depth + 1, SMOOTH_QUARTZ);
            }
        }
    }

    private void sanctuary() {
        for (int s : new int[] {-1, 1}) {
            spire(s * 14, 7, 4, s < 0 ? 19 : 14, 10);
            for (int i = 0; i <= 9; i++) {
                int x = s * (8 + i);
                int y = 15 + i / 3;
                post(x, -9, 1, y, STONE_BRICKS);
                post(x, -8, 1, y, PRISMARINE_BRICKS);
                p(x, y + 1, -8, SEA_LANTERN);
            }
            // The waterfalls terminate in recessed basins on either side of the footpath.
            int x = 10 * s;
            deck(x, 1, 13, 3, 2, 1, MOSSY_STONE_BRICKS);
            deck(x, 1, 13, 2, 1, 0, WATER);
            post(x, 13, 1, 12, WATER);
            for (int t : new int[] {-1, 1}) {
                post(x + t, 13, 2, 13, MOSSY_STONE_BRICKS);
                post(x + t, 14, 2, 13, CYAN_STAINED_GLASS);
                post(x + t * 2, 14, 1, 15, POLISHED_TUFF);
                p(x + t * 2, 16, 14, SEA_LANTERN);
                p(x + t * 2, 17, 14, PRISMARINE_BRICK_SLAB);
            }
            post(x, 12, 2, 14, SEA_LANTERN);
            post(x, 14, 2, 12, LIGHT_BLUE_STAINED_GLASS);
            row(x - 2, x + 2, 13, 13, DARK_PRISMARINE);
            row(x - 2, x + 2, 13, 14, DARK_PRISMARINE);
            post(s * 5, 11, 12, 20, POLISHED_TUFF);
            line(s * 5, 20, 11, s * 8, 23, 11, WAXED_CUT_COPPER);
            for (int k = 0; k < 7; k++) {
                int px = s * (7 + k);
                int py = 16 + (k % 4);
                p(px, py, 9, MOSS_BLOCK);
                for (int i = 0; i <= k % 4; i++) leaf(px, py - i, 10, AZALEA_LEAVES);
            }
        }
        // The tree breaks through an old vaulted roof. The clock is now an open astrolabe.
        new Canopy(this).ancient();
        orbit(26, 11, 14, 0, true);
        orbit(26, 10, 16, -1, true);
        dial(16, 12, 5, true);
        for (int i = 0; i < 5; i++) {
            int x = 2 + i;
            int y = 38 + i % 3;
            p(x, y, 13, AMETHYST_BLOCK);
            p(x, y + 1, 13, SMALL_AMETHYST_BUD);
        }
    }
}
