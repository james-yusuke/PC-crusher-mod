package com.jamesyusuke.pccrusher.boss;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent.BossBarColor;
import net.minecraft.world.BossEvent.BossBarOverlay;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public final class ArenaBoss extends Monster {
    private static final int IDLE = -1;
    private static final int STRIKE = -2;
    private static final int RELEASE_TICKS = 7;
    private static final EntityDataAccessor<Integer> KIND = SynchedEntityData.defineId(ArenaBoss.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> CAST = SynchedEntityData.defineId(ArenaBoss.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> MANEUVERING = SynchedEntityData.defineId(ArenaBoss.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> ARENA = SynchedEntityData.defineId(ArenaBoss.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<BlockPos> HOME = SynchedEntityData.defineId(ArenaBoss.class, EntityDataSerializers.BLOCK_POS);

    private final ServerBossEvent bar = new ServerBossEvent(BossKind.BULWARK.displayName(), BossKind.BULWARK.barColor, BossBarOverlay.PROGRESS);
    private int emptyTicks;
    private int cooldown = 30;
    private int nextAttack;
    private int windup;
    private int chargeStarted;
    private int strikeStarted;
    private int movementStarted;
    private int movementCooldown = 12;
    private BossMovement.Route route;
    private BossAttack attack;
    private BossAttack followUp;
    private BossAttack lastCast;
    private List<Vec3> attackCenters;
    private Vec3 attackForward;
    private boolean awakened;
    private boolean firstClear;

    public ArenaBoss(EntityType<? extends Monster> type, Level level) {
        super(type, level);
    }

    static AttributeSupplier.Builder attributes() {
        BossKind first = BossKind.BULWARK;
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, first.health)
                .add(Attributes.MOVEMENT_SPEED, first.speed).add(Attributes.ATTACK_DAMAGE, first.damage)
                .add(Attributes.ARMOR, first.armor).add(Attributes.KNOCKBACK_RESISTANCE, 0.35)
                .add(Attributes.FOLLOW_RANGE, 32);
    }

    void initialize(BossArena arena, BossKind kind) {
        entityData.set(ARENA, arena.ordinal());
        entityData.set(KIND, kind.ordinal());
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(kind.health * (arena == BossArena.RUSH ? 1.20 : 1.0));
        getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(kind.damage);
        getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(kind.speed);
        getAttribute(Attributes.ARMOR).setBaseValue(kind.armor);
        getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(0.35 + kind.ordinal() * 0.07);
        setHealth(getMaxHealth());
        xpReward = arena == BossArena.RUSH ? 0 : kind.experience;
        setPersistenceRequired();
        updateBarName();
        bar.setColor(kind.barColor);
    }

    private void updateBarName() {
        var name = arena() == BossArena.RUSH
                ? Component.translatable("pc_crusher.boss.rush_wave", kind().ordinal() + 1, BossKind.ORDER.size(), kind().displayName())
                : kind().displayName().copy();
        if (awakened) {
            name = Component.translatable("pc_crusher.boss.awakened", name);
        }
        if (attack != null) {
            name.append("  •  ").append(attack.displayName());
        }
        bar.setName(name);
    }

    BossArena arena() {
        return BossArena.byId(entityData.get(ARENA));
    }

    void moveHome(BlockPos pos, float scale) {
        entityData.set(HOME, pos.immutable());
        getAttribute(Attributes.SCALE).setBaseValue(scale);
        returnHome();
        refreshDimensions();
    }

    public boolean isInCombatArea(Entity entity) {
        return containsCombatPosition(entity.position());
    }

    boolean containsCombatPosition(Vec3 position) {
        BossArena arena = arena();
        BlockPos home = entityData.get(HOME);
        if (arena == null || !home.closerToCenterThan(position, 28)) {
            return false;
        }
        BossArena.Area area = arena.areaAt(BlockPos.containing(position));
        return area != null && area == arena.areaAt(home);
    }

    public BossKind kind() {
        int id = entityData.get(KIND);
        return id >= 0 && id < BossKind.ORDER.size() ? BossKind.ORDER.get(id) : BossKind.BULWARK;
    }

    public boolean isCharging() {
        return entityData.get(CAST) >= 0;
    }

    public BossAttack animatedAttack() {
        return isCharging() || releasing() ? lastCast : null;
    }

    private boolean releasing() {
        return entityData.get(CAST) == STRIKE && tickCount - strikeStarted < RELEASE_TICKS;
    }

    public float strikeProgress(float age) {
        return releasing() ? Math.clamp((age - strikeStarted) / RELEASE_TICKS, 0.0F, 1.0F) : 0;
    }

    public float chargeProgress(float age) {
        return isCharging() ? Math.clamp((age - chargeStarted) / 7.0F, 0.0F, 1.0F) : 0;
    }

    public float movementProgress(float age) {
        if (!entityData.get(MANEUVERING)) {
            return 0;
        }
        BossMovement move = kind().movement;
        return Math.clamp((age - movementStarted + 1) / (move.preparation + move.travel), 0.0F, 1.0F);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(KIND, 0).define(CAST, IDLE).define(MANEUVERING, false);
        builder.define(ARENA, -1).define(HOME, BlockPos.ZERO);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (KIND.equals(key)) {
            refreshDimensions();
        } else if (CAST.equals(key) && isCharging()) {
            lastCast = BossAttack.byId(entityData.get(CAST));
            chargeStarted = tickCount;
        } else if (CAST.equals(key) && entityData.get(CAST) == STRIKE) {
            strikeStarted = tickCount;
        } else if (MANEUVERING.equals(key) && entityData.get(MANEUVERING)) {
            movementStarted = tickCount;
        }
    }

    @Override
    protected EntityDimensions getDefaultDimensions(Pose pose) {
        BossKind kind = kind();
        return EntityDimensions.scalable(kind.width, kind.scale * 1.60F);
    }

    @Override
    protected Component getTypeName() {
        return kind().displayName();
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
    }

    @Override
    protected void customServerAiStep() {
        if (!(level() instanceof ServerLevel level) || arena() == null) {
            return;
        }
        if (level.getDifficulty() == Difficulty.PEACEFUL) {
            discard();
            return;
        }
        if (!isInCombatArea(this)) {
            returnHome();
        }

        List<ServerPlayer> players = level.getPlayers(player -> BossEncounters.isParticipant(player) && isInCombatArea(player));
        if (tickCount % 5 == 0) {
            for (ServerPlayer viewer : List.copyOf(bar.getPlayers())) {
                if (!players.contains(viewer)) {
                    bar.removePlayer(viewer);
                }
            }
            for (ServerPlayer player : players) {
                bar.addPlayer(player);
            }
        }
        bar.setProgress(getHealth() / getMaxHealth());
        emptyTicks = players.isEmpty() ? emptyTicks + 1 : 0;
        if (emptyTicks >= BossEncounters.RESET_TICKS) {
            discard();
            return;
        }

        ServerPlayer target = closestTarget(players);
        if (target == null) {
            followUp = null;
            getNavigation().stop();
            stopAttack();
            stopMovement();
            return;
        }

        if (!awakened && getHealth() <= getMaxHealth() * 0.5F) {
            awakened = true;
            nextAttack = 0;
            bar.setColor(BossBarColor.RED);
            updateBarName();
            playSound(SoundEvents.BEACON_POWER_SELECT, 1.4F, 0.62F);
            level.sendParticles(ParticleTypes.ENCHANTED_HIT, getX(), getY(0.5), getZ(),
                    40, getBbWidth() * 0.65, getBbHeight() * 0.42, getBbWidth() * 0.65, 0.24);
        }
        if (movementCooldown > 0) {
            movementCooldown--;
        }
        if (attack != null) {
            tickAttack(level, players);
            return;
        }

        getLookControl().setLookAt(target, 30, 30);
        double distance = distanceTo(target);
        if (cooldown > 0) {
            cooldown--;
        }
        if (releasing()) {
            return;
        }
        if (followUp != null) {
            if (cooldown > 0) {
                return;
            }
            BossAttack next = followUp;
            followUp = null;
            // Re-aim between hits, never during a warning. Retreating can break the combo.
            if (distance <= next.startDistance() + 1.5 && getSensing().hasLineOfSight(target)) {
                if (kind().attack(nextAttack) == next) {
                    nextAttack++;
                }
                startAttack(level, target, next);
                return;
            }
        }
        if (moveInCombat(level, target)) {
            return;
        }
        BossAttack next = kind().attack(nextAttack);
        if (cooldown == 0 && distance <= next.startDistance() && getSensing().hasLineOfSight(target)) {
            nextAttack++;
            startAttack(level, target, next);
        } else if (distance > 1.8 && tickCount % 8 == 0) {
            getNavigation().moveTo(target, 1.0);
        } else if (distance <= 1.8) {
            getNavigation().stop();
        }
    }

    private boolean moveInCombat(ServerLevel level, ServerPlayer target) {
        BossMovement move = kind().movement;
        if (route == null) {
            if (movementCooldown > 0) {
                return false;
            }
            route = move.plan(level, this, target);
            if (route == null) {
                movementCooldown = 10;
                return false;
            }
            getNavigation().stop();
            entityData.set(MANEUVERING, true);
            movementCooldown = move.cooldown;
        }
        if (!move.advance(level, this, route, tickCount - movementStarted + 1)) {
            stopMovement();
            cooldown = Math.max(cooldown, 5);
        }
        return true;
    }

    private void stopMovement() {
        route = null;
        entityData.set(MANEUVERING, false);
    }

    private ServerPlayer closestTarget(List<ServerPlayer> players) {
        ServerPlayer target = null;
        double best = Double.POSITIVE_INFINITY;
        for (ServerPlayer player : players) {
            double distance = distanceToSqr(player);
            if (canAttack(player) && distance < best) {
                target = player;
                best = distance;
            }
        }
        return target;
    }

    private void startAttack(ServerLevel level, ServerPlayer target, BossAttack next) {
        attack = next;
        int haste = kind().ordinal() >= BossKind.FORGE_WARDEN.ordinal() ? 6 : 3;
        windup = next.windup - (awakened ? haste : 0);
        Vec3 direction = target.position().subtract(position()).multiply(1, 0, 1);
        attackForward = direction.lengthSqr() < 0.0001 ? Vec3.directionFromRotation(0, getYRot()) : direction.normalize();
        attackCenters = next.centers(position(), attackForward, target.position());
        getNavigation().stop();
        entityData.set(CAST, next.ordinal());
        updateBarName();
        showAttack(level);
        playSound(SoundEvents.AMETHYST_BLOCK_RESONATE, 1.2F, 0.65F + kind().ordinal() * 0.06F);
    }

    private void showAttack(ServerLevel level) {
        for (Vec3 center : attackCenters) {
            attack.show(level, center, attackForward, windup);
        }
    }

    private void tickAttack(ServerLevel level, List<ServerPlayer> players) {
        if (--windup > 0) {
            if (windup % AttackParticleOptions.REFRESH_TICKS == 0) {
                showAttack(level);
            }
            return;
        }

        swing(InteractionHand.MAIN_HAND, true);
        showAttack(level);
        playSound(attack.impactSound(), 1.25F, 0.87F);
        for (ServerPlayer player : players) {
            if (!canAttack(player) || !getSensing().hasLineOfSight(player)) {
                continue;
            }
            for (Vec3 center : attackCenters) {
                if (attack.hits(center, attackForward, player.position())) {
                    float damage = (float) getAttributeValue(Attributes.ATTACK_DAMAGE) * attack.damageMultiplier;
                    if (player.hurt(damageSources().mobAttack(this), damage)) {
                        applyImpact(player, center);
                    }
                    break;
                }
            }
        }
        followUp = awakened ? attack.followUp() : null;
        cooldown = followUp != null ? RELEASE_TICKS + 1 : 30 - kind().ordinal() * 2 - (awakened ? 6 : 0);
        attack = null;
        entityData.set(CAST, STRIKE);
        updateBarName();
    }

    private void applyImpact(ServerPlayer player, Vec3 attackCenter) {
        if (attack == BossAttack.FROST || attack == BossAttack.ICE_RIFT) {
            player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 65));
        } else if (attack == BossAttack.FORGE || attack == BossAttack.ERUPTION) {
            player.igniteForSeconds(2);
        }
        double dx = attackCenter.x - player.getX();
        double dz = attackCenter.z - player.getZ();
        player.knockback(attack == BossAttack.SHIELD_WAVE ? 0.85 : 0.25 + kind().ordinal() * 0.025, dx, dz);
    }

    private void stopAttack() {
        if (entityData.get(CAST) != IDLE) {
            attack = null;
            entityData.set(CAST, IDLE);
            updateBarName();
        }
    }

    private void returnHome() {
        BlockPos home = entityData.get(HOME);
        followUp = null;
        getNavigation().stop();
        stopAttack();
        stopMovement();
        setDeltaMovement(Vec3.ZERO);
        resetFallDistance();
        teleportTo(home.getX() + 0.5, home.getY(), home.getZ() + 0.5);
    }

    @Override
    protected SoundEvent getDeathSound() {
        return switch (kind()) {
            case BULWARK -> SoundEvents.IRON_GOLEM_DEATH;
            case STALKER -> SoundEvents.AMETHYST_BLOCK_BREAK;
            case SUNKEEPER -> SoundEvents.BEACON_DEACTIVATE;
            case GLACIER -> SoundEvents.GLASS_BREAK;
            case WINTERBLADE -> SoundEvents.TRIDENT_RIPTIDE_3.value();
            case FORGE_WARDEN -> SoundEvents.FIRE_EXTINGUISH;
            case ECLIPSE_KING -> SoundEvents.RESPAWN_ANCHOR_DEPLETE.value();
        };
    }

    @Override
    protected void tickDeath() {
        super.tickDeath();
        if (level().isClientSide && deathTime < 20) {
            BossDefeat.particles(this, deathTime);
        }
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == EntityEvent.POOF && isDeadOrDying()) {
            BossDefeat.particles(this, 20);
        } else {
            super.handleEntityEvent(id);
        }
    }

    @Override
    public void die(DamageSource source) {
        BossArena arena = arena();
        if (arena != null && !dead && !isRemoved() && level() instanceof ServerLevel level) {
            stopAttack();
            stopMovement();
            if (source.getEntity() instanceof ServerPlayer player && BossEncounters.isParticipant(player)) {
                firstClear = BossEncounters.defeat(level, arena, kind(), player);
            }
            if (!firstClear) {
                xpReward = 0;
            }
            bar.removeAllPlayers();
        }
        super.die(source);
    }

    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean recentlyHit) {
        super.dropCustomDeathLoot(level, source, recentlyHit);
        if (firstClear && arena() != BossArena.RUSH) {
            spawnAtLocation(new ItemStack(kind().loot, kind().lootCount));
        }
    }

    @Override
    public void remove(RemovalReason reason) {
        bar.removeAllPlayers();
        super.remove(reason);
    }
}
