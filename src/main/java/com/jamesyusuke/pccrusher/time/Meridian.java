package com.jamesyusuke.pccrusher.time;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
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
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** The keeper of the zero meridian. The dial is a cast timer, never a depletable health pool. */
final class Meridian extends Mob {
    enum Spell {
        SHIFT("shift"), RUPTURE("rupture"), REVERSE("reverse"), WAVE("wave");

        final String key;

        Spell(String key) {
            this.key = key;
        }
    }

    static final int CAST = 60;
    private static final int PERIOD = 100;
    private static final Spell[] ORDER = Spell.values();
    private static final EntityDataAccessor<Integer> SPELL = SynchedEntityData.defineId(Meridian.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Long> START = SynchedEntityData.defineId(Meridian.class, EntityDataSerializers.LONG);
    private static final DustParticleOptions GOLD = new DustParticleOptions(new Vector3f(1, .58F, .07F), 1.35F);
    private static final DustParticleOptions RED = new DustParticleOptions(new Vector3f(1, .016F, .04F), 1.7F);
    private static final DustParticleOptions BLUE = new DustParticleOptions(new Vector3f(.06F, .85F, 1), 1.4F);
    private static final Vec3 CENTER = new Vec3(.5, 65, .5);
    private final ServerBossEvent bar = new ServerBossEvent(Component.empty(), BossEvent.BossBarColor.YELLOW,
            BossEvent.BossBarOverlay.NOTCHED_10);
    private record Moment(Vec3 location, Vec3 velocity, float yaw, float pitch) {}
    private final Map<UUID, Moment> past = new HashMap<>();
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
        return Math.clamp(level().getGameTime() - entityData.get(START) + partial, 0, PERIOD);
    }

    @Override
    public void setHealth(float value) {
        super.setHealth(getMaxHealth());
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (level() instanceof ServerLevel server && tickCount - lastDeflection >= 4) {
            lastDeflection = tickCount;
            server.sendParticles(ParticleTypes.REVERSE_PORTAL, getX(), getY() + 2, getZ(), 28, .7, 1, .7, .09);
            sound(server, position(), SoundEvents.AMETHYST_BLOCK_HIT, .9F);
        }
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public void remove(RemovalReason reason) {
        bar.removeAllPlayers();
        super.remove(reason);
    }

    @Override
    public void tick() {
        setDeltaMovement(Vec3.ZERO);
        super.tick();
        if (!(level() instanceof ServerLevel server) || server.dimension() != Era.ZERO_HOUR.key) return;
        if (!Chronology.ROOM.contains(position())) teleportTo(.5, 65.3, -5.5);
        List<ServerPlayer> viewers = server.getPlayers(p -> !p.isSpectator() && p.isAlive() && Chronology.ROOM.contains(p.position()));
        if (viewers.size() != bar.getPlayers().size() || !bar.getPlayers().containsAll(viewers)) {
            syncViewers(viewers);
        }
        if (viewers.isEmpty()) {
            if (step != -1) {
                BrokenTiles.get(server).rewind(server);
                past.clear();
                step = -1;
            }
            return;
        }
        ServerPlayer focus = viewers.stream().min(Comparator.comparing(ServerPlayer::isCreative)
                .thenComparingDouble(p -> distanceToSqr(p))).orElseThrow();
        if (step < 0 || age >= PERIOD) {
            if (step < 0) BrokenTiles.get(server).rewind(server);
            step = (step + 1) % ORDER.length;
            age = 0;
            entityData.set(SPELL, step);
            entityData.set(START, server.getGameTime());
            bar.setName(Component.translatable("pc_crusher.meridian.cast", getName(),
                    Component.translatable("pc_crusher.meridian." + spell().key)));
            bar.setColor(switch (spell()) {
                case SHIFT -> BossEvent.BossBarColor.YELLOW;
                case RUPTURE -> BossEvent.BossBarColor.RED;
                case REVERSE -> BossEvent.BossBarColor.BLUE;
                case WAVE -> BossEvent.BossBarColor.PURPLE;
            });
            sound(server, position(), SoundEvents.BEACON_POWER_SELECT, .58F + step * .18F);
        }
        bar.setProgress(Math.min(1, (age + 1F) / CAST));
        switch (spell()) {
            case SHIFT -> shift(server, viewers, focus);
            case RUPTURE -> rupture(server, viewers, focus);
            case REVERSE -> reverse(server, viewers);
            case WAVE -> wave(server, viewers);
        }
        Vec3 look = (spell() == Spell.SHIFT && age >= 30 ? aim : focus.position()).subtract(position());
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

    private void shift(ServerLevel level, List<ServerPlayer> players, ServerPlayer focus) {
        if (age == 18) {
            double angle = (++turn * 2.4);
            Vec3 side = CENTER.add(11 * Math.cos(angle), .5, 11 * Math.sin(angle));
            warp(level, side);
        }
        if (age <= 30) aim = focus.position();
        Vec3 start = position().add(0, 1.6, 0);
        Vec3 end = start.add(aim.add(0, .9, 0).subtract(start).normalize().scale(47));
        if (age >= 30 && age < CAST && age % 3 == 0) line(level, start, end, GOLD, 45);
        if (age == CAST) {
            sound(level, start, SoundEvents.WARDEN_SONIC_BOOM, 1.45F);
            Vec3 forward = end.subtract(start).normalize();
            for (int i = 0; i < 47; i++) {
                Vec3 p = start.add(forward.scale(i));
                level.sendParticles(ParticleTypes.SONIC_BOOM, p.x, p.y, p.z, 1, 0, 0, 0, 0);
            }
            for (ServerPlayer p : players) {
                Vec3 point = p.position().add(0, .9, 0);
                double d = point.subtract(start).dot(forward);
                if (d >= 0 && d < 47 && point.distanceTo(start.add(forward.scale(d))) < 2.2) hit(p, 12);
            }
        }
    }

    private void rupture(ServerLevel level, List<ServerPlayer> players, ServerPlayer focus) {
        if (age <= 25) {
            Vec3 point = focus.position().subtract(CENTER).multiply(1, 0, 1);
            aim = CENTER.add(point.length() > 18 ? point.normalize().scale(18) : point);
        }
        if (age >= 25 && age < CAST && age % 2 == 0) {
            ring(level, aim.add(0, .15, 0), 4.2, RED);
            ring(level, aim.add(0, (CAST - age) * .45, 0), (CAST - age) * .09, GOLD);
        }
        if (age != CAST) return;
        previous = position();
        past.clear();
        for (ServerPlayer p : players) {
            if (!p.isCreative()) past.put(p.getUUID(), new Moment(p.position(), p.getDeltaMovement(), p.getYRot(), p.getXRot()));
            if (horizontal(p.position(), aim) <= 4.6 && p.getY() < 74) hit(p, 14);
        }
        BrokenTiles.get(level).shatter(level, aim);
        line(level, aim, aim.add(0, 26, 0), RED, 110);
        level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, aim.x, aim.y, aim.z, 1, 0, 0, 0, 0);
        sound(level, aim, SoundEvents.GENERIC_EXPLODE.value(), .63F);
        warp(level, CENTER.add(0, 3, 0));
    }

    private void reverse(ServerLevel level, List<ServerPlayer> players) {
        if (age < CAST && age % 3 == 0) {
            ring(level, CENTER.add(0, .2, 0), (CAST - age) * .4, BLUE);
            for (Moment m : past.values()) ring(level, m.location.add(0, .25, 0), 1, BLUE);
        }
        if (age != CAST) return;
        // Move occupants out of the recess before closing it. Never rewind inventories or the server clock.
        for (ServerPlayer p : players) {
            if (p.getY() >= 64 && p.getY() < 65 && horizontal(p.position(), CENTER) < 23) {
                p.teleportTo(p.getX(), 65, p.getZ());
            }
        }
        BrokenTiles.get(level).rewind(level);
        warp(level, previous);
        sound(level, CENTER, SoundEvents.RESPAWN_ANCHOR_DEPLETE.value(), 1.3F);
        for (ServerPlayer p : players) {
            Moment m = past.get(p.getUUID());
            if (m == null || p.isCreative() || p.isPassenger()) continue;
            Vec3 goal = m.location;
            if (goal.y < 65 || horizontal(goal, CENTER) > 26 ||
                    !level.noCollision(p, p.getBoundingBox().move(goal.subtract(p.position())))) continue;
            line(level, p.position(), goal, BLUE, 36);
            p.teleportTo(level, goal.x, goal.y, goal.z, m.yaw, m.pitch);
            p.setDeltaMovement(m.velocity);
            p.hurtMarked = true;
            p.resetFallDistance();
        }
        past.clear();
    }

    private void wave(ServerLevel level, List<ServerPlayer> players) {
        if (age == 16) warp(level, CENTER.add(0, .45, 0));
        if (age < CAST && age % 3 == 0) ring(level, CENTER.add(0, 1, 0), 2 + Math.sin(age * .17), GOLD);
        if (age == CAST) sound(level, CENTER, SoundEvents.WARDEN_ROAR, 1.6F);
        if (age < CAST || age >= CAST + 30) return;
        double radius = age - CAST;
        ring(level, CENTER.add(0, .43, 0), radius, RED);
        ring(level, CENTER.add(0, .67, 0), radius, GOLD);
        for (ServerPlayer p : players) {
            if (Math.abs(horizontal(p.position(), CENTER) - radius) < .95 && p.getY() < 65.92) hit(p, 9);
        }
    }

    private void hit(ServerPlayer player, float damage) {
        if (player.isCreative() || level().getDifficulty() == Difficulty.PEACEFUL) return;
        if (player.hurt(damageSources().mobAttack(this), damage)) {
            player.knockback(.7, getX() - player.getX(), getZ() - player.getZ());
        }
    }

    private void warp(ServerLevel level, Vec3 destination) {
        Vec3 start = position();
        line(level, start.add(0, 2, 0), destination.add(0, 2, 0), GOLD, 45);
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

    private static void ring(ServerLevel level, Vec3 center, double radius, DustParticleOptions color) {
        int count = Math.clamp((int) (radius * 6), 12, 80);
        for (int i = 0; i < count; i++) {
            double a = i * Math.PI * 2 / count;
            level.sendParticles(color, center.x + radius * Math.cos(a), center.y, center.z + radius * Math.sin(a),
                    1, .04, .05, .04, 0);
        }
    }

    private static void line(ServerLevel level, Vec3 a, Vec3 b, DustParticleOptions color, int count) {
        for (int i = 0; i <= count; i++) {
            Vec3 pos = a.lerp(b, (double) i / count);
            level.sendParticles(color, pos.x, pos.y, pos.z, 1, .06, .06, .06, 0);
        }
    }
}
