package com.jamesyusuke.pccrusher.time;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

final class TimeCityFeature extends Feature<NoneFeatureConfiguration> {
    private final Map<Era, CityPlan> harbours = new ConcurrentHashMap<>();

    TimeCityFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        var level = context.level();
        Era era = Era.at(level.getLevel().dimension());
        if (era == null) return false;

        ChunkPos source = new ChunkPos(context.origin());
        if (era == Era.BUREAU || era == Era.ZERO_HOUR) {
            if (Math.abs(source.x) > 5 || Math.abs(source.z) > 5) return false;
            harbours.computeIfAbsent(era, ChronoHall::plan).place(level, source, source);
            return true;
        }
        ChunkPos chunk = new ChunkPos(source.x - (CitySite.offset(level.getLevel()) >> 4), source.z);
        Countryside.generate(level, era, chunk, source);
        if (chunk.x >= -7 && chunk.x <= 6 && chunk.z >= -7 && chunk.z <= 6) {
            harbours.computeIfAbsent(era, Harbour::plan).place(level, chunk, source);
        }
        return true;
    }
}
