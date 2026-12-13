package com.jamesyusuke.pccrusher.time;

import static net.minecraft.core.Direction.*;
import static net.minecraft.world.level.block.Blocks.*;
import static net.minecraft.world.level.block.Rotation.*;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

final class Harbour extends Plot {
    private final Era city;
    private final boolean neon;
    private final Block kerb;

    private Harbour(Era city) {
        super(new CityPlan(), 0, 0, NONE);
        this.city = city;
        neon = city == Era.FUTURE;
        kerb = neon ? POLISHED_BLACKSTONE_BRICKS : STONE_BRICKS;
    }

    static CityPlan plan(Era city) {
        Harbour h = new Harbour(city);
        h.quays();
        h.quaysidePaths();
        h.districts();
        h.canals();
        h.market();
        h.plaza();
        h.cityGates();
        // A foundation stone distinguishes a fresh quay from the first generation of ports.
        h.p(0, -6, 0, h.neon ? CHISELED_QUARTZ_BLOCK : POLISHED_TUFF);
        new ClockHall(h.at(0, -34, NONE)).build(city);
        if (h.neon) new Starport(h.at(0, -64, NONE)).build();
        return h.plan;
    }

    // Four roads cross the harbour moat at the same height as the streets beyond it.
    private void cityGates() {
        for (Rotation rotation : Rotation.values()) {
            Plot road = at(0, 0, rotation);
            road.fill(-3, 1, 88, 3, 6, 90, AIR);
            for (int z = 87; z <= 111; z++) {
                road.row(-3, 3, 0, z, neon ? GRAY_CONCRETE : STONE_BRICKS);
                if (z < 90) continue;
                for (int side : new int[] {-1, 1}) {
                    int x = side * 4;
                    road.p(x, 0, z, kerb);
                    road.p(x, 1, z, neon ? CYAN_STAINED_GLASS : STONE_BRICK_WALL);
                    if (z % 6 == 0) {
                        road.fill(x - 1, -4, z, x + 1, -1, z, kerb);
                        road.p(x, 2, z, city.light);
                        road.p(x, 3, z, neon ? QUARTZ_SLAB : DARK_OAK_SLAB);
                    }
                }
            }
            for (int side : new int[] {-1, 1}) {
                int x = 5 * side;
                road.fill(x - 1, 1, 88, x + 1, 8, 91, kerb);
                road.fill(x - 1, 7, 88, x + 1, 7, 91, city.trim);
                road.post(x, 92, 3, 6, city.light);
                road.deck(x, 9, 89, 2, 1, 0, neon ? CYAN_STAINED_GLASS : DEEPSLATE_TILES);
                road.deck(x, 10, 89, 1, 0, 0, city.trim);
                road.p(x, 11, 89, city.light);
                road.post(x, 89, 12, 13, neon ? END_ROD : DARK_OAK_FENCE);
                road.stair(side * 3, 5, 90, STONE_BRICK_STAIRS, side < 0 ? WEST : EAST, true);
            }
            road.fill(-3, 6, 89, 3, 7, 90, kerb);
            road.row(-3, 3, 7, 91, city.trim);
            road.p(0, 6, 91, city.light);
            road.p(0, 8, 90, city.light);
        }
    }

    private void quays() {
        for (int x = -90; x <= 90; x++) {
            for (int z = -90; z <= 90; z++) {
                int ax = Math.abs(x), az = Math.abs(z);
                int edge = Math.min(90 - Math.max(ax, az), 159 - ax - az);
                if (edge < 0) continue;
                boolean canal = az >= 36 && az <= 43 && (z > 0 || ax >= 24);
                if (canal) continue;
                boolean road = ax <= 4 || Math.abs(ax - 43) <= 4 || Math.abs(ax - 65) <= 3 || az < 5
                        || Math.abs(az - 12) < 4 || Math.abs(az - 65) < 4 || Math.abs(az - 40) <= 8
                        || (az > 38 && Math.abs(ax - 22) <= 3);
                post(x, z, -6, -1, kerb);
                int texture = pattern(x, 0, z) % 16;
                Block pavement;
                if (neon) {
                    pavement = road ? GRAY_CONCRETE : DEEPSLATE_TILES;
                    if (ax == 3 || ax == 40 || ax == 46 || az == 33 || az == 45 || az == 3) {
                        pavement = texture % 5 == 0 ? SEA_LANTERN : CYAN_TERRACOTTA;
                    }
                    if ((ax == 43 && z % 5 == 0) || (az == 12 && x % 5 == 0)) pavement = SMOOTH_QUARTZ;
                } else {
                    pavement = road ? texture < 3 ? COBBLESTONE : texture < 9 ? ANDESITE : STONE : GRASS_BLOCK;
                    if (ax == 4 || ax == 39 || ax == 47 || az == 34 || az == 45 || az == 4) pavement = STONE_BRICKS;
                    if (!road && texture == 1 && edge > 4) p(x, 1, z, SHORT_GRASS);
                }
                p(x, 0, z, pavement);
                if (edge == 0) {
                    int height = city == Era.PAST ? 5 : 1;
                    post(x, z, 0, height, neon ? BLUE_STAINED_GLASS : TUFF_BRICKS);
                    if (city == Era.PAST && (ax + az) % 3 != 0) p(x, height + 1, z, STONE_BRICKS);
                    if ((ax + az) % 7 == 0) p(x, height, z, city.light);
                } else if (edge == 1 && city == Era.PAST) {
                    post(x, z, 0, 3, STONE_BRICKS);
                    p(x, 4, z, SPRUCE_PLANKS);
                }
            }
        }
        for (int sign : new int[] {-1, 1}) {
            for (int side : new int[] {-1, 1}) {
                lighthouse(72 * sign, 72 * side);
                if (!neon) ship(96 * sign, side * 21, side);
            }
        }
    }

    private void quaysidePaths() {
        for (int sign : new int[] {-1, 1}) {
            // Connect both sides of the central market to the bridge landings.
            for (int x : new int[] {6, 7, 8, 14}) {
                for (int z = 15; z <= 33; z++) {
                    p(sign * x, 1, z, AIR);
                    p(sign * x, 0, z, neon ? GRAY_CONCRETE : pattern(x, 0, z) % 3 == 0 ? GRAVEL : ANDESITE);
                }
            }
        }
    }

    private void districts() {
        for (int s : new int[] {-1, 1}) {
            for (int z : new int[] {-77, -55, -23, 0, 22, 55, 77}) {
                for (int d : new int[] {11, 32, 54, 76}) {
                    if (d == 11 && z < 50 && z != -77 || d == 76 && Math.abs(z) == 77) continue;
                    if (neon && d == 11 && z == -77) continue;
                    int x = d * s;
                    int seed = pattern(x, 3, z) % 97;
                    Rotation facing = z < 0 ? NONE : CLOCKWISE_180;
                    if (z == 0 || z == 77 && d == 32) facing = s < 0 ? COUNTERCLOCKWISE_90 : CLOCKWISE_90;
                    if (z == 22) facing = NONE;
                    if (z == -55) facing = CLOCKWISE_180;
                    if (d == 32 && z == 0) x = s * 28;
                    Plot site = at(x, z, facing);
                    boolean future = neon || city == Era.CONFLUENCE && (x > 0 && z != 0 || x < 0 && z == -77);
                    if (d == 54 && z == 0 || !neon && d == 32 && z == 22 && s < 0 || d == 11 && z == 55 && s > 0) {
                        if (neon) pavilion(x, z);
                        else orchard(x, z);
                    } else if (!neon && d == 54 && z == 55 && s < 0) {
                        mill(x, z);
                    } else if (future) {
                        int floors = 4 + seed % 10 + (d >= 54 || z == -77 ? 4 : 0);
                        if (neon) {
                            if (z == -55 && d == 32) floors = 25;
                            else if (z == -55 && d == 54) floors = 21;
                            else if (d >= 54 || z == -77) floors += 6 + seed % 7;
                            else if (z < 0) floors += 4;
                        }
                        new NeonTower(site, seed, floors).build();
                    } else {
                        new TownHouse(site, seed).build();
                    }
                }
            }
        }
        for (int s : new int[] {-1, 1}) {
            for (int z : new int[] {-66, -47, -31, -12, 11, 31, 46, 65}) {
                for (int d : new int[] {39, 48, 61, 70}) {
                    if (!neon && d == 61 && Math.abs(z) > 30) {
                        new Canopy(at(d * s, z, NONE)).gardenTree(city == Era.CONFLUENCE, 5);
                    } else lamp(d * s, z);
                }
            }
            for (int z : new int[] {-65, -11, 11, 48, 65}) {
                if (z == 11 && !neon) new Canopy(at(16 * s, z, NONE)).gardenTree(city == Era.CONFLUENCE, 6);
                else if (!neon || z != -65) lamp(17 * s, z);
            }
            festoon(-s * 28, 11);
            festoon(-s * 54, -12);
        }
    }

    private void plaza() {
        for (int x = -19; x <= 19; x++) {
            for (int z = -22; z <= 18; z++) {
                double r = Math.hypot(x, z);
                if (r > 18 && (z >= -14 || Math.abs(x) > 8)) continue;
                int a = Math.abs(x), b = Math.abs(z);
                boolean axis = a <= 1 || b <= 1;
                boolean diagonal = a == b;
                int n = pattern(x, 1, z) % 7;
                Block stone = neon ? n < 2 ? DEEPSLATE_TILES : POLISHED_BLACKSTONE
                        : n < 2    ? STONE_BRICKS
                                   : SMOOTH_STONE;
                if (r < 4.3 || Math.abs(r - 12) < 0.54 || Math.abs(r - 17) < 0.6)
                    stone = neon ? GRAY_CONCRETE : POLISHED_ANDESITE;
                if (Math.abs(r - 5.3) < 0.52 || Math.abs(r - 9.3) < 0.46 || Math.abs(r - 14) < 0.58) {
                    stone = neon ? PURPLE_CONCRETE : POLISHED_TUFF;
                }
                if (axis || diagonal && r <= 14) {
                    stone = neon ? CYAN_TERRACOTTA : SMOOTH_SANDSTONE;
                    if (a == 0 || b == 0 || diagonal) stone = city.trim;
                }
                if (axis && (a + b) % 5 == 0 && Math.min(a, b) == 0 || diagonal && a % 3 == 0 && r < 15)
                    stone = city.light;
                p(x, 0, z, stone);
                p(x, 1, z, AIR);
            }
        }
        for (Era.Gate gate : city.gates()) {
            Plot g = at(gate.x(), gate.z(),
                    gate.x() == 0          ? CLOCKWISE_180
                            : gate.x() > 0 ? CLOCKWISE_90
                                           : COUNTERCLOCKWISE_90);
            arch(g, gate.destination());
        }
        for (int s : new int[] {-1, 1}) {
            for (int side : new int[] {-1, 1}) {
                int x = s * 10, z = side * 10;
                deck(x, 1, z, 3, 2, 1, kerb);
                deck(x, 1, z, 2, 1, 0, neon ? CYAN_STAINED_GLASS : GRASS_BLOCK);
                if (neon) {
                    post(x, z, 2, 5, SEA_LANTERN);
                    deck(x, 4, z, 1, 1, 1, LIGHT_BLUE_STAINED_GLASS);
                    deck(x, 6, z, 1, 1, 1, QUARTZ_SLAB);
                } else {
                    for (int i = -2; i <= 2; i++) {
                        for (int j = -2; j <= 2; j++) {
                            if (Math.abs(i) + Math.abs(j) > 3) continue;
                            if (Math.abs(i) == 2 || Math.abs(j) == 2) leaf(x + i, 2, z + j, FLOWERING_AZALEA_LEAVES);
                            else p(x + i, 2, z + j, i * j == 0 ? ALLIUM : WHITE_TULIP);
                        }
                    }
                    post(x, z, 2, 4, STONE_BRICK_WALL);
                    p(x, 5, z, city.light);
                    p(x, 6, z, SPRUCE_SLAB);
                }
                lamp(5 * s, side * 7);
            }
            if (!neon) new Canopy(at(17 * s, -12, NONE)).gardenTree(city == Era.CONFLUENCE, 6);
            for (int x : new int[] {5, 6}) {
                for (int z = -19; z <= -11; z++) {
                    p(s * x, 0, z, x == 5 ? kerb : neon ? SEA_LANTERN : POLISHED_ANDESITE);
                }
            }
        }
    }

    private void arch(Plot g, Era to) {
        Block pillar = to == Era.PAST ? CUT_SANDSTONE
                : to == Era.HOME      ? WAXED_OXIDIZED_COPPER
                                      : POLISHED_BLACKSTONE_BRICKS;
        for (int s : new int[] {-1, 1}) {
            for (int z = -1; z <= 1; z++) {
                g.row(s > 0 ? 2 : -3, s > 0 ? 3 : -2, 1, z, kerb);
                g.stair(2 * s, 2, z, STONE_BRICK_STAIRS, z == 1 ? NORTH : SOUTH, false);
            }
            g.post(s * 2, 0, 1, 6, pillar);
            g.post(s * 3, 0, 2, 4, to.trim);
            g.p(s * 3, 5, 0, to.light);
            g.p(s * 3, 6, 0, DEEPSLATE_TILE_SLAB);
            g.p(s * 2, 3, 0, to.light);
            g.p(s * 2, 4, 1, CHISELED_POLISHED_BLACKSTONE);
            g.stair(s, 4, 0, POLISHED_BLACKSTONE_BRICK_STAIRS, s == 1 ? EAST : WEST, true);
            g.p(s, 5, 0, to.trim);
            g.p(s, 6, 0, pillar);
            g.stair(s, 7, 0, DEEPSLATE_TILE_STAIRS, s == 1 ? WEST : EAST, false);
            g.p(s * 2, 7, 0, POLISHED_BLACKSTONE_WALL);
            g.p(s * 2, 8, 0, END_ROD);
        }
        g.row(-1, 1, 0, 0, to.light);
        g.post(0, 0, 5, 7, pillar);
        g.p(0, 6, 1, to.light);
        g.p(0, 7, 1, to.trim);
        g.p(0, 8, 0, CHISELED_POLISHED_BLACKSTONE);
        g.p(0, 9, 0, to.light);
        g.p(0, 10, 0, LIGHTNING_ROD);
    }

    private void lamp(int x, int z) {
        p(x, 1, z, neon ? POLISHED_BLACKSTONE : STONE_BRICKS);
        post(x, z, 2, 4, neon ? POLISHED_BLACKSTONE_WALL : SPRUCE_FENCE);
        p(x, 5, z, neon ? SEA_LANTERN : OCHRE_FROGLIGHT);
        p(x, 6, z, neon ? QUARTZ_SLAB : DARK_OAK_SLAB);
        if (!neon) {
            shutter(x, 5, z + 1, SPRUCE_TRAPDOOR, SOUTH);
            shutter(x, 5, z - 1, SPRUCE_TRAPDOOR, NORTH);
        }
    }

    private void festoon(int x, int z) {
        for (int s : new int[] {-1, 1}) {
            post(x + s * 9, z, 1, 9, neon ? BLACK_CONCRETE : DARK_OAK_LOG);
            p(x + s * 9, 10, z, city.light);
        }
        for (int i = -9; i <= 9; i++) {
            int y = 6 + i * i / 24;
            p(x + i, y, z, neon ? CYAN_STAINED_GLASS : DARK_OAK_FENCE);
            int neighborHeight = 6 + (Math.abs(i) + 1) * (Math.abs(i) + 1) / 24;
            if (Math.abs(i) < 9 && neighborHeight > y) p(x + i, y + 1, z, neon ? CYAN_STAINED_GLASS : DARK_OAK_FENCE);
            if (i % 3 == 0) pendant(x + i, y - 1, z, 0, neon);
            else if (i % 3 == 1) p(x + i, y - 1, z, neon ? MAGENTA_CONCRETE : RED_WOOL);
        }
    }

    private void canals() {
        for (int sign : new int[] {-1, 1}) {
            int z = sign * 40;
            for (int x = -89; x <= 89; x++) {
                if (sign == -1 && Math.abs(x) < 24) continue;
                for (int edge : new int[] {35, 44}) {
                    int bank = edge * sign;
                    p(x, 0, bank, kerb);
                    if (x % 11 == 0) {
                        p(x, 1, bank, AIR);
                        post(x, (edge == 35 ? 36 : 43) * sign, -2, -1, kerb);
                    } else if (x % 6 == 0) {
                        post(x, bank, -3, 1, neon ? GRAY_CONCRETE : SPRUCE_LOG);
                        p(x, 2, bank, neon ? END_ROD : LANTERN);
                    } else if (x % 6 != 1 && x % 6 != -1) {
                        p(x, 1, bank, neon ? LIGHT_BLUE_STAINED_GLASS : STONE_BRICK_SLAB);
                    }
                }
            }
            for (int x : new int[] {-65, -43, 0, 43, 65}) {
                if (sign < 0 && x == 0) continue;
                for (int k = 34; k <= 45; k++) {
                    int j = k * sign;
                    row(x - 3, x + 3, 0, j, neon ? POLISHED_BLACKSTONE : SPRUCE_PLANKS);
                    row(x - 2, x + 2, 1, j, AIR);
                    row(x - 2, x + 2, 2, j, AIR);
                    for (int side : new int[] {-1, 1}) {
                        int edge = x + side * 3;
                        p(edge, -1, j, kerb);
                        p(edge, 1, j, neon ? CYAN_STAINED_GLASS : STONE_BRICK_SLAB);
                        if (k <= 36 || k >= 43) post(edge, j, -3, 0, kerb);
                        if (k == 35 || k == 44) {
                            post(edge, j, 1, 2, kerb);
                            p(edge, 3, j, neon ? SEA_LANTERN : LANTERN);
                        }
                    }
                }
            }
            if (city != Era.PAST) {
                for (int s : new int[] {-1, 1}) {
                    if (s < 0 && !neon) continue;
                    int x = 43 * s;
                    for (int k = 20; k <= 58; k++) {
                        int j = k * sign;
                        row(x - 2, x + 2, 8, j, BLUE_STAINED_GLASS);
                        row(x - 2, x + 2, 7, j, POLISHED_BLACKSTONE);
                        if (k == 20 || k == 58) row(x - 1, x + 1, 9, j, CYAN_STAINED_GLASS);
                        for (int side : new int[] {-2, 2}) {
                            p(x + side, 8, j, SEA_LANTERN);
                            p(x + side, 9, j, CYAN_STAINED_GLASS);
                            if (k % 8 == 0) {
                                post(x + side, j, 10, 13, SMOOTH_QUARTZ);
                                row(x - 1, x + 1, 13, j, SEA_LANTERN);
                            }
                        }
                    }
                    for (int side : new int[] {-1, 1}) {
                        int xs = x + side * 3;
                        for (int k : new int[] {22, 55}) {
                            int zz = k * sign;
                            post(xs, zz, 1, 8, POLISHED_BLACKSTONE);
                            post(xs, zz, 12, 16, POLISHED_BLACKSTONE);
                            p(xs, 12, zz - 1, POLISHED_BLACKSTONE);
                            p(xs, 12, zz + 1, POLISHED_BLACKSTONE);
                            post(xs, zz, 17, 19, END_ROD);
                            // Platforms meet the towers' public floors and leave their ladders intact.
                            int near = side < 0 ? x - 7 : x + 7;
                            int lo = Math.min(xs, near), hi = Math.max(xs, near);
                            fill(lo, 8, zz - 2, hi, 8, zz + 2, POLISHED_BLACKSTONE);
                            fill(lo, 9, zz - 1, hi, 11, zz + 1, AIR);
                            row(lo, hi, 9, zz - 2, LIGHT_BLUE_STAINED_GLASS);
                            row(lo, hi, 9, zz + 2, LIGHT_BLUE_STAINED_GLASS);
                            for (int j : new int[] {-2, 2}) {
                                post(xs, zz + j, 9, 12, SMOOTH_QUARTZ);
                                p(xs, 10, zz + j, SEA_LANTERN);
                            }
                            fill(x + side * 2, 9, zz - 1, x + side * 2, 11, zz + 1, AIR);
                        }
                        for (int k = 23; k < 55; k++) {
                            int h = 11 + (int) Math.round((k - 39) * (k - 39) / 42.0);
                            p(xs, h, sign * k, QUARTZ_BLOCK);
                            if (k % 4 == 0) post(xs, sign * k, 8, h - 1, CYAN_STAINED_GLASS);
                        }
                    }
                }
            }
            for (int i : new int[] {-76, -54, 32, 54, 76}) {
                row(i - 4, i + 4, -1, z, neon ? BLUE_STAINED_GLASS : SPRUCE_PLANKS);
                for (int j : new int[] {-2, 2}) {
                    row(i - 4, i + 4, -1, z + j, neon ? GRAY_CONCRETE : DARK_OAK_PLANKS);
                }
                fill(i - 4, -1, z - 1, i + 4, -1, z + 1, neon ? GRAY_CONCRETE : SPRUCE_PLANKS);
                p(i, 0, z, city.light);
                p(i + 1, 0, z, neon ? BLACK_CONCRETE : BARREL);
            }
        }
    }

    private void market() {
        deck(0, 0, 25, 8, 4, 0, kerb);
        deck(0, 1, 25, 5, 3, 1, neon ? QUARTZ_SLAB : STONE_BRICKS);
        deck(0, 1, 25, 4, 2, 0, neon ? BLUE_STAINED_GLASS : WATER);
        if (neon) {
            // Leave the sightline from the south bridge to the dial clear.
            for (int i = -3; i <= 3; i++) {
                int r = 3 - Math.abs(i);
                deck(0, 6 + i, 25, r, r / 2, 1, i % 2 == 0 ? PEARLESCENT_FROGLIGHT : MAGENTA_STAINED_GLASS);
            }
            deck(0, 2, 25, 3, 1, 1, CYAN_STAINED_GLASS);
            p(0, 2, 25, SEA_LANTERN);
        } else {
            post(0, 25, 1, 6, CHISELED_STONE_BRICKS);
            deck(0, 4, 25, 2, 1, 0, STONE_BRICK_SLAB);
            deck(0, 5, 25, 1, 1, 1, PRISMARINE_BRICK_SLAB);
            p(0, 7, 25, city.light);
            p(0, 8, 25, STONE_BRICK_WALL);
            for (int j : new int[] {-1, 1}) {
                for (int s : new int[] {-1, 1}) {
                    post(j * 3, 25 + s * 3, 1, 2, STONE_BRICKS);
                    p(j * 3, 3, 25 + s * 3, LANTERN);
                }
            }
        }
        for (int s : new int[] {-1, 1}) {
            for (int k = 0; k <= 1; k++) {
                Plot stall = at(s * 11, 21 + k * 8, s > 0 ? CLOCKWISE_90 : COUNTERCLOCKWISE_90);
                Block cloth = neon ? (k == 0 ? CYAN_CONCRETE : PURPLE_CONCRETE)
                        : s == 1   ? (k == 0 ? BLUE_WOOL : GREEN_WOOL)
                                   : (k == 0 ? RED_WOOL : ORANGE_WOOL);
                for (int a : new int[] {-2, 2}) {
                    stall.post(a, 2, 1, 3, neon ? BLACK_CONCRETE : SPRUCE_FENCE);
                    stall.post(a, -2, 1, 3, neon ? BLACK_CONCRETE : SPRUCE_FENCE);
                }
                for (int j = -3; j <= 3; j++) {
                    Block fabric = j % 2 != 0 ? cloth : neon ? SEA_LANTERN : WHITE_WOOL;
                    stall.line(j, 5, -1, j, 5, 1, fabric);
                    stall.p(j, 4, 2, fabric);
                    stall.p(j, 4, -2, fabric);
                    if (j % 2 == 0) stall.p(j, 3, 3, fabric);
                }
                stall.row(-2, 2, 1, 1, neon ? GRAY_CONCRETE : SPRUCE_PLANKS);
                stall.p(0, 2, 1, neon ? PEARLESCENT_FROGLIGHT : k == 0 ? MELON : PUMPKIN);
                stall.p(1, 2, 1, neon ? PURPLE_STAINED_GLASS : POTTED_POPPY);
                stall.p(-1, 2, 1, LANTERN);
                stall.row(-2, 2, 1, -2, neon ? QUARTZ_BLOCK : BARREL);
            }
        }
    }

    private void orchard(int x, int z) {
        for (int s : new int[] {-1, 1}) {
            new Canopy(at(x + 4 * s, z - 5, NONE)).gardenTree(city == Era.CONFLUENCE, 6);
            for (int i = 1; i <= 7; i++) {
                for (int j = 0; j <= 6; j++) {
                    int u = x + s * i;
                    if (i == 4) {
                        p(u, 0, z + j, WATER);
                        p(u, 1, z + j, AIR);
                    } else {
                        p(u, 0, z + j, FARMLAND.defaultBlockState().setValue(BlockStateProperties.MOISTURE, 7));
                        p(u, 1, z + j,
                                (i == 1 ? CARROTS : WHEAT).defaultBlockState().setValue(BlockStateProperties.AGE_7, 7));
                    }
                }
            }
            row(x - 7, x + 7, 1, z + 7, OAK_SLAB);
            p(x + s * 7, 2, z + 7, HAY_BLOCK);
            p(x + s * 6, 1, z + 8, HAY_BLOCK);
        }
    }

    private void pavilion(int x, int z) {
        deck(x, 0, z, 8, 4, 0, POLISHED_BLACKSTONE);
        for (int i = 0; i < 6; i++) {
            deck(x, 6 + i, z, 8 - i, Math.max(0, 4 - i), 1, i % 2 == 0 ? SEA_LANTERN : CYAN_STAINED_GLASS);
        }
        for (int i : new int[] {-4, 4}) {
            for (int j : new int[] {-4, 4}) post(x + i, z + j, 1, 7, SMOOTH_QUARTZ);
        }
        new Canopy(at(x, z, NONE)).gardenTree(true, 8);
    }

    private void mill(int x, int z) {
        for (int y = 1; y <= 20; y++) {
            int r = y < 7 ? 6 : y < 12 ? 5 : 4;
            deck(x, y, z, r, 2, 1, y % 5 == 0 ? DARK_OAK_LOG : y < 7 ? STONE_BRICKS : CALCITE);
            if (y % 5 == 0) deck(x, y, z, r, 2, 0, SPRUCE_PLANKS);
            for (int s : new int[] {-1, 1}) {
                p(x + r * s, y, z, y % 5 == 2 || y % 5 == 3 ? OCHRE_FROGLIGHT : DARK_OAK_WOOD);
                p(x + 2 * s, y, z - r, DARK_OAK_LOG);
            }
        }
        fill(x - 1, 1, z - 6, x + 1, 3, z - 6, AIR);
        ladder(x - 2, z - 2, 1, 20, DARK_OAK_LOG);
        for (int i = 0; i <= 7; i++)
            deck(x, 21 + i, z, Math.max(0, 6 - i), i < 4 ? 2 : 0, 1, i % 3 == 0 ? DARK_OAK_PLANKS : BRICKS);
        line(x, 15, z - 4, x, 15, z - 8, DARK_OAK_LOG);
        for (int s : new int[] {-1, 1}) {
            for (int k = 1; k <= 9; k++) {
                int d = s * k;
                if (k > 2) {
                    row(x + d - 1, x + d + 1, 15 + d + s, z - 8, WHITE_WOOL);
                    row(x - d - 1, x - d + 1, 15 + d - s, z - 8, WHITE_WOOL);
                }
                p(x + d, 15 + d, z - 8, SPRUCE_LOG);
                p(x - d, 15 + d, z - 8, SPRUCE_LOG);
            }
        }
        p(x, 15, z - 9, OCHRE_FROGLIGHT);
    }

    private void lighthouse(int x, int z) {
        int h = neon ? 41 : 22;
        for (int y = 0; y <= h; y++) {
            int r = y < 6 ? 6 : y < 13 ? 5 : 4;
            Block shell = neon ? POLISHED_BLACKSTONE : y < 8 ? stone(x, y, z) : y % 8 < 3 ? RED_TERRACOTTA : CALCITE;
            deck(x, y, z, r, 2, 1, shell);
            if (y % 7 == 0) deck(x, y, z, r + 1, 3, 1, neon ? SEA_LANTERN : DEEPSLATE_TILES);
        }
        deck(x, h + 1, z, 6, 3, 0, kerb);
        deck(x, h + 2, z, 6, 3, 1, neon ? CYAN_STAINED_GLASS : STONE_BRICK_WALL);
        for (int i = 2; i <= 6; i++) {
            deck(x, h + i, z, 3, 2, 1, neon ? BLUE_STAINED_GLASS : YELLOW_STAINED_GLASS);
            deck(x, h + i, z, 1, 1, 0, city.light);
        }
        for (int k = 0; k <= 5; k++)
            deck(x, h + 7 + k, z, 5 - k, k <= 3 ? 1 : 0, 1, neon ? CYAN_CONCRETE : DARK_PRISMARINE);
        post(x, z, h + 13, h + 15, LIGHTNING_ROD);
        int dir = z > 0 ? -1 : 1;
        fill(x - 1, 1, z + dir * 6, x + 1, 3, z + dir * 6, AIR);
        ladder(x + 2, z - 1, 1, h + 1, SPRUCE_PLANKS);
    }

    private void ship(int x, int z, int sign) {
        for (int i = -14; i <= 14; i++) {
            int w = Math.min(4, (15 - Math.abs(i)) / 2);
            int h = Math.abs(i) > 10 ? 2 : 0;
            for (int k = -w; k <= w; k++) {
                post(x + k, z + i, -2, h, Math.abs(k) == w ? DARK_OAK_PLANKS : SPRUCE_PLANKS);
                if (Math.abs(k) == w) p(x + k, h + 1, z + i, DARK_OAK_FENCE);
            }
        }
        for (int mast : new int[] {-6, 5}) {
            int h = mast < 0 ? 19 : 15;
            post(x, z + mast, 1, h, SPRUCE_LOG);
            row(x - 7, x + 7, h - 2, z + mast, DARK_OAK_LOG);
            for (int i = -6; i <= 6; i++) {
                for (int j = 0; j < 10; j++) {
                    int billow = (int) Math.round(2 * Math.sin(j * Math.PI / 9));
                    p(x + i, h - 3 - j, z + mast + sign * billow,
                            Math.abs(i) == 5 || Math.abs(i) <= 1 && j > 1 && j < 6 ? RED_WOOL : WHITE_WOOL);
                }
            }
            row(x + 1, x + 4, h, z + mast, RED_WOOL);
        }
        for (int i : new int[] {-3, 3}) {
            line(x + i, 1, z - 10, x, 17, z - 6, SPRUCE_FENCE);
            line(x + i, 1, z + 10, x, 13, z + 5, SPRUCE_FENCE);
            p(x + i, 1, z, BARREL);
            p(x + i, 2, z, LANTERN);
        }
        int shore = 89 * Integer.signum(x);
        fill(Math.min(x, shore), -1, z - 2, Math.max(x, shore), 0, z + 2, SPRUCE_PLANKS);
        fill(Math.min(x, shore), 1, z - 1, Math.max(x, shore), 4, z + 1, AIR);
        if (city == Era.PAST) {
            fill(Math.min(x, shore), 5, z - 1, Math.max(x, shore), 5, z + 1, STONE_BRICKS);
            for (int side : new int[] {-1, 1}) {
                post(shore, z + side * 2, 1, 5, POLISHED_TUFF);
                p(shore - Integer.signum(x), 2, z + side * 2, CHISELED_STONE_BRICKS);
                p(shore - Integer.signum(x), 3, z + side * 2, LANTERN);
            }
        }
    }
}
