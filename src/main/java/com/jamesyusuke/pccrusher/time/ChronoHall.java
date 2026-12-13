package com.jamesyusuke.pccrusher.time;

import static net.minecraft.core.Direction.*;
import static net.minecraft.world.level.block.Blocks.*;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.SignText;

/** The public archive and its hidden court share a clock face, but run in opposite directions. */
final class ChronoHall extends Plot {
    private static final Block DARK = POLISHED_BLACKSTONE;
    private static final Block BRASS = WAXED_CUT_COPPER;
    private static final Block AMBER = OCHRE_FROGLIGHT;
    private static final Block ICE = SEA_LANTERN;
    private static final double HOUR = Math.PI / 6;

    private ChronoHall() {
        super(new CityPlan(), 0, 0, Rotation.NONE);
    }

    static CityPlan plan(Era era) {
        ChronoHall hall = new ChronoHall();
        if (era == Era.BUREAU) hall.archive();
        else hall.court();
        hall.exit();
        return hall.plan;
    }

    private void exit() {
        int z = Chronology.EXIT;
        row(-2, 2, 0, z, ICE);
        for (int s : new int[] {-1, 1}) {
            post(s * 3, z, 1, 6, WAXED_OXIDIZED_COPPER);
            post(s * 3, z - 1, 1, 5, ICE);
            post(s * 4, z, 1, 5, DARK);
        }
        row(-2, 2, 6, z, ICE);
        row(-3, 3, 7, z, DARK);
        row(-1, 1, 8, z, ICE);
    }

    private void archive() {
        deck(0, -1, 0, 31, 9, 0, DARK);
        deck(0, 0, 0, 31, 9, 0, SMOOTH_SANDSTONE);
        deck(0, 0, 0, 28, 8, 1, BRASS);
        for (int z = -24; z <= 26; z++) {
            row(-3, 3, 0, z, RED_TERRACOTTA);
            for (int s : new int[]{-1, 1}) {
                p(s * 3, 0, z, z % 5 == 0 ? AMBER : BRASS);
                p(s * 4, 0, z, DARK_OAK_PLANKS);
            }
        }
        // Glazed walls, elevated stacks and a continuous gallery with twin staircases.
        for (int y = 1; y <= 26; y++) {
            deck(0, y, 0, 31, 9, 1, y % 8 == 0 ? BRASS : ORANGE_STAINED_GLASS);
        }
        for (int s : new int[] {-1, 1}) {
            int x = s * 21;
            fill(x - 8, 8, -22, x + 8, 8, 20, DARK_OAK_PLANKS);
            fill(13 * s, 9, -22, 13 * s, 9, 16, YELLOW_STAINED_GLASS);
            for (int step = 1; step <= 8; step++) {
                for (int u = 14; u <= 17; u++) {
                    post(s * u, 28 - step, 1, step - 1, SPRUCE_PLANKS);
                    stair(s * u, step, 28 - step, DARK_OAK_STAIRS, NORTH, false);
                }
            }
            for (int z = -20; z <= 20; z += 8) {
                int v = 18 * s;
                fill(v - 1, 1, z - 1, v + 1, 26, z + 1, DARK_OAK_LOG);
                post(v - s, z, 1, 25, AMBER);
                post(v - 2 * s, z, 1, 25, ORANGE_STAINED_GLASS);
                for (int k = 0; k < 14; k++) {
                    int h = 14 + (int) (11 * Math.sqrt(1 - Math.pow(1 - k / 14.0, 2)));
                    post(s * (16 - k), z, h, 27, WAXED_CUT_COPPER);
                    p(s * (16 - k), h, z + 1, AMBER);
                }
                pendant(s * 11, 10, z, 16, false);
                for (int floor : new int[] {0, 8}) {
                    int a = s * 26;
                    fill(a - 3, floor + 1, z, a + 3, floor + 5, z, BOOKSHELF);
                    row(a - 3, a + 3, floor + 6, z, DARK_OAK_SLAB);
                    for (int end : new int[] {-3, 3}) post(a + end, z, floor + 1, floor + 6, STRIPPED_SPRUCE_LOG);
                }
            }
            for (int z = -12; z <= 12; z += 6) {
                int a = s * 10;
                row(a - 3, a + 3, 1, z, STRIPPED_DARK_OAK_LOG);
                row(a - 3, a + 3, 2, z, SMOOTH_SANDSTONE_SLAB);
                for (int u : new int[] {-2, 2}) {
                    p(a + u, 2, z, DARK_OAK_PLANKS);
                    p(a + u, 3, z, ORANGE_STAINED_GLASS);
                    p(a + u, 3, z - 1, AMBER);
                    stair(a + u, 1, z - 2, SPRUCE_STAIRS, NORTH, false);
                }
                p(a, 2, z, LANTERN);
                p(a + 3 * s, 2, z, POTTED_FERN);
                p(a - 3 * s, 2, z, LECTERN);
            }
            fill(s * 10 - 5, 1, -19, s * 10 + 5, 2, -18, POLISHED_GRANITE);
            row(s * 10 - 5, s * 10 + 5, 3, -18, SMOOTH_SANDSTONE_SLAB);
            sign(s * 8, 2, -17, new SignText().setColor(DyeColor.YELLOW).setHasGlowingText(true)
                    .setMessage(1, Component.translatable("pc_crusher.time.bureau"))
                    .setMessage(2, Component.literal(s < 0 ? "I  -  VI" : "VII  -  XII")));
        }
        for (int layer = 0; layer <= 5; layer++) {
            deck(0, 26 + layer, 0, 31 - layer * 3, 9 - layer, 4, layer % 2 == 0 ? BRASS : AMBER);
        }
        deck(0, 32, 0, 13, 5, 0, YELLOW_STAINED_GLASS);
        for (int i = 0; i < 4; i++) {
            deck(0, 13 + i, 0, 4 + i, 3, 1, i % 2 == 0 ? BRASS : AMBER);
            post(i % 2 == 0 ? -5 : 5, i < 2 ? -5 : 5, 16, 31, CHAIN);
        }
        dial(13, -24, 12, false);
        for (int x = -13; x <= 13; x++) post(x, -25, 1, 26, DARK_OAK_PLANKS);
    }

    // The court has a luminous subfloor under the tiles the Regent can erase.
    static Block tile(int x, int z) {
        double r = Math.hypot(x, z);
        int ring = (int) Math.round(r);
        if (ring == 4 || ring == 20 || ring == 27) return AMBER;
        if (ring == 6 || ring == 18 || ring == 26) return BRASS;
        double spoke = Math.abs(Math.sin(Math.atan2(z, x) * 6));
        if (r > 20 && r < 26 && spoke < .22) return ICE;
        if (r > 6 && r < 18 && spoke < .13) return GILDED_BLACKSTONE;
        return r < 4 ? CRIMSON_PLANKS : ring % 4 == 1 ? POLISHED_BLACKSTONE_BRICKS : DEEPSLATE_TILES;
    }

    private void court() {
        for (int x = -30; x <= 30; x++) {
            for (int z = -30; z <= 30; z++) {
                double r = Math.hypot(x, z);
                if (r > 30) continue;
                p(x, -2, z, SHROOMLIGHT);
                p(x, -1, z, RED_STAINED_GLASS);
                p(x, 0, z, tile(x, z));
                if (r > 28.5) {
                    p(x, 1, z, DARK);
                    p(x, 2, z, RED_STAINED_GLASS);
                }
            }
        }
        for (int i = 0; i < 12; i++) {
            // Stand between hour marks, leaving the face and the south exit unobstructed.
            double a = (i + .5) * HOUR;
            int x = (int) Math.round(30 * Math.sin(a)), z = (int) Math.round(30 * Math.cos(a));
            int h = z < -20 ? 6 : 14 + (i % 3 == 0 ? 9 : 0);
            for (int y = -5; y <= h; y++) {
                deck(x, y, z, y % 7 == 0 ? 3 : 2, 1, 0, y % 7 == 0 ? BRASS : DARK);
                p(x - Integer.signum(x) * 2, y, z, AMBER);
                p(x, y, z - Integer.signum(z) * 2, AMBER);
            }
            post(x, z, h + 1, h + 5, RED_STAINED_GLASS);
            p(x, h + 6, z, AMBER);
            for (int j = 0; j < 3; j++) {
                int u = (int) Math.round(47 * Math.sin(a + j * .15));
                int v = (int) Math.round(47 * Math.cos(a + j * .15));
                post(u, v, -4, 44 + j * 9, j == 0 ? AMBER : RED_STAINED_GLASS);
            }
        }
        for (int y : new int[]{25, 29, 37}) {
            deck(0, y, 0, 32, 19, 1, BRASS);
            deck(0, y + 1, 0, 32, 19, 1, y == 29 ? ICE : AMBER);
        }
        // Clock sits inside the outer gallery rings.
        dial(21, -28, 18, true);
    }

    private void dial(int y, int z, int radius, boolean reversed) {
        for (int i = -radius; i <= radius; i++) {
            for (int j = -radius; j <= radius; j++) {
                int edge = radius - (int) Math.round(Math.hypot(i, j));
                if (edge < 0) continue;
                Block face = switch (edge) {
                    case 0, 2 -> BRASS;
                    case 1 -> AMBER;
                    default -> reversed ? edge == 8 ? GILDED_BLACKSTONE : TINTED_GLASS : DARK;
                };
                p(i, y + j, z, face);
            }
        }
        for (int i = 0; i < 12; i++) {
            int d = radius - 3;
            double a = i * HOUR;
            int x = (int) Math.round(d * Math.sin(a)), v = (int) Math.round(d * Math.cos(a));
            int len = i % 3 == 0 ? 4 : 2;
            line(x, y + v, z + 1, (int) Math.round((d - len) * Math.sin(a)),
                    y + (int) Math.round((d - len) * Math.cos(a)), z + 1, i % 3 == 0 ? ICE : AMBER);
        }
        int s = reversed ? -1 : 1;
        line(0, y, z + 2, s * (radius - 5), y + radius / 3, z + 2, ICE);
        line(0, y, z + 2, -s * 3, y + radius / 2, z + 2, AMBER);
        fill(-1, y - 1, z + 3, 1, y + 1, z + 3, BRASS);
        p(0, y, z + 4, AMBER);
    }
}
