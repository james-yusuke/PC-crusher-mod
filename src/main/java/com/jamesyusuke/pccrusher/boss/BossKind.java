package com.jamesyusuke.pccrusher.boss;

import com.jamesyusuke.pccrusher.ExampleMod;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.BossEvent.BossBarColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

public enum BossKind {
    BULWARK("bulwark", 50, 4, 0.21, 0, 1.45F, 1.30F, 8, Items.IRON_INGOT, 4, BossBarColor.YELLOW,
            BossMovement.SHIELD_RUSH, BossAttack.SHIELD_WAVE, BossAttack.SWING),
    STALKER("stalker", 82, 5, 0.27, 2, 1.67F, 1.25F, 13, Items.IRON_INGOT, 6, BossBarColor.PURPLE,
            BossMovement.FEINT, BossAttack.TRIPLE_CUT, BossAttack.CLEAVE, BossAttack.SWING),
    SUNKEEPER("sunkeeper", 118, 7, 0.24, 3, 1.85F, 1.50F, 18, Items.GOLD_INGOT, 6, BossBarColor.YELLOW,
            BossMovement.SUN_BLINK, BossAttack.SUNBURST, BossAttack.SUN, BossAttack.SWING),
    GLACIER("glacier", 156, 8, 0.23, 5, 2.12F, 1.90F, 24, Items.DIAMOND, 2, BossBarColor.BLUE,
            BossMovement.LEAP, BossAttack.ICE_RIFT, BossAttack.FROST, BossAttack.SWING),
    WINTERBLADE("winterblade", 184, 9, 0.28, 5, 2.02F, 1.45F, 28, Items.DIAMOND, 2, BossBarColor.WHITE,
            BossMovement.ICE_SLIDE, BossAttack.WINTER_WALTZ, BossAttack.CROSS, BossAttack.CLEAVE, BossAttack.SWING),
    FORGE_WARDEN("forge_warden", 252, 11, 0.26, 7, 2.34F, 2.05F, 40, Items.DIAMOND, 3, BossBarColor.RED,
            BossMovement.JET_STEP, BossAttack.ERUPTION, BossAttack.FORGE, BossAttack.CLEAVE, BossAttack.SWING),
    ECLIPSE_KING("eclipse_king", 346, 13, 0.29, 9, 2.70F, 2.15F, 65, Items.NETHERITE_SCRAP, 2, BossBarColor.PURPLE,
            BossMovement.SHADOW_WARP, BossAttack.VOID_STAR, BossAttack.ECLIPSE, BossAttack.CROSS, BossAttack.SUN);

    static final List<BossKind> ORDER = List.of(values());

    public final String id;
    public final SoundEvent music;
    public final float scale;
    final float width;
    final float health;
    final float damage;
    final double speed;
    final int armor;
    final int experience;
    final Item loot;
    final int lootCount;
    final BossBarColor barColor;
    final BossMovement movement;
    private final BossAttack[] attacks;

    BossKind(String id, float health, float damage, double speed, int armor, float scale, float width, int experience,
            Item loot, int lootCount, BossBarColor barColor, BossMovement movement, BossAttack... attacks) {
        this.id = id;
        this.music = SoundEvent.createVariableRangeEvent(resource("music.boss.", ""));
        this.health = health;
        this.damage = damage;
        this.speed = speed;
        this.armor = armor;
        this.scale = scale;
        this.width = width;
        this.experience = experience;
        this.loot = loot;
        this.lootCount = lootCount;
        this.barColor = barColor;
        this.movement = movement;
        this.attacks = attacks;
    }

    public ResourceLocation resource(String prefix, String suffix) {
        return ResourceLocation.fromNamespaceAndPath(ExampleMod.MODID, prefix + id + suffix);
    }

    public Component displayName() {
        return Component.translatable("entity.pc_crusher." + id);
    }

    BossAttack attack(int count) {
        return attacks[count % attacks.length];
    }
}
