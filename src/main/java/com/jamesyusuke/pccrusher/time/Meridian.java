package com.jamesyusuke.pccrusher.time;

import static com.jamesyusuke.pccrusher.time.MeridianEffect.Shape.*;
import static com.jamesyusuke.pccrusher.time.MeridianEffect.show;

import java.util.ArrayDeque;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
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
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.projectile.ThrownEgg;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** The keeper of the zero meridian. The dial is a cast timer, never a depletable health pool. */
final class Meridian extends Mob {
    enum Spell {
        SHIFT("shift", 18, 14, 3), RUPTURE("rupture", 16, 14, 3), CROSS("cross", 14, 12, 3),
        // From the first rupture: 38 remaining ticks + 48 ticks of Cross + 14 ticks = 5 seconds.
        REVERSE("reverse", 14, 14, 1), WAVE("wave", 16, 13, 3);

        final String key;
        final int interval;
        final int warning;
        final int count;
        final int duration;

        Spell(String key, int interval, int warning, int count) {
            this.key = key;
            this.interval = interval;
            this.warning = warning;
            this.count = count;
            this.duration = interval * count + 6;
        }

        int index(int time) {
            return Math.clamp((time - 1) / interval, 0, count - 1);
        }
    }

    static final float BEAM_LENGTH = 47, BEAM_RADIUS = 1.7F, BLAST_RADIUS = 4.25F;
    static final float HAND_LENGTH = 29, HAND_WIDTH = 1.65F, HAND_HEIGHT = 4;
    static final int WAVE_TICKS = 30;
    private static final Spell[] ORDER = Spell.values();
    private static final EntityDataAccessor<Integer> SPELL = SynchedEntityData.defineId(Meridian.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Long> START = SynchedEntityData.defineId(Meridian.class, EntityDataSerializers.LONG);
    private static final Vec3 CENTER = new Vec3(.5, 65, .5);
    private final ServerBossEvent bar = new ServerBossEvent(Component.empty(), BossEvent.BossBarColor.YELLOW,
            BossEvent.BossBarOverlay.NOTCHED_10);
    private record Moment(Vec3 location, Vec3 velocity, float yaw, float pitch) {}
    private final Map<UUID, Moment> past = new HashMap<>();
    private final ArrayDeque<Long> waves = new ArrayDeque<>();
    private Vec3 aim = CENTER;
    private Vec3 previous = CENTER;
    private int step = -1;
    private int age;
    private int turn;
    private int lastDeflection = -5;

    Meridian(EntityType<? extends Meridian> type, Level level) {
        super(type, level);
        setNoGravity(true);
        setPersistenceRequired();
        setInvulnerable(true);
        setNoAi(true);
    }

    static AttributeSupplier.Builder attributes() {
        return createMobAttributes().add(Attributes.MAX_HEALTH, 1024).add(Attributes.KNOCKBACK_RESISTANCE, 1);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(SPELL, 0);
        builder.define(START, 0L);
    }

    Spell spell() {
        return ORDER[entityData.get(SPELL)];
    }

    float animationTime(float partial) {
        return Math.clamp(level().getGameTime() - entityData.get(START) + partial, 0, spell().duration);
    }

    @Override
    public void setHealth(float value) {
        super.setHealth(level().isClientSide ? value : dead ? 0 : getMaxHealth());
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!(level() instanceof ServerLevel server) || isDeadOrDying()) return false;
        // Vanilla eggs deliver a zero-damage thrown hit, even through our ordinary damage immunity.
        if (server.dimension() == Era.ZERO_HOUR.key && source.getDirectEntity() instanceof ThrownEgg
                && source.getEntity() instanceof ServerPlayer thrower) {
            super.setHealth(0);
            super.die(source);
            if (!dead) { // A death listener vetoed this defeat.
                super.setHealth(getMaxHealth());
                return false;
            }
            bar.setVisible(false);
            bar.removeAllPlayers();
            waves.clear();
            past.clear();
            repairFloor(server, server.getPlayers(p -> Chronology.ROOM.contains(p.position())));
            Finale.begin(server, thrower);
            show(server, SHATTER, emitter(), Vec3.ZERO, 0);
            sound(server, position(), SoundEvents.GLASS_BREAK, .52F);
            sound(server, position(), SoundEvents.RESPAWN_ANCHOR_DEPLETE.value(), .62F);
            return true;
        }
        if (tickCount - lastDeflection >= 4) {
            lastDeflection = tickCount;
            server.sendParticles(ParticleTypes.REVERSE_PORTAL, getX(), getY() + 2, getZ(), 28, .7, 1, .7, .09);
            sound(server, position(), SoundEvents.AMETHYST_BLOCK_HIT, .9F);
        }
        return false;
    }

    @Override
    protected void tickDeath() {
        deathTime++;
        if (!(level() instanceof ServerLevel server)) return;
        if (deathTime == 22) sound(server, position(), SoundEvents.BELL_BLOCK, .53F);
        if (deathTime == 38) {
            server.sendParticles(ParticleTypes.END_ROD, getX(), getY() + 3, getZ(), 110, .4, .5, .4, .35);
            sound(server, position(), SoundEvents.END_PORTAL_SPAWN, 1.3F);
        }
        if (deathTime >= Finale.DEATH_TICKS) remove(RemovalReason.KILLED);
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        bar.removePlayer(player);
        super.stopSeenByPlayer(player);
    }

    @Override
    public void onRemovedFromLevel() {
        // Chunk unloads bypass remove(), and the old bar survives a dimension change on the HUD.
        bar.removeAllPlayers();
        super.onRemovedFromLevel();
    }

    @Override
    public void tick() {
        setDeltaMovement(Vec3.ZERO);
        super.tick();
        if (isDeadOrDying() || !(level() instanceof ServerLevel server) || server.dimension() != Era.ZERO_HOUR.key) return;
        if (!Chronology.ROOM.contains(position())) teleportTo(.5, 65.3, -5.5);
        List<ServerPlayer> viewers = server.getPlayers(p -> !p.isSpectator() && p.isAlive()
                && !Finale.pending(p) && Chronology.ROOM.contains(p.position()));
        if (viewers.size() != bar.getPlayers().size() || !bar.getPlayers().containsAll(viewers)) {
            syncViewers(viewers);
        }
        if (viewers.isEmpty()) {
            if (step != -1) {
                BrokenTiles.get(server).rewind(server);
                past.clear();
                waves.clear();
                step = -1;
            }
            return;
        }
        ServerPlayer focus = viewers.stream().min(Comparator.comparing(ServerPlayer::isCreative)
                .thenComparingDouble(p -> distanceToSqr(p))).orElseThrow();
        if (step < 0 || age >= spell().duration) {
            if (step < 0) BrokenTiles.get(server).rewind(server);
            age = step < 0 ? -20 : 0; // One second to orient on entering the court.
            step = (step + 1) % ORDER.length;
            entityData.set(SPELL, step);
            entityData.set(START, server.getGameTime() - age);
            bar.setName(Component.translatable("pc_crusher.meridian.cast", getName(),
                    Component.translatable("pc_crusher.meridian." + spell().key)));
            bar.setColor(switch (spell()) {
                case SHIFT -> BossEvent.BossBarColor.YELLOW;
                case RUPTURE -> BossEvent.BossBarColor.RED;
                case CROSS -> BossEvent.BossBarColor.PURPLE;
                case REVERSE -> BossEvent.BossBarColor.BLUE;
                case WAVE -> BossEvent.BossBarColor.PINK;
            });
            sound(server, position(), SoundEvents.BEACON_POWER_SELECT, .58F + step * .18F);
        }
        Spell spell = spell();
        int index = spell.index(age);
        int beat = age - index * spell.interval;
        int lock = spell.interval - spell.warning;
        bar.setProgress(Math.clamp((beat - lock) / (float) spell.warning, 0, 1));
        if (beat == lock) prepare(server, focus, index);
        if (beat == spell.interval) release(server, viewers, index);
        advanceWaves(server.getGameTime(), viewers);
        Vec3 look = spell == Spell.SHIFT && beat >= lock ? aim : focus.position().subtract(position());
        float yaw = (float) Math.toDegrees(Math.atan2(-look.x, look.z));
        setYRot(yaw);
        setYHeadRot(yaw);
        setYBodyRot(yaw);
        age++;
    }

    private void syncViewers(List<ServerPlayer> viewers) {
        for (ServerPlayer old : List.copyOf(bar.getPlayers())) {
            if (!viewers.contains(old)) {
                bar.removePlayer(old);
                past.remove(old.getUUID());
            }
        }
        viewers.forEach(bar::addPlayer);
    }

    private void prepare(ServerLevel level, ServerPlayer focus, int index) {
        int ticks = spell().warning;
        switch (spell()) {
            case SHIFT -> {
                double angle = ++turn * 2.4;
                warp(level, CENTER.add(11 * Math.cos(angle), .5, 11 * Math.sin(angle)));
                Vec3 point = focus.position().add(0, .9, 0);
                aim = point.subtract(emitter()).normalize();
                if (aim.lengthSqr() < .5) aim = new Vec3(0, 0, 1);
                show(level, RAY, emitter(), aim, ticks);
            }
            case RUPTURE -> {
                Vec3 offset = focus.position().subtract(CENTER).multiply(1, 0, 1);
                aim = CENTER.add(offset.length() > 18 ? offset.normalize().scale(18) : offset);
                show(level, COLLAPSE, aim, Vec3.ZERO, ticks);
            }
            case CROSS -> {
                // The twin hands track once per strike, then remain locked until impact.
                Vec3 offset = focus.position().subtract(CENTER).multiply(1, 0, 1);
                double tilt = Math.min(.14, Math.atan2(HAND_WIDTH * .6, offset.length()));
                double angle = Math.atan2(offset.z, offset.x) + (index - 1) * tilt;
                aim = new Vec3(Math.cos(angle), 0, Math.sin(angle));
                show(level, CROSS, CENTER, aim, ticks);
            }
            case REVERSE -> {
                show(level, DIAL, CENTER, Vec3.ZERO, ticks);
                for (Moment moment : past.values()) show(level, ECHO, moment.location, Vec3.ZERO, ticks);
            }
            case WAVE -> {
                if (index == 0) warp(level, CENTER.add(0, .45, 0));
                show(level, WAVE, CENTER, Vec3.ZERO, ticks);
            }
        }
        sound(level, position(), SoundEvents.AMETHYST_BLOCK_CHIME, 1.05F + index * .24F);
    }

    private void release(ServerLevel level, List<ServerPlayer> players, int index) {
        switch (spell()) {
            case SHIFT -> {
                Vec3 start = emitter();
                show(level, RAY, start, aim, 0);
                sound(level, start, SoundEvents.WARDEN_SONIC_BOOM, 1.2F + .23F * index);
                for (ServerPlayer player : players) {
                    Vec3 offset = player.position().add(0, .9, 0).subtract(start);
                    double d = offset.dot(aim);
                    if (d >= 0 && d < BEAM_LENGTH && offset.subtract(aim.scale(d)).length() <= BEAM_RADIUS) hit(player, 7);
                }
            }
            case RUPTURE -> {
                if (index == 0) {
                    previous = position();
                    past.clear();
                    for (ServerPlayer p : players) {
                        if (!p.isCreative()) past.put(p.getUUID(), new Moment(p.position(), p.getDeltaMovement(), p.getYRot(), p.getXRot()));
                    }
                }
                for (ServerPlayer p : players) {
                    if (horizontal(p.position(), aim) <= BLAST_RADIUS && p.getY() < 74) hit(p, 8);
                }
                BrokenTiles.get(level).shatter(level, aim);
                show(level, COLLAPSE, aim, Vec3.ZERO, 0);
                sound(level, aim, SoundEvents.GENERIC_EXPLODE.value(), .72F + index * .15F);
                if (index == spell().count - 1) warp(level, CENTER.add(0, 3, 0));
            }
            case CROSS -> {
                show(level, CROSS, CENTER, aim, 0);
                sound(level, CENTER, SoundEvents.TRIDENT_THUNDER.value(), 1.65F + index * .12F);
                for (ServerPlayer p : players) {
                    Vec3 v = p.position().subtract(CENTER);
                    double a = Math.abs(v.dot(aim));
                    double b = Math.abs(v.x * aim.z - v.z * aim.x);
                    if (Math.min(a, b) <= HAND_WIDTH && Math.max(a, b) <= HAND_LENGTH && v.y < HAND_HEIGHT) hit(p, 6);
                }
            }
            case REVERSE -> reverse(level, players);
            case WAVE -> {
                show(level, WAVE, CENTER, Vec3.ZERO, 0);
                sound(level, CENTER, SoundEvents.BELL_BLOCK, .72F + index * .22F);
                waves.addLast(level.getGameTime());
            }
        }
    }

    private Vec3 emitter() {
        return position().add(0, 2.2, 0);
    }

    // Earlier rings continue through the next casts, including the transition back to Shift.
    private void advanceWaves(long now, List<ServerPlayer> players) {
        while (!waves.isEmpty() && now - waves.getFirst() >= WAVE_TICKS) waves.removeFirst();
        for (long launch : waves) {
            double radius = now - launch;
            for (ServerPlayer p : players) {
                if (Math.abs(horizontal(p.position(), CENTER) - radius) < .95 && p.getY() < 65.92) hit(p, 6);
            }
        }
    }

    private static void repairFloor(ServerLevel level, List<ServerPlayer> players) {
        // Move occupants out of the recess before closing it. Never rewind inventories or the server clock.
        for (ServerPlayer p : players) {
            if (p.getY() >= 64 && p.getY() < 65 && horizontal(p.position(), CENTER) < 23) {
                p.teleportTo(p.getX(), 65, p.getZ());
            }
        }
        BrokenTiles.get(level).rewind(level);
    }

    private void reverse(ServerLevel level, List<ServerPlayer> players) {
        show(level, DIAL, CENTER, Vec3.ZERO, 0);
        repairFloor(level, players);
        warp(level, previous);
        sound(level, CENTER, SoundEvents.RESPAWN_ANCHOR_DEPLETE.value(), 1.3F);
        for (ServerPlayer p : players) {
            Moment m = past.get(p.getUUID());
            if (m == null || p.isCreative() || p.isPassenger()) continue;
            Vec3 goal = m.location;
            if (goal.y < 65 || horizontal(goal, CENTER) > 26 ||
                    !level.noCollision(p, p.getBoundingBox().move(goal.subtract(p.position())))) continue;
            show(level, ECHO, p.position(), goal.subtract(p.position()), 0);
            p.teleportTo(level, goal.x, goal.y, goal.z, m.yaw, m.pitch);
            p.setDeltaMovement(m.velocity);
            p.hurtMarked = true;
            p.resetFallDistance();
        }
        past.clear();
    }

    private void hit(ServerPlayer player, float damage) {
        if (player.isCreative() || level().getDifficulty() == Difficulty.PEACEFUL) return;
        if (player.hurt(damageSources().mobAttack(this), damage)) {
            player.knockback(.7, getX() - player.getX(), getZ() - player.getZ());
        }
    }

    private void warp(ServerLevel level, Vec3 destination) {
        Vec3 start = position();
        show(level, PORTAL, start, destination.subtract(start), 0);
        for (Vec3 v : List.of(start, destination)) {
            level.sendParticles(ParticleTypes.REVERSE_PORTAL, v.x, v.y + 2, v.z, 70, .7, 1.4, .7, .05);
        }
        teleportTo(destination.x, destination.y, destination.z);
        sound(level, destination, SoundEvents.ENDERMAN_TELEPORT, .65F);
    }

    private static double horizontal(Vec3 a, Vec3 b) {
        return Math.hypot(a.x - b.x, a.z - b.z);
    }

    private static void sound(ServerLevel level, Vec3 at, SoundEvent sound, float pitch) {
        level.playSound(null, BlockPos.containing(at), sound, SoundSource.HOSTILE, 1.3F, pitch);
    }

}
