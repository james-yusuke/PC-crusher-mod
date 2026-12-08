package com.jamesyusuke.pccrusher.island;

import com.jamesyusuke.pccrusher.ExampleMod;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

public enum StageEnemyKind {
    COPPER_SENTRY("copper_sentry", 12, 2, 0.22, 1, 0.78F, 1.45F),
    MAZE_CRAWLER("maze_crawler", 14, 3, 0.31, 0, 0.94F, 0.84F),
    SUN_GUARD("sun_guard", 19, 4, 0.24, 3, 0.80F, 1.75F),
    ICE_SHARD("ice_shard", 21, 4, 0.23, 2, 0.92F, 1.40F),
    RIME_LANCER("rime_lancer", 24, 5, 0.30, 2, 0.74F, 1.72F),
    EMBER_WORKER("ember_worker", 29, 6, 0.25, 4, 0.94F, 1.58F),
    ECLIPSE_PAGE("eclipse_page", 34, 7, 0.28, 5, 0.85F, 1.83F);

    static final List<StageEnemyKind> KINDS = List.of(values());

    public final String id;
    public final float height;
    final float health;
    final float damage;
    final double speed;
    final int armor;
    final float width;

    StageEnemyKind(String id, float health, float damage, double speed, int armor, float width, float height) {
        this.id = id;
        this.health = health;
        this.damage = damage;
        this.speed = speed;
        this.armor = armor;
        this.width = width;
        this.height = height;
    }

    public ResourceLocation resource(String prefix, String suffix) {
        return ResourceLocation.fromNamespaceAndPath(ExampleMod.MODID, prefix + id + suffix);
    }

    Component displayName() {
        return Component.translatable("entity.pc_crusher." + id);
    }
}
