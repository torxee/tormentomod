package com.tormento.mind;

import com.tormento.Config;
import com.tormento.content.ModContent;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Alucinações: só o jogador atormentado percebe. */
public class Phenomena {
    public static void som(ServerPlayer p, SoundEvent s, Vec3 pos, float vol, float pitch) {
        p.connection.send(new ClientboundSoundPacket(Holder.direct(s), SoundSource.HOSTILE,
                pos.x, pos.y, pos.z, vol, pitch, p.getRandom().nextLong()));
    }

    public static Vec3 atras(ServerPlayer p, double dist) {
        Vec3 v = p.getViewVector(1f);
        Vec3 h = new Vec3(v.x, 0, v.z).normalize();
        return p.position().subtract(h.scale(dist));
    }

    public static void aleatorio(ServerPlayer p) {
        Mind m = Mind.of(p);
        RandomSource r = p.getRandom();
        float par = m.get(Mind.PARANOIA), vig = m.get(Mind.VIGILIA), pav = m.get(Mind.PAVOR);
        float total = par + vig + pav + 30;
        float x = r.nextFloat() * total;
        Vec3 perto = atras(p, 3 + r.nextInt(5));
        if (x < par) {
            switch (r.nextInt(par > 50 ? 4 : 2)) {
                case 0 -> {
                    BlockPos abaixo = p.blockPosition().below();
                    BlockState b = p.level().getBlockState(abaixo);
                    som(p, b.getSoundType().getStepSound(), perto, 0.6f, 0.9f);
                }
                case 1 -> som(p, SoundEvents.WOODEN_DOOR_OPEN, atras(p, 8), 1f, 0.9f);
                case 2 -> som(p, ModContent.SOCORRO.get(), atras(p, 24), 2f, 1f);
                default -> {
                    if (Config.MENSAGENS_FALSAS.get()) {
                        p.sendSystemMessage(Component.translatable("multiplayer.player.joined",
                                p.getName()).withStyle(ChatFormatting.YELLOW));
                    }
                }
            }
        } else if (x < par + vig) {
            if (r.nextBoolean()) som(p, ModContent.SUSSURRO.get(), atras(p, 1.5), 0.7f, 0.9f + r.nextFloat() * 0.2f);
            else som(p, ModContent.RESPIRACAO.get(), atras(p, 1), 0.8f, 1f);
        } else if (x < par + vig + pav) {
            som(p, ModContent.LAMENTO.get(), p.position().add(0, -20, 0), 3f, 0.6f);
        } else {
            // estágio inicial: discreto e plausível
            som(p, r.nextBoolean() ? SoundEvents.STONE_BREAK : SoundEvents.GRAVEL_STEP, atras(p, 14), 1f, 0.8f);
        }
    }
}
