package com.tormento.net;

import com.tormento.Tormento;
import com.tormento.client.ClientEffects;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

public class Network {
    private static final SimpleChannel CANAL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(Tormento.ID, "main"), () -> "1", "1"::equals, "1"::equals);

    public record Silencio(int ticks) {}

    public static void register() {
        CANAL.registerMessage(0, Silencio.class,
                (m, buf) -> buf.writeVarInt(m.ticks()),
                buf -> new Silencio(buf.readVarInt()),
                (m, ctx) -> {
                    ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                            () -> () -> ClientEffects.silenciar(m.ticks())));
                    ctx.get().setPacketHandled(true);
                });
    }

    public static void silencio(ServerPlayer p, int ticks) {
        CANAL.send(PacketDistributor.PLAYER.with(() -> p), new Silencio(ticks));
    }
}
