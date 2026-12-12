package com.jamesyusuke.pccrusher.boss.client;

import com.jamesyusuke.pccrusher.ExampleMod;
import com.jamesyusuke.pccrusher.boss.ArenaBoss;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundSource;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.SelectMusicEvent;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;

@EventBusSubscriber(modid = ExampleMod.MODID, value = Dist.CLIENT)
public final class BossMusic extends AbstractTickableSoundInstance {
    private static BossMusic current;
    private final ArenaBoss boss;

    private BossMusic(ArenaBoss boss) {
        super(boss.kind().music, SoundSource.MUSIC, SoundInstance.createUnseededRandom());
        this.boss = boss;
        relative = true;
        attenuation = Attenuation.NONE;
        looping = true;
        volume = 0.025F;
    }

    private static boolean participating(LocalPlayer player, ArenaBoss boss) {
        return player != null && player.isAlive() && !player.isSpectator() && boss.isAlive()
                && player.level() == boss.level() && boss.isInCombatArea(player);
    }

    @Override
    public void tick() {
        if (participating(Minecraft.getInstance().player, boss)) {
            volume = Math.min(0.82F, volume + 0.045F);
        } else {
            volume = Math.max(0, volume - 0.04F);
            if (volume == 0) {
                stop();
            }
        }
    }

    @SubscribeEvent
    public static void select(SelectMusicEvent event) {
        Minecraft game = Minecraft.getInstance();
        LocalPlayer player = game.player;
        var sounds = game.getSoundManager();
        if (current != null && (current.isStopped() || !sounds.isActive(current))) {
            current = null;
        }
        if (current == null && player != null && player.tickCount % 5 == 0
                && game.options.getSoundSourceVolume(SoundSource.MUSIC) > 0
                && game.options.getSoundSourceVolume(SoundSource.MASTER) > 0) {
            // Both the player and the boss can be up to 28 blocks from the encounter's home.
            for (ArenaBoss boss : player.level().getEntitiesOfClass(ArenaBoss.class, player.getBoundingBox().inflate(56))) {
                if (participating(player, boss)) {
                    current = new BossMusic(boss);
                    sounds.play(current);
                    break;
                }
            }
        }
        if (current != null) {
            event.setMusic(null);
        }
    }

    @SubscribeEvent
    public static void logout(ClientPlayerNetworkEvent.LoggingOut event) {
        if (current != null) {
            Minecraft.getInstance().getSoundManager().stop(current);
            current = null;
        }
    }
}
