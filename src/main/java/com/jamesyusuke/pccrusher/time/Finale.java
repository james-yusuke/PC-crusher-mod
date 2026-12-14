package com.jamesyusuke.pccrusher.time;

import com.jamesyusuke.pccrusher.ExampleMod;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/** The court owns the death sequence. The Overworld scene is private to each returning player. */
final class Finale {
    static final int DEATH_TICKS = 52;
    static final int SCENE_TICKS = 360;
    static final int LOAD_TICKS = 60;
    private static final String RETURN = "pc_crusher:midnight_return";
    private static final String PROTECTED = "pc_crusher:midnight_until";

    private Finale() {}

    private record Start() implements CustomPacketPayload {
        static final Type<Start> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(ExampleMod.MODID, "midnight"));

        @Override
        public Type<Start> type() {
            return TYPE;
        }
    }

    static void register(IEventBus bus) {
        bus.addListener((RegisterPayloadHandlersEvent e) -> e.registrar("1").playToClient(
                Start.TYPE, StreamCodec.unit(new Start()), (packet, context) -> CollapseScene.start()));
        NeoForge.EVENT_BUS.addListener(Finale::protect);
    }

    static void begin(ServerLevel level, ServerPlayer thrower) {
        for (ServerPlayer p : level.players()) {
            if (!p.isAlive() || p.isSpectator() || p instanceof FakePlayer) continue;
            if (p == thrower || Chronology.ROOM.contains(p.position())) {
                p.getPersistentData().putLong(RETURN, level.getGameTime() + DEATH_TICKS);
            }
        }
    }

    static boolean pending(ServerPlayer p) {
        return p.getPersistentData().contains(RETURN);
    }

    // Change levels after entity ticking, never from the projectile collision callback.
    static boolean tick(ServerPlayer p) {
        var data = p.getPersistentData();
        ServerLevel level = p.serverLevel();
        if (data.contains(PROTECTED)) {
            if (playing(p)) return true;
            data.remove(PROTECTED);
        }
        if (!pending(p)) return false;
        if (level.dimension() != Era.ZERO_HOUR.key || !p.isAlive() || p.isSpectator()) {
            data.remove(RETURN);
            return false;
        }
        if (level.getGameTime() < data.getLong(RETURN)) return true;
        TimeTravel.travel(p, Era.HOME);
        data.remove(RETURN);
        if (p.serverLevel().dimension() == Level.OVERWORLD) {
            data.putLong(PROTECTED, p.serverLevel().getGameTime() + SCENE_TICKS + LOAD_TICKS);
            PacketDistributor.sendToPlayer(p, new Start());
        }
        return true;
    }

    private static boolean playing(ServerPlayer p) {
        return p.serverLevel().dimension() == Level.OVERWORLD && p.isAlive()
                && p.getPersistentData().getLong(PROTECTED) > p.serverLevel().getGameTime();
    }

    static boolean busy(ServerPlayer p) {
        return pending(p) || playing(p);
    }

    private static void protect(LivingIncomingDamageEvent event) {
        if (event.getEntity() instanceof ServerPlayer p && busy(p)
                && !event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            event.setCanceled(true);
        }
    }
}
