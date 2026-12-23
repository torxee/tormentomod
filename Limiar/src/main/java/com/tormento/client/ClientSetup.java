package com.tormento.client;

import com.tormento.Tormento;
import com.tormento.content.ModContent;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = Tormento.ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public class ClientSetup {
    @SubscribeEvent
    public static void renderers(EntityRenderersEvent.RegisterRenderers e) {
        e.registerEntityRenderer(ModContent.VISITANTE.get(), c -> new MeshRenderer<>(c, "visitante"));
        e.registerEntityRenderer(ModContent.VIGIA.get(), c -> new MeshRenderer<>(c, "vigia"));
        e.registerEntityRenderer(ModContent.IMITADOR.get(), c -> new MeshRenderer<>(c, "imitador"));
        e.registerEntityRenderer(ModContent.ANDARILHO.get(), c -> new MeshRenderer<>(c, "andarilho"));
    }
}
