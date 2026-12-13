package com.jamesyusuke.pccrusher.time;

import static net.minecraft.world.level.block.Blocks.*;

import net.minecraft.world.level.block.Block;

/** Branches fork in three dimensions. Leaf clouds use a coordinate hash, so chunk seams match. */
final class Canopy extends Plot {
    Canopy(Plot site) {
        super(site);
    }

    void ancient() {
        for (int y = 1; y <= 35; y++) {
            int x = (int) Math.round(2.3 * Math.sin(y * 0.22));
            int r = y < 5 ? 5 - y / 2 : y < 21 ? 3 : y < 30 ? 2 : 1;
            deck(x, y, -2, r, 1, 0, CHERRY_LOG);
            if (y < 19) {
                p(x + 1, y, -2 + r, y % 4 == 0 ? SEA_LANTERN : WARPED_STEM);
                p(x - 2, y, -2 + r, STRIPPED_CHERRY_LOG);
            }
        }
        for (int arm = 0; arm < 14; arm++) {
            double angle = arm * 2.4;
            int length = arm < 8 ? 18 : 11;
            int x = (int) (length * Math.cos(angle));
            int z = (int) (length * Math.sin(angle)) - 3;
            int y = 27 + arm + (arm % 2) * 3;
            limb(0, y - 13, -2, x / 2, y - 8, z / 2, 2);
            limb(x / 2, y - 8, z / 2, x, y, z, 1);
            limb(x / 2, y - 8, z / 2, x - z / 4, y - 4, z + x / 4, 1);
            crown(x, y, z, 7, 4, CHERRY_LEAVES);
            crown(x - z / 4, y - 3, z + x / 4, 5, 3, CHERRY_LEAVES);
            if (arm % 2 == 0) {
                int drop = 5 + arm % 4;
                pendant(x, y - drop, z + 2, drop - 2, false);
                p(x, y - 1, z + 2, CHERRY_LOG);
            }
            int rx = (int) (Math.cos(angle) * 11);
            int rz = (int) (Math.sin(angle) * 9) - 3;
            limb(0, 6, -2, rx / 2, 2, rz / 2, 1);
            limb(rx / 2, 2, rz / 2, rx, 1, rz, 0);
        }
        crown(0, 44, -3, 8, 5, CHERRY_LEAVES);
    }

    private void limb(int x, int y, int z, int u, int v, int w, int r) {
        int steps = Math.abs(u - x) + Math.abs(v - y) + Math.abs(w - z);
        for (int i = 0; i <= steps; i++) {
            float f = i / (float) Math.max(1, steps);
            deck(Math.round(x + (u - x) * f), Math.round(y + (v - y) * f), Math.round(z + (w - z) * f), r, r / 2, 0,
                    CHERRY_LOG);
        }
    }

    void gardenTree(boolean pink, int height) {
        gardenTree(pink, height, 0);
    }

    void gardenTree(boolean pink, int height, int floor) {
        height += floor;
        Block log = pink ? CHERRY_LOG : OAK_LOG;
        Block leaf = pink ? CHERRY_LEAVES : OAK_LEAVES;
        post(0, 0, floor + 1, height, log);
        for (int i = 0; i < 4; i++) {
            int x = (i % 2 == 0 ? 2 : -2), z = (i < 2 ? 1 : -1);
            line(0, height - 3, 0, x, height - 1, z, log);
            crown(x, height + i % 2, z, 2, 2, leaf);
        }
        crown(0, height + 2, 0, 3, 2, leaf);
    }

    private void crown(int x, int y, int z, int radius, int depth, Block leaves) {
        for (int i = -radius; i <= radius; i++) {
            for (int j = -radius; j <= radius; j++) {
                for (int k = -depth; k <= depth; k++) {
                    int hash = pattern(x + i, y + k, z + j);
                    double distance = (i * i + j * j) / (double) (radius * radius) + k * k / (double) (depth * depth);
                    if (distance < 0.84 + (hash % 17) * 0.024 && distance > 0.05) {
                        leaf(x + i, y + k, z + j, distance > 0.66 && hash % 19 == 0 ? FLOWERING_AZALEA_LEAVES : leaves);
                        if (radius >= 5 && k <= -2 && hash % 53 == 0) {
                            for (int t = 1; t <= 1 + hash % 4; t++) leaf(x + i, y + k - t, z + j, leaves);
                        }
                    }
                }
            }
        }
    }
}
