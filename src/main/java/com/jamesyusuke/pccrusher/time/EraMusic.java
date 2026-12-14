package com.jamesyusuke.pccrusher.time;

import com.jamesyusuke.pccrusher.ExampleMod;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundSource;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.SelectMusicEvent;

/** Keep one non-positional stream, even when moving between biomes or switching game modes. */
@EventBusSubscriber(modid = ExampleMod.MODID, value = Dist.CLIENT)
final class EraMusic extends AbstractTickableSoundInstance {
    private static EraMusic current;
    private final Era city;

    private EraMusic(Era city) {
        super(TimeTravel.THEMES.get(city).get(), SoundSource.MUSIC, SoundInstance.createUnseededRandom());
        this.city = city;
        relative = true;
        attenuation = Attenuation.NONE;
        looping = true;
        volume = 0.025F;
    }

    @Override
    public void tick() {
        var level = Minecraft.getInstance().level;
        if (level == null || level.dimension() != city.key) stop();
        else volume = Math.min(0.57F, volume + 0.014F);
    }

    // The boss music listener runs first and sets the selection to null while in combat.
    @SubscribeEvent(priority = EventPriority.LOW)
    static void select(SelectMusicEvent event) {
        Minecraft client = Minecraft.getInstance();
        var sounds = client.getSoundManager();
        Era city = client.level == null || client.player == null ? null : Era.at(client.level.dimension());
        boolean audible = client.options.getSoundSourceVolume(SoundSource.MUSIC) > 0
                && client.options.getSoundSourceVolume(SoundSource.MASTER) > 0;
        if (event.getMusic() == null || !audible) city = null;
        if (current != null && (current.city != city || current.isStopped() || !sounds.isActive(current))) {
            stopTheme();
        }
        if (city == null) return;
        if (current == null) {
            current = new EraMusic(city);
            sounds.play(current);
        }
        event.setMusic(null);
    }

    @SubscribeEvent
    static void logout(ClientPlayerNetworkEvent.LoggingOut event) {
        stopTheme();
    }

    private static void stopTheme() {
        if (current != null) {
            if (!current.isStopped()) Minecraft.getInstance().getSoundManager().stop(current);
            current = null;
        }
    }
}
