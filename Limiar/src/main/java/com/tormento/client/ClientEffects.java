package com.tormento.client;

import com.tormento.Tormento;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundSource;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.sound.PlaySoundEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Silêncio repentino: o mundo continua lá, mas para de fazer barulho. */
@Mod.EventBusSubscriber(modid = Tormento.ID, value = Dist.CLIENT)
public class ClientEffects {
    private static int silencio;

    public static void silenciar(int ticks) { silencio = ticks; }

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent e) {
        if (e.phase == TickEvent.Phase.END && silencio > 0) silencio--;
    }

    @SubscribeEvent
    public static void som(PlaySoundEvent e) {
        SoundInstance s = e.getSound();
        if (silencio <= 0 || s == null || s.getLocation().getNamespace().equals(Tormento.ID)) return;
        SoundSource f = s.getSource();
        if (f == SoundSource.AMBIENT || f == SoundSource.NEUTRAL || f == SoundSource.MUSIC
                || f == SoundSource.WEATHER || f == SoundSource.RECORDS) {
            e.setSound(null);
        }
    }
}
