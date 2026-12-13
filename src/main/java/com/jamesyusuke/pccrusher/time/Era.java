package com.jamesyusuke.pccrusher.time;

import com.jamesyusuke.pccrusher.ExampleMod;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

enum Era {
    PAST("past", Blocks.YELLOW_TERRACOTTA, Blocks.OCHRE_FROGLIGHT),
    FUTURE("future", Blocks.MAGENTA_CONCRETE, Blocks.PEARLESCENT_FROGLIGHT),
    CONFLUENCE("confluence", Blocks.CYAN_CONCRETE, Blocks.SEA_LANTERN),
    BUREAU("bureau", Blocks.WAXED_CUT_COPPER, Blocks.OCHRE_FROGLIGHT),
    ZERO_HOUR("zero_hour", Blocks.RED_CONCRETE, Blocks.PEARLESCENT_FROGLIGHT),
    HOME("home", Blocks.WAXED_OXIDIZED_COPPER, Blocks.VERDANT_FROGLIGHT);

    static final int FLOOR = 64;
    static final BlockPos PLAZA = new BlockPos(0, FLOOR + 1, 0);
    private static final List<Gate> PAST_GATES = gatesTo(CONFLUENCE, FUTURE);
    private static final List<Gate> FUTURE_GATES = gatesTo(PAST, CONFLUENCE);
    private static final List<Gate> CONFLUENCE_GATES = gatesTo(PAST, FUTURE);

    final ResourceKey<Level> key;
    final Block trim;
    final Block light;
    private final String translation;

    Era(String id, Block trim, Block light) {
        this.key = id.equals("home") ? Level.OVERWORLD
                : ResourceKey.create(Registries.DIMENSION, ResourceLocation.fromNamespaceAndPath(ExampleMod.MODID, id));
        this.trim = trim;
        this.light = light;
        this.translation = "pc_crusher.time." + id;
    }

    Component title() {
        return Component.translatable(translation);
    }

    static Era city(ResourceKey<Level> key) {
        if (key == PAST.key) return PAST;
        if (key == FUTURE.key) return FUTURE;
        return key == CONFLUENCE.key ? CONFLUENCE : null;
    }

    static Era at(ResourceKey<Level> key) {
        if (key == BUREAU.key) return BUREAU;
        if (key == ZERO_HOUR.key) return ZERO_HOUR;
        return city(key);
    }

    // The arches and the trigger volumes share the same coordinates.
    List<Gate> gates() {
        return switch (this) {
            case PAST -> PAST_GATES;
            case FUTURE -> FUTURE_GATES;
            case CONFLUENCE -> CONFLUENCE_GATES;
            case HOME, BUREAU, ZERO_HOUR -> List.of();
        };
    }

    private static List<Gate> gatesTo(Era west, Era east) {
        return List.of(new Gate(-10, 0, west), new Gate(10, 0, east), new Gate(0, 10, HOME));
    }

    record Gate(int x, int z, Era destination) {
        BlockPos center() {
            return PLAZA.offset(x, 0, z);
        }

        boolean contains(BlockPos pos) {
            return pos.getY() == PLAZA.getY() && Math.abs(pos.getX() - x) <= (x == 0 ? 1 : 0)
                    && Math.abs(pos.getZ() - z) <= (z == 0 ? 1 : 0);
        }
    }
}
