package com.jamesyusuke.pccrusher.island;

import com.jamesyusuke.pccrusher.ExampleMod;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.MoveTowardsRestrictionGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class StageEnemy extends Monster {
    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, ExampleMod.MODID);
    public static final DeferredHolder<EntityType<?>, EntityType<StageEnemy>> TYPE = ENTITIES.register("stage_enemy", id ->
            EntityType.Builder.of(StageEnemy::new, MobCategory.MONSTER).sized(0.78F, 1.45F)
                    .clientTrackingRange(7).noSave().build(id.toString()));
    private static final EntityDataAccessor<Integer> KIND = SynchedEntityData.defineId(StageEnemy.class, EntityDataSerializers.INT);

    public StageEnemy(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        xpReward = 3;
    }

    static void register(IEventBus bus) {
        ENTITIES.register(bus);
        bus.addListener(StageEnemy::registerAttributes);
    }

    private static void registerAttributes(EntityAttributeCreationEvent event) {
        AttributeSupplier.Builder attributes = createMonsterAttributes().add(Attributes.MAX_HEALTH, 12)
                .add(Attributes.ATTACK_DAMAGE, 2).add(Attributes.MOVEMENT_SPEED, 0.22)
                .add(Attributes.ARMOR, 1).add(Attributes.FOLLOW_RANGE, 18);
        event.put(TYPE.get(), attributes.build());
    }

    void initialize(StageEnemyKind kind, BlockPos home) {
        entityData.set(KIND, kind.ordinal());
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(kind.health);
        getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(kind.damage);
        getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(kind.speed);
        getAttribute(Attributes.ARMOR).setBaseValue(kind.armor);
        setHealth(getMaxHealth());
        restrictTo(home, 18);
        setPersistenceRequired();
        xpReward = 3 + kind.ordinal() / 2;
    }

    public StageEnemyKind kind() {
        return StageEnemyKind.KINDS.get(entityData.get(KIND));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(KIND, StageEnemyKind.COPPER_SENTRY.ordinal());
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (KIND.equals(key)) {
            refreshDimensions();
        }
    }

    @Override
    protected EntityDimensions getDefaultDimensions(Pose pose) {
        StageEnemyKind kind = kind();
        return EntityDimensions.scalable(kind.width, kind.height);
    }

    @Override
    protected Component getTypeName() {
        return kind().displayName();
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.0, true));
        goalSelector.addGoal(2, new MoveTowardsRestrictionGoal(this, 1.0));
        goalSelector.addGoal(3, new LookAtPlayerGoal(this, Player.class, 7));
        goalSelector.addGoal(4, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    protected void customServerAiStep() {
        if (hasRestriction() && getY() < SpawnIsland.SURFACE_Y - 8) {
            discard();
        } else if (getTarget() != null && !isWithinRestriction(getTarget().blockPosition())) {
            setTarget(null);
            getNavigation().stop();
        }
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        if (!super.doHurtTarget(target)) {
            return false;
        }
        StageEnemyKind kind = kind();
        if ((kind == StageEnemyKind.ICE_SHARD || kind == StageEnemyKind.RIME_LANCER) && target instanceof LivingEntity living) {
            living.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40));
        } else if (kind == StageEnemyKind.EMBER_WORKER) {
            target.igniteForSeconds(2);
        }
        return true;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.AMETHYST_BLOCK_HIT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.AMETHYST_BLOCK_BREAK;
    }
}
