package com.jamesyusuke.pccrusher.time;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.util.FakePlayer;

final class TimeClerk extends PathfinderMob {
    TimeClerk(EntityType<? extends TimeClerk> type, Level level) {
        super(type, level);
        setPersistenceRequired();
        restrictTo(Era.PLAZA, 20);
    }

    static AttributeSupplier.Builder attributes() {
        return createMobAttributes().add(Attributes.MAX_HEALTH, 16).add(Attributes.MOVEMENT_SPEED, .24);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(1, new PanicGoal(this, 1.36));
        goalSelector.addGoal(2, new RandomStrollGoal(this, .8, 55));
        goalSelector.addGoal(3, new LookAtPlayerGoal(this, Player.class, 7));
        goalSelector.addGoal(4, new RandomLookAroundGoal(this));
    }

    @Override
    public void die(DamageSource source) {
        var killer = source.getEntity() instanceof ServerPlayer p ? p : getKillCredit();
        super.die(source);
        if (dead && level().dimension() == Era.BUREAU.key && killer instanceof ServerPlayer player
                && player.level() == level() && !(player instanceof FakePlayer)) {
            // Transfer the killer on the next server tick, outside damage handling.
            player.getPersistentData().putBoolean(Chronology.SUMMONS, true);
        }
    }
}
