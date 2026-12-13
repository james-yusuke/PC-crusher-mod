package com.jamesyusuke.pccrusher.time;

import static net.minecraft.core.Direction.*;
import static net.minecraft.world.level.block.Blocks.*;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.SignText;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/** The orbital terminal behind the clock, with public floors measured from the plaza pavement. */
final class Starport extends Plot {
    private static final int GARDEN = 64;
    private static final int DINING = 112;
    private static final int TERRACE = 152;
    private static final Block FRAME = POLISHED_BLACKSTONE;
    private static final Block STEEL = SMOOTH_QUARTZ;
    private static final Block GOLD = WAXED_CUT_COPPER;
    private static final Block LAMP = PEARLESCENT_FROGLIGHT;

    Starport(Plot site) {
        super(site);
    }

    void build() {
        shell();
        terminal();
        skyGarden();
        restaurant();
        crown();
        for (int y = 24; y < TERRACE; y += 8) {
            if (y == GARDEN || y == GARDEN + 8 || y == DINING || y == DINING + 8) continue;
            workFloor(y);
        }
        for (int s : new int[] {-1, 1}) {
            bridge(s, 32, 54);
            bridge(s, 88, 32);
        }
        lifts();
    }

    private int radius(int y) {
        if (y <= 24) return 20;
        if (y < 60) return 16 - (y - 25) / 9;
        if (y < GARDEN) return 13 + (y - 60) * 2;
        if (y <= 80) return 19;
        if (y < 108) return 14 - (y - 81) / 10;
        if (y < DINING) return 12 + (y - 108) * 2;
        if (y <= 128) return 20;
        return 13 - (y - 129) / 8;
    }

    private void shell() {
        for (int y = 0; y <= TERRACE; y++) {
            int r = radius(y);
            boolean hall = y < 24 || y >= GARDEN && y < 80 || y >= DINING && y < 128;
            boolean floor = y % 8 == 0 && (!hall || y == 0 || y == GARDEN || y == DINING);
            int cut = r / 2;
            if (floor) {
                deck(0, y, 0, r, cut, 0, FRAME);
                deck(0, y, 0, r - 2, cut - 1, 0, POLISHED_DEEPSLATE);
                deck(0, y, 0, r - 2, cut - 1, 1, SEA_LANTERN);
            } else {
                deck(0, y, 0, r, cut, 1, hall ? LIGHT_BLUE_STAINED_GLASS : BLUE_STAINED_GLASS);
            }
            // Horizontal trim closes the stepped transitions between the wider decks and the shaft.
            if (y > 0 && r != radius(y - 1)) {
                int w = Math.max(r, radius(y - 1));
                deck(0, y, 0, w, w / 2, Math.abs(r - radius(y - 1)) + 1, FRAME);
            }
            if (floor || y == 23 || y == 79 || y == 127) {
                deck(0, y, 0, r + 1, cut + 1, 2, y % 16 == 0 ? STEEL : FRAME);
                deck(0, y, 0, r + 2, cut + 2, 1, y % 16 == 0 ? SEA_LANTERN : MAGENTA_CONCRETE);
            }
            if (hall && y % 8 == 7) deck(0, y, 0, r + 1, cut + 1, 1, GOLD);
            for (int s : new int[] {-1, 1}) {
                for (int t : new int[] {-1, 1}) {
                    int end = r - cut;
                    p(s * end, y, t * r, STEEL);
                    p(t * r, y, s * end, STEEL);
                    // Paired white fins converge into a pointed arch above each set of windows.
                    int u = hall ? end - 1 : Math.round((end - 1) * Math.abs((y % 32) - 16) / 16F);
                    for (int k = 0; k <= 1; k++) {
                        p(s * (u + k), y, t * (r + 1), k == 0 ? FRAME : STEEL);
                        p(t * (r + 1), y, s * (u + k), k == 0 ? FRAME : STEEL);
                    }
                    p(s * u, y, t * (r + 2), hall ? GOLD : SEA_LANTERN);
                    p(t * (r + 2), y, s * u, hall ? GOLD : SEA_LANTERN);
                    int a = r - cut / 2;
                    int b = r - cut + cut / 2;
                    p(s * a, y, t * b, SEA_LANTERN);
                    p(s * (a + 1), y, t * b, CYAN_STAINED_GLASS);
                    p(s * a, y, t * (b + 1), CYAN_STAINED_GLASS);
                }
            }
        }
        // Two deep balcony rings, one for the gardens and one for the panoramic dining room.
        for (int y : new int[] {GARDEN, DINING}) {
            for (int step = 0; step < 4; step++) {
                deck(0, y - 3 + step, 0, 20 + step, 11, 2, step == 2 ? LAMP : FRAME);
            }
            deck(0, y, 0, 23, 11, 5, STEEL);
            deck(0, y, 0, 22, 11, 1, SEA_LANTERN);
            deck(0, y + 1, 0, 23, 11, 1, LIGHT_BLUE_STAINED_GLASS);
            for (int s : new int[] {-1, 1}) {
                fill(-2, y + 1, s * 19 - 2, 2, y + 4, s * 19 + 2, AIR);
                row(-2, 2, y + 5, s * 21, SEA_LANTERN);
            }
        }
    }

    private void terminal() {
        // The vista through the two entrances continues out of the north city gate.
        for (int s : new int[] {-1, 1}) {
            fill(-4, 1, s * 20 - 2, 4, 10, s * 20 + 2, AIR);
            for (int x = -5; x <= 5; x++) {
                int h = 13 - Math.abs(x);
                post(x, s * 20, h, 14, STEEL);
                p(x, h, s * 21, SEA_LANTERN);
                p(x, h - 1, s * 21, CYAN_STAINED_GLASS);
                p(x, 0, s * 20, x % 3 == 0 ? SEA_LANTERN : FRAME);
            }
            for (int t : new int[] {-1, 1}) {
                post(t * 5, s * 20, 1, 9, STEEL);
                post(t * 5, s * 19, 1, 8, SEA_LANTERN);
                post(t * 6, s * 21, 1, 15, FRAME);
                post(t * 6, s * 22, 2, 14, LAMP);
            }
        }
        for (int x = -14; x <= 14; x++) {
            for (int z = -18; z <= 18; z++) {
                double r = Math.hypot(x, z);
                if (r > 16 && Math.abs(x) > 4) continue;
                Block tile = r < 5 ? BLUE_STAINED_GLASS : r < 7 ? STEEL : FRAME;
                if (Math.abs(r - 10) < .55 || Math.abs(x) == 4 && Math.abs(z) > 10) tile = GOLD;
                if (Math.abs(r - 8) < .45 || Math.abs(x) == 3 && Math.abs(z) > 10) tile = SEA_LANTERN;
                if (r < 5) p(x, -1, z, SEA_LANTERN);
                p(x, 0, z, tile);
            }
        }
        for (int s : new int[] {-1, 1}) {
            for (int z : new int[] {-12, -4, 4, 12}) {
                int x = 13 * s;
                fill(x - 1, 1, z - 1, x + 1, 21, z + 1, FRAME);
                post(x - s, z, 2, 18, GOLD);
                post(x - 2 * s, z, 3, 17, LAMP);
                for (int k = 0; k < 8; k++) {
                    int a = s * (12 - k);
                    post(a, z, 15 + k, 23, STEEL);
                    p(a, 15 + k, z + 1, SEA_LANTERN);
                    p(a, 15 + k, z - 1, GOLD);
                }
                p(x, 1, z + 2, CHISELED_TUFF_BRICKS);
                leaf(x, 2, z + 2, FLOWERING_AZALEA_LEAVES);
                leaf(x, 3, z + 2, AZALEA_LEAVES);
            }
            int x = 15 * s;
            fill(x - 4, 8, -11, x + 4, 8, 9, FRAME);
            fill(11 * s, 9, -11, 11 * s, 9, 9, LIGHT_BLUE_STAINED_GLASS);
            fill(11 * s, 8, -11, 11 * s, 8, 9, GOLD);
            fill(x + s - 1, 8, 6, x + s + 1, 8, 9, AIR);
            for (int j = 0; j < 8; j++) {
                for (int i = 15; i <= 17; i++) stair(i * s, j + 1, 13 - j, QUARTZ_STAIRS, NORTH, false);
                p(s * 14, j + 1, 13 - j, SEA_LANTERN);
                p(s * 14, j + 2, 13 - j, CYAN_STAINED_GLASS);
            }
            // Check-in islands with a lit canopy, polished counters and paired terminals.
            for (int z = -2; z <= 2; z++) {
                p(14 * s, 1, z, STEEL);
                p(14 * s, 2, z, z % 2 == 0 ? CYAN_STAINED_GLASS : BLACKSTONE_SLAB);
                p(14 * s, 5, z, z % 2 == 0 ? LAMP : GOLD);
            }
            post(14 * s, -2, 6, 7, CHAIN);
            post(14 * s, 2, 6, 7, CHAIN);
            for (int z : new int[] {-9, -6, -3, 0, 3}) booth(16 * s, 8, z, s);
            for (int z : new int[] {-13, 13}) {
                lounge(s * 8, 0, z);
                pendant(8 * s, 9, z, 14, false);
            }
        }
        for (int y = 20; y < 24; y++) {
            deck(0, y, 0, y - 14, 3, 1, y % 2 == 0 ? LAMP : GOLD);
        }
        globe();
    }

    private void globe() {
        // A faceted planet suspended inside an inclined, double-sided orbital ring.
        for (int x = -5; x <= 5; x++) {
            for (int z = -5; z <= 5; z++) {
                for (int y = -5; y <= 5; y++) {
                    int r2 = x * x + y * y + z * z;
                    if (r2 > 27) continue;
                    Block colour = y >= 4 ? WHITE_STAINED_GLASS : y >= 2 ? LIGHT_BLUE_STAINED_GLASS
                            : y >= 0 ? CYAN_STAINED_GLASS : y == -1 ? MAGENTA_STAINED_GLASS : BLUE_STAINED_GLASS;
                    p(x, 12 + y, z, r2 <= 18 ? (y < 0 ? LAMP : SEA_LANTERN) : colour);
                }
            }
        }
        for (int x = -9; x <= 9; x++) {
            for (int z = -9; z <= 9; z++) {
                double r = Math.hypot(x, z);
                int y = 12 + Math.round(x * .38F + z * .24F);
                if (r > 6.7 && r <= 8.3) p(x, y, z, r < 7.6 ? OCHRE_FROGLIGHT : GOLD);
                if (r > 8.7 && r < 9.4) p(x, y, z, LAMP);
            }
        }
        post(0, 0, 18, 23, END_ROD);
    }

    private void skyGarden() {
        int y = GARDEN;
        for (int s : new int[] {-1, 1}) {
            for (int t : new int[] {-1, 1}) {
                int x = 11 * s, z = 9 * t;
                deck(x, y, z, 5, 3, 0, MOSS_BLOCK);
                deck(x, y + 1, z, 5, 3, 1, QUARTZ_SLAB);
                for (int j = -3; j <= 3; j++) {
                    leaf(x + j, y + 1, z + 3 * t, FLOWERING_AZALEA_LEAVES);
                    p(x + j, y + 1, z - 3 * t, j % 2 == 0 ? ALLIUM : TORCHFLOWER);
                }
                new Canopy(at(x, z, net.minecraft.world.level.block.Rotation.NONE)).gardenTree(true, 8, y);
                pendant(x - s * 4, y + 5, z + t * 2, 10, false);
                lounge(5 * s, y, t * 14);
            }
            for (int x = 4; x <= 16; x++) {
                line(x * s, y, -2, x * s, y, 2, PRISMARINE_BRICKS);
                line(x * s, y + 1, -2, x * s, y + 1, 2, WATER);
                for (int z : new int[] {-3, 3}) p(x * s, y + 1, z, STEEL);
                if (x % 4 == 0) p(x * s, y, 0, SEA_LANTERN);
            }
            for (int x : new int[] {3, 17}) line(x * s, y + 1, -2, x * s, y + 1, 2, STEEL);
            line(9 * s, y + 2, -3, 9 * s, y + 2, 3, WARPED_SLAB);
            for (int t : new int[] {-1, 1}) {
                p(s * 9, y + 1, t * 4, WARPED_SLAB);
                for (int x : new int[] {8, 10}) {
                    p(s * x, y + 2, t * 3, WARPED_FENCE);
                    p(s * x, y + 3, t * 3, SOUL_LANTERN);
                }
                p(s * (13 + t), y + 2, t, LILY_PAD);
                p(s * (13 - t), y + 1, t, SEA_PICKLE.defaultBlockState().setValue(BlockStateProperties.PICKLES, 3));
            }
        }
        // A suspended halo over the central promenade.
        for (int i = 0; i <= 3; i++) deck(0, y + 11 + i, 0, 5 + i, 3, 1, i % 2 == 0 ? GOLD : LAMP);
        for (int z = -18; z <= 18; z++) {
            p(2, y, z, SEA_LANTERN);
            p(-2, y, z, SEA_LANTERN);
            row(-1, 1, y, z, WARPED_PLANKS);
        }
    }

    private void restaurant() {
        int y = DINING;
        deck(0, y, 0, 17, 8, 0, DARK_OAK_PLANKS);
        deck(0, y, 0, 16, 8, 1, GOLD);
        // Inlaid runner from the balcony to the dining hall, with a lit compass under the chandelier.
        for (int z = -16; z <= 16; z++) {
            for (int x = -3; x <= 3; x++) {
                int d = Math.abs(x) + Math.abs(z - 1);
                Block tile = Math.abs(x) == 3 ? GOLD : Math.abs(x) == 2 ? FRAME : CRIMSON_PLANKS;
                if (d == 3 || Math.abs(x) == 3 && z % 4 == 1) tile = OCHRE_FROGLIGHT;
                if (d < 3) tile = d == 2 ? GOLD : d == 0 ? LAMP : WARPED_PLANKS;
                p(x, y, z, tile);
            }
        }
        for (int s : new int[] {-1, 1}) {
            banquet(s, 2);
            banquet(s, 10);
            kitchen(s);
            for (int z = -12; z <= 12; z += 6) {
                int x = s * (Math.abs(z) < 12 ? 16 : 13);
                for (int j = -1; j <= 1; j++) booth(x, y, z + j, s);
                pendant(x, y + 5, z, 10, false);
                deck(x, y + 6, z, 1, 1, 1, OCHRE_FROGLIGHT);
                if (z != 12) {
                    p(x, y + 1, z + 3, QUARTZ_BRICKS);
                    leaf(x, y + 2, z + 3, AZALEA_LEAVES);
                    leaf(x, y + 3, z + 3, FLOWERING_AZALEA_LEAVES);
                }
            }
            for (int z : new int[] {-16, 16}) lounge(s * 7, y, z);
            for (int z = -7; z <= 8; z++) {
                if (Math.abs(z) < 4) continue;
                p(9 * s, y + 1, z, CHISELED_BOOKSHELF);
                p(9 * s, y + 2, z, SMOOTH_QUARTZ_SLAB);
                if (z % 2 == 0) stair(10 * s, y + 1, z, CRIMSON_STAIRS, s == 1 ? EAST : WEST, false);
            }
            for (int z = -11; z <= 11; z += 11) {
                post(s * 11, z, y + 1, y + 15, DARK_OAK_LOG);
                post(s * 11 - s, z, y + 2, y + 12, OCHRE_FROGLIGHT);
            }
        }
        for (int i = 0; i < 5; i++) {
            deck(0, y + 8 + i, 1, 3 + i, i, 1, i % 2 == 0 ? OCHRE_FROGLIGHT : GOLD);
        }
        for (int s : new int[] {-1, 1}) post(s * 7, 1, y + 13, y + 15, CHAIN);
        // Glass floor around the perimeter looks down on the city through the deck overhang.
        for (int s : new int[] {-1, 1}) {
            fill(-8, y - 3, 22 * s, 8, y, 22 * s, LIGHT_BLUE_STAINED_GLASS);
        }
    }

    private void banquet(int s, int z) {
        int y = DINING, x = 5 * s;
        for (int j = -2; j <= 2; j++) {
            p(x, y + 1, z + j, SMOOTH_QUARTZ);
            if (j == 0) {
                p(x, y + 2, z, WHITE_CANDLE.defaultBlockState()
                        .setValue(BlockStateProperties.LIT, true).setValue(BlockStateProperties.CANDLES, 3));
            } else if (Math.abs(j) == 2) {
                p(x, y + 2, z + j, j == s * 2 ? CAKE : POTTED_CORNFLOWER);
            } else {
                p(x, y + 2, z + j, LIGHT_WEIGHTED_PRESSURE_PLATE);
                stair(x - 1, y + 1, z + j, CRIMSON_STAIRS, WEST, false);
                stair(x + 1, y + 1, z + j, CRIMSON_STAIRS, EAST, false);
            }
        }
        pendant(x, y + 5, z, 10, false);
    }

    private void kitchen(int s) {
        for (int x = 3; x <= 9; x++) {
            int a = x * s;
            p(a, DINING + 1, -11, STRIPPED_SPRUCE_LOG);
            p(a, DINING + 2, -11, x == 6 ? CAKE : SMOOTH_QUARTZ_SLAB);
            p(a, DINING + 1, -14, x % 2 == 0 ? SMOKER.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, SOUTH)
                    : BARREL.defaultBlockState().setValue(BlockStateProperties.FACING, SOUTH));
            p(a, DINING + 2, -14, x % 2 == 0 ? COPPER_GRATE : BOOKSHELF);
            p(a, DINING + 3, -14, x % 2 == 0 ? OCHRE_FROGLIGHT : BOOKSHELF);
            p(a, DINING + 4, -14, DARK_OAK_SLAB);
            p(a, DINING + 5, -11, GOLD);
            if (x % 2 == 0) p(a, DINING + 4, -11, LANTERN.defaultBlockState().setValue(BlockStateProperties.HANGING, true));
            if (x == 3 || x == 9) post(a, -11, DINING + 6, DINING + 15, CHAIN);
        }
    }

    private void booth(int x, int y, int z, int s) {
        stair(x + s, y + 1, z, CRIMSON_STAIRS, s > 0 ? EAST : WEST, false);
        stair(x - s, y + 1, z, CRIMSON_STAIRS, s > 0 ? WEST : EAST, false);
        p(x, y + 1, z, DARK_OAK_FENCE);
        p(x, y + 2, z, WHITE_CARPET);
    }

    private void lounge(int x, int y, int z) {
        for (int i = -2; i <= 2; i++) {
            stair(x + i, y + 1, z, WARPED_STAIRS, z > 0 ? SOUTH : NORTH, false);
            if (Math.abs(i) < 2) p(x + i, y + 1, z - Integer.signum(z) * 2, SMOOTH_QUARTZ_SLAB);
        }
        for (int i : new int[] {-3, 3}) {
            p(x + i, y + 1, z, POLISHED_BLACKSTONE);
            p(x + i, y + 2, z, i == 3 ? POTTED_FERN : LANTERN);
        }
    }

    private void workFloor(int y) {
        int r = radius(y + 4) - 3;
        int style = (y / 8) % 4;
        for (int s : new int[] {-1, 1}) {
            for (int z = -4; z <= 4; z++) {
                int x = s * (r - 1);
                int seat = x - s * 2;
                switch (style) {
                    case 0 -> { // computing bays
                        if (Math.abs(z) < 2) continue;
                        post(x, z, y + 1, y + 5, FRAME);
                        for (int j = 2; j <= 4; j++) p(x - s, y + j, z, j % 2 == 0 ? SEA_LANTERN : BLACKSTONE_SLAB);
                        if (z % 2 == 0) line(x, y + 6, z, s * 3, y + 6, z, CYAN_STAINED_GLASS);
                    }
                    case 1 -> { // library
                        if (Math.abs(z) == 4) {
                            fill(Math.min(x, s * 4), y + 1, z, Math.max(x, s * 4), y + 4, z, BOOKSHELF);
                        } else if (Math.abs(z) < 2) booth(seat, y, z, s);
                    }
                    case 2 -> { // flight control
                        if (Math.abs(z) < 2) continue;
                        p(x, y + 1, z, STEEL);
                        p(x, y + 2, z, LIGHT_BLUE_STAINED_GLASS);
                        p(x + s, y + 2, z, LAMP);
                        stair(seat, y + 1, z, POLISHED_BLACKSTONE_STAIRS, s == 1 ? WEST : EAST, false);
                    }
                    default -> { // planted lounge
                        p(x, y + 1, z, STEEL);
                        leaf(x, y + 2, z, z % 2 == 0 ? FLOWERING_AZALEA_LEAVES : AZALEA_LEAVES);
                    }
                }
            }
            line(s * 3, y + 7, -5, s * 3, y + 7, 5, style % 2 == 0 ? SEA_LANTERN : OCHRE_FROGLIGHT);
        }
        if (style == 3) lounge(0, y, 6);
        else row(-3, 3, y, 6, style == 0 ? LIGHT_BLUE_CONCRETE : MAGENTA_CONCRETE);
    }

    private void bridge(int s, int y, int end) {
        // Connect straight through the flanking towers, leaving their rear ladders free.
        for (int d = 6; d <= end; d++) {
            int x = s * d;
            int width = d < 12 || Math.abs(d - 32) < 4 || d > end - 4 ? 1 : 2;
            line(x, y, 9 - width, x, y, 9 + width, FRAME);
            p(x, y, 9, SEA_LANTERN);
            fill(x, y + 1, 8, x, y + 3, 10, AIR);
            if (width == 1 || Math.abs(d - 32) < 8 || Math.abs(d - 54) < 8) continue;
            for (int z : new int[] {7, 11}) {
                post(x, z, y + 1, y + 4, d % 5 == 0 ? STEEL : LIGHT_BLUE_STAINED_GLASS);
                p(x, y - 1, z, CYAN_CONCRETE);
                if (d % 5 == 0) p(x, y + 3, z, LAMP);
            }
            line(x, y + 5, 7, x, y + 5, 11, d % 5 == 0 ? LAMP : BLUE_STAINED_GLASS);
        }
    }

    private void crown() {
        deck(0, TERRACE, 0, 13, 6, 0, STEEL);
        deck(0, TERRACE + 1, 0, 13, 6, 1, CYAN_STAINED_GLASS);
        deck(0, TERRACE, 0, 11, 5, 1, SEA_LANTERN);
        for (int s : new int[] {-1, 1}) {
            for (int x : new int[] {-8, 8}) {
                p(x, TERRACE + 1, s * 6, FRAME);
                p(x, TERRACE + 2, s * 6, END_ROD);
            }
            for (int i = 0; i < 28; i++) {
                int r = 11 - i / 3;
                int y = TERRACE + i;
                for (int z : new int[] {-2, 2}) {
                    p(s * r, y, z, STEEL);
                    p(s * (r + 1), y, z, SEA_LANTERN);
                }
                p(s * r, y, 0, MAGENTA_STAINED_GLASS);
                p(s * r, y, 1, FRAME);
                p(s * r, y, -1, FRAME);
            }
        }
        for (int y : new int[] {164, 170}) {
            deck(0, y, 0, y == 164 ? 12 : 8, 5, 1, GOLD);
            deck(0, y + 1, 0, y == 164 ? 12 : 8, 5, 1, LAMP);
        }
        deck(0, 179, 0, 3, 1, 0, FRAME);
        post(0, 0, 153, 180, SEA_LANTERN);
        post(0, 0, 181, 183, END_ROD);
        p(0, 184, 0, LAMP);
    }

    private void lifts() {
        // Glass shafts with open fence gates hold in the water. A dry ladder serves every level too.
        for (int x : new int[] {-5, 5}) {
            fill(x - 1, 1, -7, x + 1, TERRACE + 2, -5, LIGHT_BLUE_STAINED_GLASS);
            post(x, -7, 1, TERRACE + 2, SEA_LANTERN);
            post(x, -6, 1, TERRACE + 1, AIR);
            p(x, 0, -6, x > 0 ? SOUL_SAND : STEEL);
            if (x > 0) {
                var bubble = BUBBLE_COLUMN.defaultBlockState().setValue(BlockStateProperties.DRAG, false);
                for (int y = 1; y <= TERRACE + 1; y++) p(x, y, -6, bubble);
            } else p(x, 1, -6, WATER);
            for (int y = 0; y <= TERRACE; y += 8) {
                if (y == 8 || y == 16 || y == GARDEN + 8 || y == DINING + 8) continue;
                for (int j = 1; j <= 2; j++) {
                    p(x, y + j, -5, WARPED_FENCE_GATE.defaultBlockState().setValue(BlockStateProperties.OPEN, true));
                }
                Block light = x > 0 ? SEA_LANTERN : OCHRE_FROGLIGHT;
                row(x - 1, x + 1, y + 3, -5, light);
                fill(x - 1, y + 1, -4, x + 1, y + 3, -3, AIR);
                row(x - 1, x + 1, y, -4, x > 0 ? CYAN_CONCRETE : ORANGE_CONCRETE);
                if (y < TERRACE) {
                    p(x, y + 4, -5, x > 0 ? CYAN_CONCRETE : ORANGE_CONCRETE);
                    for (int u = -1; u <= 1; u++) {
                        p(x + u, y + 5 + (x > 0 ? 1 - Math.abs(u) : Math.abs(u)), -5, light);
                    }
                }
                sign(x - Integer.signum(x), y + 2, -4, directory(y, x > 0));
            }
        }
        ladder(0, -8, 1, TERRACE, POLISHED_BLACKSTONE);
        for (int y = 0; y < TERRACE; y += 8) fill(0, y + 1, -7, 0, y + 3, -7, AIR);
        // Head clearance at the two rooftop exits.
        fill(-6, TERRACE + 2, -6, 6, TERRACE + 5, -6, AIR);
    }

    private SignText directory(int y, boolean up) {
        return new SignText().setColor(up ? DyeColor.LIGHT_BLUE : DyeColor.ORANGE).setHasGlowingText(true)
                .setMessage(0, Component.translatable("pc_crusher.tower." + (up ? "up" : "down"), y + Era.FLOOR))
                .setMessage(1, Component.translatable("pc_crusher.tower.terrace", Era.FLOOR + TERRACE))
                .setMessage(2, Component.translatable("pc_crusher.tower.dining", Era.FLOOR + DINING))
                .setMessage(3, Component.translatable("pc_crusher.tower.garden", Era.FLOOR + GARDEN));
    }
}
