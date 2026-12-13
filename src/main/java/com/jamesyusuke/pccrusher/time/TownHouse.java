package com.jamesyusuke.pccrusher.time;

import static net.minecraft.core.Direction.*;
import static net.minecraft.world.level.block.Blocks.*;

import net.minecraft.world.level.block.Block;

/** A stone shop with a projecting timber storey, an attic and a steep, flared roof. */
final class TownHouse extends Plot {
    private record Tiles(Block stairs, Block ridge, Block trim, Block cloth) {}
    private static final Tiles[] ROOFS = {new Tiles(BRICK_STAIRS, BRICKS, DARK_OAK_STAIRS, RED_WOOL),
            new Tiles(DEEPSLATE_BRICK_STAIRS, DEEPSLATE_TILES, POLISHED_BLACKSTONE_STAIRS, BLUE_WOOL),
            new Tiles(DARK_PRISMARINE_STAIRS, DARK_PRISMARINE, DEEPSLATE_TILE_STAIRS, CYAN_WOOL),
            new Tiles(SPRUCE_STAIRS, SPRUCE_PLANKS, DARK_OAK_STAIRS, ORANGE_WOOL)};
    private final int style;
    private final Tiles roof;
    private final Block plaster;
    private final int eave;
    private final int width;

    TownHouse(Plot site, int style) {
        super(site);
        this.style = style;
        roof = ROOFS[style % ROOFS.length];
        plaster = switch (style % 5) {
            case 1 -> STRIPPED_BIRCH_WOOD;
            case 2 -> WHITE_TERRACOTTA;
            case 3 -> SMOOTH_SANDSTONE;
            default -> CALCITE;
        };
        eave = style % 3 == 0 ? 14 : 10;
        width = style % 2 == 0 ? 5 : 6;
    }

    void build() {
        fill(-width, 1, -7, width, 1, 7, AIR);
        for (int y = 0; y <= eave; y += 5) {
            fill(-width, y, -6, width, y, 6, y == 0 ? POLISHED_ANDESITE : SPRUCE_PLANKS);
        }
        for (int s : new int[] {-1, 1}) {
            int x = s * width;
            for (int z = -6; z <= 6; z++) {
                for (int y = 1; y <= eave; y++) {
                    boolean beam = z % 3 == 0 || y % 5 == 0;
                    boolean pane = y % 5 == 2 || y % 5 == 3;
                    Block wall = y < 5 ? stone(x, y, z) : plaster;
                    p(y < 5 ? x - s : x, y, z, beam ? DARK_OAK_LOG : pane ? LIGHT_GRAY_STAINED_GLASS : wall);
                }
                if (z % 3 == 0) {
                    stair(x, 4, z, SPRUCE_STAIRS, s > 0 ? WEST : EAST, true);
                    p(x, 1, z, COBBLESTONE);
                }
                if (z % 3 != 0) p(x + s, 6, z, SPRUCE_SLAB);
            }
            facade(s);
        }
        roof();
        if (style % 4 < 2) bay();
        if (style % 3 == 0) balcony();
        if (style % 5 < 3) ivy();
        interior();
        ladder(width - 2, -4, 1, eave - 1, SPRUCE_LOG);
    }

    private void balcony() {
        // The projecting beams sit below the top-floor flower boxes.
        fill(-width + 1, 10, 8, width - 1, 10, 9, SPRUCE_PLANKS);
        for (int x = 1 - width; x < width; x++) {
            p(x, 11, 9, x % 3 == 0 ? DARK_OAK_LOG : DARK_OAK_FENCE);
        }
        for (int s : new int[] {-1, 1}) {
            stair(s * 4, 9, 8, DARK_OAK_STAIRS, NORTH, true);
            p(s * 3, 12, 9, LANTERN);
            p(s * (width - 1), 11, 8, DARK_OAK_FENCE);
        }
        post(0, 7, 11, 13, AIR);
    }

    private void ivy() {
        int s = style % 2 == 0 ? -1 : 1;
        for (int z = -5; z <= 5; z++) {
            int drop = pattern(style, 0, z) % 4;
            if (drop == 0) continue;
            for (int n = 0; n < drop; n++) {
                leaf(s * (width + 1), eave - n, z,
                        n == drop - 1 && z % 2 == 0 ? FLOWERING_AZALEA_LEAVES : AZALEA_LEAVES);
            }
        }
        for (int y = eave - 3; y <= eave; y++) {
            leaf(s * width, y, 8, y % 3 == 0 ? FLOWERING_AZALEA_LEAVES : OAK_LEAVES);
        }
    }

    private void facade(int side) {
        int z = side * 6;
        for (int x = -width; x <= width; x++) {
            int a = Math.abs(x);
            for (int y = 1; y <= eave; y++) {
                if (y < 5) {
                    if (a > 1 || y == 4) p(x, y, z, a == 3 && y >= 2 && y <= 3 ? GLASS : stone(x, y, z));
                    continue;
                }
                boolean frame = a == width || a == 0 || a == 1 || a == 4 || y % 5 == 0;
                boolean window = (a == 2 || a == 3) && (y % 5 == 2 || y % 5 == 3);
                p(x, y, z + side, frame ? DARK_OAK_LOG : window ? LIGHT_BLUE_STAINED_GLASS : plaster);
            }
            p(x, 5, z + side, DARK_OAK_WOOD);
            if (a == 1 || a == width - 1 || a == 3) {
                stair(x, 4, z + side, DARK_OAK_STAIRS, side > 0 ? NORTH : SOUTH, true);
            }
            if (a > width - 1) continue;
            int top = eave + 1 + (int) ((width - a) * 1.24);
            for (int y = eave + 1; y <= top; y++) {
                boolean beam = a == 0 || y == eave + 1 || y == eave + 5 || a == top - y + 2;
                p(x, y, z + side, beam ? DARK_OAK_WOOD : plaster);
            }
        }
        for (int s : new int[] {-1, 1}) {
            post(s * 2, z + side, 1, 4, STRIPPED_SPRUCE_LOG);
            p(s * 2, 1, z + side, STONE_BRICKS);
            p(s, 3, z, DARK_OAK_PLANKS);
            post(s, z, 1, 2, DARK_OAK_LOG);
            for (int y = 6; y + 2 <= eave; y += 5) {
                for (int j = 2; j <= 3; j++) {
                    p(s * j, y, z + side * 2, GRASS_BLOCK);
                    p(s * j, y + 1, z + side * 2, (j + style) % 2 == 0 ? POPPY : OXEYE_DAISY);
                    shutter(s * j, y, z + side * 3, SPRUCE_TRAPDOOR, side > 0 ? SOUTH : NORTH);
                }
                for (int j = y + 1; j <= y + 2; j++) {
                    shutter(4 * s, j, z + side * 2, DARK_OAK_TRAPDOOR, side > 0 ? SOUTH : NORTH);
                }
            }
            post(s, z + side, eave + 2, eave + 3, YELLOW_STAINED_GLASS);
            post(s, z, eave + 2, eave + 3, OCHRE_FROGLIGHT);
        }
        if (side == 1) {
            for (int x = -3; x <= 3; x++) {
                Block fabric = x % 2 == 0 ? WHITE_WOOL : roof.cloth;
                p(x, 5, 8, fabric);
                p(x, 4, 9, fabric);
                p(x, 5, 9, x % 2 == 0 ? WHITE_CARPET : LIGHT_GRAY_CARPET);
                if (x % 2 == 0) p(x, 3, 9, fabric);
            }
            for (int s : new int[] {-1, 1}) {
                post(s * 3, 9, 1, 3, SPRUCE_FENCE);
                p(s * 4, 1, 8, BARREL);
                p(s * 4, 2, 8, s == 1 ? LANTERN : POTTED_FERN);
            }
            // Project the shop emblem over the street on an oak bracket.
            int sign = style % 2 == 0 ? width : -width;
            line(sign, 6, 7, sign, 6, 10, DARK_OAK_WOOD);
            p(sign, 5, 9, CHAIN);
            p(sign, 4, 9, style % 2 == 0 ? CARTOGRAPHY_TABLE : SMITHING_TABLE);
            pendant(sign, 3, 9, 0, false);
        } else {
            p(0, 4, -7, DARK_OAK_PLANKS);
            pendant(0, 3, -7, 0, false);
        }
    }

    private void roof() {
        for (int side : new int[] {-1, 1}) {
            for (int i = 0; i <= width + 2; i++) {
                int x = side * (width + 2 - i);
                int y = eave + 1 + i + Math.max(0, i - 2) / 3;
                for (int z = -8; z <= 8; z++) {
                    boolean trim = Math.abs(z) == 8 || Math.abs(z) == 6 || i == 0;
                    if (i > 0) p(x, y - 1, z, trim ? DARK_OAK_WOOD : roof.ridge);
                    if (i == 0) stair(x, y - 1, z, roof.trim, side > 0 ? WEST : EAST, true);
                    if (x == 0) p(x, y, z, roof.ridge);
                    else stair(x, y, z, trim ? roof.trim : roof.stairs, side > 0 ? WEST : EAST, false);
                }
            }
            int ridge = eave + 3 + width + width / 3;
            p(0, ridge + 1, side * 8, DARK_OAK_FENCE);
            p(0, ridge + 2, side * 8, LIGHTNING_ROD);
            if (side == 1 || style % 2 == 0) {
                int z = side > 0 ? 2 : -3;
                int x = side * (width + 1);
                for (int j = -1; j <= 1; j++) {
                    fill(Math.min(x, side * 2), eave + 2, z + j, Math.max(x, side * 2), eave + 4, z + j, SPRUCE_PLANKS);
                    p(x, eave + 3, z + j, j == 0 ? OCHRE_FROGLIGHT : DARK_OAK_LOG);
                }
                for (int j = -2; j <= 2; j++) {
                    fill(Math.min(x, side * 2), eave + 6 - Math.abs(j), z + j, Math.max(x, side * 2),
                            eave + 6 - Math.abs(j), z + j, roof.ridge);
                }
            }
        }
        int h = eave + width + 6;
        fill(-4, eave, -4, -3, h, -3, BRICKS);
        fill(-4, h - 1, -4, -3, h - 1, -3, STONE_BRICKS);
        fill(-4, h + 1, -4, -3, h + 1, -3, BRICKS);
        p(-3, h + 2, -3, FLOWER_POT);
    }

    private void bay() {
        int x = -width - 1;
        for (int y = 5; y <= 10; y++) {
            for (int z = -2; z <= 2; z++) {
                p(x, y, z, Math.abs(z) == 2 || y == 5 || y == 10 ? SPRUCE_LOG : y == 6 ? plaster : GLASS);
            }
        }
        for (int z = -3; z <= 3; z++) {
            fill(x - 1, 13 - Math.abs(z), z, x + 4, 13 - Math.abs(z), z, roof.ridge);
        }
        for (int z : new int[] {-2, 2}) {
            stair(x, 4, z, SPRUCE_STAIRS, EAST, true);
            post(x + 1, z, 1, 4, SPRUCE_LOG);
        }
    }

    private void interior() {
        for (int y = 0; y < eave - 1; y += 5) {
            row(-width + 1, width - 1, y + 4, 0, DARK_OAK_LOG);
            pendant(0, y + 3, 0, 0, false);
            fill(-1, y + 1, -3, 1, y + 1, 3, style % 2 == 0 ? RED_CARPET : BLUE_CARPET);
            for (int z = -2; z <= 2; z++) {
                stair(width - 2, y + 1, z, SPRUCE_STAIRS, EAST, false);
                if (z % 2 == 0) {
                    p(width - 3, y + 1, z, OAK_FENCE);
                    p(width - 3, y + 2, z, SPRUCE_PRESSURE_PLATE);
                }
            }
            int x = 2 - width;
            fill(x, y + 1, -3, x, y + 3, 2, BOOKSHELF);
            if (y == 0) {
                for (int z = -2; z <= 1; z++) {
                    p(x, 1, z, style % 2 == 0 ? BARREL : BRICKS);
                    p(x, 2, z, style % 2 == 0 ? CRAFTING_TABLE : FURNACE);
                }
                p(x, 1, 3, style % 2 == 0 ? CARTOGRAPHY_TABLE : SMITHING_TABLE);
            }
        }
    }
}
