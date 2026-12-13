package com.jamesyusuke.pccrusher.time;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.storage.LevelResource;
import net.neoforged.neoforge.event.level.LevelEvent;

/** Never regenerate a visited plaza. Old ports keep their gates and get a new district to the east. */
final class CitySite extends SavedData {
    private static final int EAST = 1024;
    private static final Factory<CitySite> FACTORY = new Factory<>(CitySite::new, (tag, registries) -> {
        CitySite site = new CitySite();
        if (tag.contains("center_x")) {
            site.offset = tag.getInt("center_x");
            site.previous = tag.contains("previous_x") ? tag.getInt("previous_x") : 0;
            site.hasPortal = tag.getBoolean("red_gate");
            site.preStarport = !tag.getBoolean("starport");
        } else {
            // V1 and V2 already have saved ocean chunks. Reserve a new landfall beyond them.
            site.oldCenter = tag.getBoolean("east") ? EAST : 0;
        }
        return site;
    });
    private static final Map<ServerLevel, CitySite> SITES = Collections.synchronizedMap(new WeakHashMap<>());
    private volatile int offset = -1;
    private int oldCenter = -1;
    private int previous;
    private boolean preStarport;
    private boolean hasPortal;

    static void prepareGate(ServerLevel level, int center) {
        CitySite site = SITES.get(level);
        if (site == null || site.hasPortal || center != offset(level)) return;
        Chronology.buildGate(level, Era.PLAZA.offset(center, 0, -10));
        site.hasPortal = true;
        site.setDirty();
    }

    static void load(LevelEvent.Load event) {
        if (event.getLevel() instanceof ServerLevel level && Era.city(level.dimension()) != null) {
            CitySite site = level.getDataStorage().computeIfAbsent(FACTORY, "pc_crusher_city_site");
            if (site.oldCenter >= 0) site.moveEast(level, site.oldCenter);
            if (site.preStarport && level.dimension() == Era.FUTURE.key) site.moveEast(level, site.offset);
            SITES.put(level, site);
        }
    }

    private void moveEast(ServerLevel level, int previous) {
        // A harbour straddles four 512-block regions. Skip regions players have already explored
        // so the new gates and bridges do not land in the middle of pre-generated ocean chunks.
        Path world = level.getServer().getWorldPath(LevelResource.ROOT);
        Path regions = DimensionType.getStorageFolder(level.dimension(), world).resolve("region");
        int x = previous + EAST;
        while (occupied(regions, x / 512 - 1) || occupied(regions, x / 512)) x += EAST;
        offset = x;
        this.previous = previous;
        hasPortal = false;
        preStarport = false;
        oldCenter = -1;
        setDirty();
    }

    private boolean occupied(Path regions, int x) {
        return Files.exists(regions.resolve("r." + x + ".0.mca"))
                || Files.exists(regions.resolve("r." + x + ".-1.mca"));
    }

    // Only the server thread resolves existing chunks. Worldgen workers only read the offset.
    static BlockPos arrival(ServerLevel level) {
        CitySite site = SITES.get(level);
        if (site.offset < 0) {
            BlockPos foundation = Era.PLAZA.below(7);
            level.getChunkAt(foundation);
            var base = level.getBlockState(foundation);
            boolean legacy = base.is(Blocks.STONE_BRICKS) || base.is(Blocks.POLISHED_DEEPSLATE)
                    || base.is(Blocks.CHISELED_TUFF_BRICKS)
                    || (level.dimension() == Era.FUTURE.key && base.is(Blocks.POLISHED_TUFF));
            if (legacy) {
                site.moveEast(level, 0);
            } else {
                site.offset = 0;
                site.setDirty();
            }
        }
        return Era.PLAZA.offset(site.offset, 0, 0);
    }

    static int offset(ServerLevel level) {
        CitySite site = SITES.get(level);
        return site == null ? 0 : Math.max(0, site.offset);
    }

    static int nearestPlaza(ServerLevel level, int x) {
        CitySite site = SITES.get(level);
        if (site == null || site.offset <= 0) return 0;
        int center = site.offset;
        // The gates in earlier harbours keep working after migration.
        if (x > center - EAST / 2) return center;
        if (Math.abs(x - site.previous) < EAST / 2) return site.previous;
        return x < EAST / 2 || center <= EAST ? 0 : EAST;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putInt("center_x", offset);
        tag.putInt("previous_x", previous);
        tag.putBoolean("red_gate", hasPortal);
        tag.putBoolean("starport", true);
        return tag;
    }
}
