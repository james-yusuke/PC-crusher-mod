package com.jamesyusuke.pccrusher.time;

import static net.minecraft.world.level.block.Blocks.*;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/**
 * A district spans 8x8 chunks. Its 32-block lots are aligned to chunk boundaries, so generating
 * one quarter of a house never requires a neighbouring chunk or depends on the order of visits.
 */
final class Countryside {
    private static final int FLOOR = Era.FLOOR;
    private static final int SEA_LEVEL = FLOOR - 2;
    private static final int BASE = SEA_LEVEL - 1;
    private static final Map<Lot, CityPlan> PLANS = new ConcurrentHashMap<>();
    private enum Kind { HOUSE, TOWER, FIELD, PARK, WOODS, CHERRY, SPIRE }

    private record Lot(Kind kind, int style) {
        CityPlan build() {
            CityPlan plan = new CityPlan();
            if (kind == Kind.WOODS || kind == Kind.CHERRY) {
                Plot tree = new Plot(plan, 6 + style % 4, 6 + style / 4, Rotation.NONE);
                new Canopy(tree).gardenTree(kind == Kind.CHERRY, 5 + style % 5);
                return plan;
            }
            Plot site = new Plot(plan, 16, 16, Rotation.values()[(style / 3) % 4]);
            switch (kind) {
                case HOUSE -> new TownHouse(site, style).build();
                case TOWER -> new NeonTower(site, style, 6 + style * 7 % 23).build();
                case FIELD -> field(site, style);
                case PARK -> garden(site, style);
                case SPIRE -> pylon(site, style);
            }
            return plan;
        }
    }

    private final WorldGenLevel level;
    private final Era era;
    private final long seed;
    private final BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();

    private Countryside(WorldGenLevel level, Era era) {
        this.level = level;
        this.era = era;
        seed = level.getSeed() ^ (0x9E3779B97F4A7C15L * (era.ordinal() + 1));
    }

    static void generate(WorldGenLevel level, Era era, ChunkPos local, ChunkPos target) {
        new Countryside(level, era).generate(local, target);
    }

    private void generate(ChunkPos local, ChunkPos target) {
        int x0 = local.getMinBlockX(), z0 = local.getMinBlockZ();
        boolean central = local.x >= -8 && local.x < 8 && local.z >= -8 && local.z < 8;
        int district = hash(local.x >> 3, local.z >> 3, 10) % 100;
        // Keep wild districts between the city blocks, including a wilderness northeast of the port.
        boolean wild = (local.x >> 3) == 1 && (local.z >> 3) == -2;
        boolean built = !central && !wild && district < switch (era) {
            case FUTURE -> 61;
            case CONFLUENCE -> 48;
            default -> 38;
        };
        boolean electric = era == Era.FUTURE || era == Era.CONFLUENCE && district % 3 == 0;
        int lot = hash(local.x >> 1, local.z >> 1, 11);
        for (int i = 0; i < 16; i++) {
            for (int j = 0; j < 16; j++) {
                int x = x0 + i, z = z0 + j;
                cursor.set(target.getMinBlockX() + i, 0, target.getMinBlockZ() + j);
                int distance = Math.max(Math.abs(x), Math.abs(z));
                if (distance < 108) {
                    // Only the central port, its canals and the moat have a continuous water table.
                    column(BASE, SEA_LEVEL, WATER);
                    continue;
                }
                int road = Math.min(axisDistance(x, 128), axisDistance(z, 128));
                int lane = Math.min(axisDistance(x, 32), axisDistance(z, 32));
                int n = hash(x, z, 12);
                if (road <= 4 || built && lane <= 2) {
                    street(x, z, road, electric, n);
                } else if (built) {
                    column(BASE, FLOOR - 1, STONE);
                    boolean path = Math.abs((x & 31) - 16) <= 1 || Math.abs((z & 31) - 16) <= 1;
                    put(FLOOR, electric ? (path ? POLISHED_ANDESITE : DEEPSLATE_TILES)
                            : path ? GRAVEL : GRASS_BLOCK);
                    if (!path && !electric && n % 12 == 0) put(FLOOR + 1, SHORT_GRASS);
                } else {
                    hillside(x, z, n, height(x, z));
                    if (era == Era.CONFLUENCE) suspendedCliffs(x, z, n, road);
                }
            }
        }
        if (central && Math.max(Math.abs(x0 + 8), Math.abs(z0 + 8)) < 112) return;
        if (built) {
            Kind kind = switch (lot % 9) {
                case 0 -> Kind.PARK;
                case 1, 2 -> electric ? Kind.SPIRE : Kind.FIELD;
                default -> electric ? Kind.TOWER : Kind.HOUSE;
            };
            Lot plot = new Lot(kind, (lot / 9) % 32);
            PLANS.computeIfAbsent(plot, Lot::build).place(level, new ChunkPos(local.x & 1, local.z & 1), target);
        } else {
            int n = hash(local.x, local.z, 18);
            int style = n % 16;
            int x = x0 + 6 + style % 4, z = z0 + 6 + style / 4;
            if (era == Era.CONFLUENCE && !central && islandMask(x, z) > .23) {
                Lot grove = new Lot(Kind.CHERRY, style);
                PLANS.computeIfAbsent(grove, Lot::build).place(level, ChunkPos.ZERO, target, islandHeight(x, z, islandMask(x, z)));
            }
            int y = height(x, z);
            if (y > SEA_LEVEL + 1 && y < FLOOR + (era == Era.FUTURE ? 8 : 21) && n % 100 < (era == Era.FUTURE ? 33 : 76)) {
                Lot tree = new Lot(era == Era.PAST ? Kind.WOODS : Kind.CHERRY, style);
                PLANS.computeIfAbsent(tree, Lot::build).place(level, ChunkPos.ZERO, target, y);
            }
        }
    }

    private static void field(Plot p, int style) {
        p.fill(-10, 1, -10, 10, 1, 10, AIR);
        for (int x = -9; x <= 9; x++) {
            for (int z = -9; z <= 9; z++) {
                if (Math.abs(x) == 5) {
                    p.p(x, 0, z, WATER);
                } else if (x != 0) {
                    p.p(x, 0, z, FARMLAND.defaultBlockState().setValue(BlockStateProperties.MOISTURE, 7));
                    Block crop = (x < 0) == (style % 2 == 0) ? WHEAT : CARROTS;
                    p.p(x, 1, z, crop.defaultBlockState().setValue(BlockStateProperties.AGE_7, 7));
                }
            }
        }
        for (int side : new int[] {-1, 1}) {
            p.line(side * 10, 1, -10, side * 10, 1, 10, SPRUCE_SLAB);
            p.post(side * 10, 9, 1, 2, SPRUCE_LOG);
            p.p(side * 10, 3, 9, LANTERN);
            p.fill(side * 7 - 1, 1, 10, side * 7 + 1, 2, 11, HAY_BLOCK);
        }
    }

    private static void garden(Plot p, int style) {
        for (int x : new int[] {-7, 7}) {
            for (int z : new int[] {-7, 7}) {
                p.deck(x, 0, z, 4, 2, 0, MOSS_BLOCK);
                p.deck(x, 1, z, 4, 2, 1, STONE_BRICK_SLAB);
                new Canopy(p.at(x, z, Rotation.NONE)).gardenTree(style % 2 == 0, 6 + style % 4);
            }
        }
        p.deck(0, 1, 0, 4, 2, 1, POLISHED_TUFF);
        p.deck(0, 1, 0, 3, 1, 0, WATER);
        p.post(0, 0, 1, 4, CHISELED_TUFF);
        p.deck(0, 4, 0, 2, 1, 1, PRISMARINE_BRICK_SLAB);
        p.p(0, 5, 0, SEA_LANTERN);
    }

    private static void pylon(Plot p, int style) {
        int height = 19 + style % 10;
        Block light = style % 2 == 0 ? SEA_LANTERN : PEARLESCENT_FROGLIGHT;
        p.deck(0, 1, 0, 8, 4, 0, POLISHED_BLACKSTONE);
        for (int side : new int[] {-1, 1}) {
            for (int y = 2; y < height; y++) {
                int x = side * (4 + (int) Math.round(3 * Math.sin(Math.PI * y / height)));
                p.fill(x - 1, y, -2, x + 1, y, 2, SMOOTH_QUARTZ);
                p.p(x, y, 3, light);
                p.p(x, y, -3, light);
            }
            p.deck(0, height + side, 0, 9, 5, 1, CYAN_STAINED_GLASS);
        }
        p.deck(0, height, 0, 9, 5, 1, light);
        p.row(-8, 8, height, 0, POLISHED_BLACKSTONE);
        p.post(0, 0, 2, height + 3, light);
        p.post(0, 0, height + 4, height + 9, END_ROD);
        for (int i = -4; i <= 4; i++) {
            p.deck(0, height / 2 + i, 0, 4 - Math.abs(i), 1, 1, i % 2 == 0 ? light : MAGENTA_STAINED_GLASS);
        }
    }

    private void street(int x, int z, int road, boolean electric, int n) {
        boolean bridge = road <= 4 && Math.abs(noise(x, z, 64)) < 0.14;
        if (bridge && road < 4) column(BASE, SEA_LEVEL, WATER);
        else column(BASE, FLOOR - 1, STONE);
        Block surface = electric ? GRAY_CONCRETE : n % 5 == 0 ? COBBLESTONE : ANDESITE;
        if (road == 4) surface = electric ? CYAN_TERRACOTTA : STONE_BRICKS;
        if (road == 0 && ((x + z) & 7) < 4) surface = electric ? SEA_LANTERN : SMOOTH_SANDSTONE;
        put(FLOOR, surface);
        if (road == 4 && ((x + z) & 15) == 3 && axisDistance(x, 32) > 2 && axisDistance(z, 32) > 2) {
            column(FLOOR + 1, FLOOR + 3, electric ? POLISHED_BLACKSTONE_WALL : SPRUCE_FENCE);
            put(FLOOR + 4, electric ? SEA_LANTERN : OCHRE_FROGLIGHT);
            put(FLOOR + 5, electric ? QUARTZ_SLAB : DARK_OAK_SLAB);
        }
    }

    private void hillside(int x, int z, int n, int top) {
        if (top <= SEA_LEVEL) {
            // Cut into the flat generator's stone bed so streams have real depth.
            column(BASE, top - 1, STONE);
            put(top, era == Era.FUTURE ? PRISMARINE : n % 3 == 0 ? CLAY : GRAVEL);
            column(top + 1, SEA_LEVEL, WATER);
            return;
        }
        if (era == Era.FUTURE && top >= FLOOR + 8) {
            column(BASE, top - 5, BASALT);
            column(top - 4, top - 1, POLISHED_BASALT);
            put(top - 2, top % 8 == 0 ? SEA_LANTERN : AMETHYST_BLOCK);
            put(top, n % 4 == 0 ? AMETHYST_BLOCK : TINTED_GLASS);
            if (n % 95 == 0) {
                column(top + 1, top + 2 + n % 7, CYAN_STAINED_GLASS);
                put(top + 3 + n % 7, PEARLESCENT_FROGLIGHT);
            }
            return;
        }
        column(BASE, top - 3, STONE);
        if (top >= FLOOR + 21) {
            column(top - 2, top - 1, n % 4 == 0 ? TUFF : STONE);
            put(top, top + n % 5 >= FLOOR + 33 ? SNOW_BLOCK : n % 3 == 0 ? ANDESITE : STONE);
            return;
        }
        column(Math.max(BASE, top - 2), top - 1, DIRT);
        if (top == SEA_LEVEL + 1) put(top, era == Era.FUTURE ? CALCITE : SAND);
        else {
            put(top, era == Era.PAST && n % 6 == 0 ? MOSS_BLOCK : GRASS_BLOCK);
            if (n % 7 == 0) put(top + 1, SHORT_GRASS);
            else if (n % 37 == 0) put(top + 1, (x + z) % 2 == 0 ? CORNFLOWER : OXEYE_DAISY);
        }
    }

    // Each plateau is clipped to its own wild district, so no floating rock cuts through a building.
    private void suspendedCliffs(int x, int z, int n, int road) {
        if (road < 10 || Math.max(Math.abs(x), Math.abs(z)) < 128) return;
        double island = islandMask(x, z);
        if (island <= 0) return;
        int top = islandHeight(x, z, island);
        int base = top - 2 - (int) (island * 17) - n % 3;
        column(base, top - 2, TUFF);
        put(top - 1, DIRT);
        put(top, MOSS_BLOCK);
        if (n % 9 == 0) put(top + 1, PINK_PETALS);
        if (n % 13 == 0) {
            column(base - 2 - n % 6, base, AMETHYST_BLOCK);
            put(base - 3 - n % 6, SEA_LANTERN);
        }
    }

    private double islandMask(int x, int z) {
        int u = x >> 7, v = z >> 7;
        double dx = (x & 127) - 53 - hash(u, v, 17) % 22;
        double dz = (z & 127) - 53 - hash(u, v, 19) % 22;
        return 1 - Math.hypot(dx / 34, dz / 26) + noise(x, z, 16) * .37;
    }

    private int islandHeight(int x, int z, double island) {
        return FLOOR + 55 + hash(x >> 7, z >> 7, 20) % 16 + (int) (noise(x, z, 32) * 7 + island * 4);
    }

    private int height(int x, int z) {
        int road = Math.min(axisDistance(x, 128), axisDistance(z, 128));
        int bank = Math.max(Math.abs(x), Math.abs(z)) - 108;
        double fade = smooth(Math.clamp(Math.min(road - 4, bank) / 29.0, 0, 1));
        double fold = noise(x, z, 64) + noise(x, z, 32) * .34;
        double detail = noise(x, z, 16);
        double river = Math.abs(fold + .13 * detail);
        double peak = Math.max(0, 1 - Math.hypot((x & 127) - 64, (z & 127) - 64) / 56);
        double rise = switch (era) {
            case PAST -> 11 + 39 * peak + Math.abs(fold) * 13 + detail * 5;
            case FUTURE -> 4 * Math.round(1.2 + 6 * peak + 2.2 * fold + detail * 1.6);
            default -> 7 + 18 * peak + Math.abs(fold) * 12 + detail * 3;
        };
        double valley = smooth(Math.clamp((river - .04) / .28, 0, 1));
        return FLOOR + (int) Math.round(fade * (-8 + (rise + 8) * valley));
    }

    private static int axisDistance(int a, int step) {
        int rest = Math.floorMod(a, step);
        return Math.min(rest, step - rest);
    }

    private double noise(int x, int z, int step) {
        int u = Math.floorDiv(x, step), v = Math.floorDiv(z, step);
        double a = smooth(Math.floorMod(x, step) / (double) step);
        double b = smooth(Math.floorMod(z, step) / (double) step);
        double lo = hash(u, v, step) * (1 - a) + hash(u + 1, v, step) * a;
        double hi = hash(u, v + 1, step) * (1 - a) + hash(u + 1, v + 1, step) * a;
        return (lo * (1 - b) + hi * b) / 1073741824.0 - 1;
    }

    private static double smooth(double t) {
        return t * t * (3 - 2 * t);
    }

    private int hash(int x, int z, int salt) {
        long n = seed + x * 341873128712L + z * 132897987541L + salt * 0x9E3779B97F4A7C15L;
        n = (n ^ (n >>> 30)) * 0xBF58476D1CE4E5B9L;
        n = (n ^ (n >>> 27)) * 0x94D049BB133111EBL;
        return (int) (n ^ (n >>> 31)) & Integer.MAX_VALUE;
    }

    private void put(int y, Block block) {
        level.setBlock(cursor.setY(y), block.defaultBlockState(), Block.UPDATE_CLIENTS);
    }

    private void column(int bottom, int top, Block block) {
        for (int y = bottom; y <= top; y++) put(y, block);
    }
}
