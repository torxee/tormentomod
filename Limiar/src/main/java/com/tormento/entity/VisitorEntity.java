package com.tormento.entity;

import com.tormento.Config;
import com.tormento.content.ModContent;
import com.tormento.mind.Mind;
import com.tormento.mind.Phenomena;
import net.minecraft.core.BlockPos;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.server.level.ServerPlayer;

/**
 * O Visitante. Bate, espera e encara. Aproxima-se apenas entre um olhar e outro.
 * Abrir a porta ou atacá-lo o faz sumir. Se for ignorado por muito tempo, entra.
 */
public class VisitorEntity extends HorrorEntity {
    private BlockPos porta;
    private boolean visto, vigiaSono;
    private int semOlhar, acordado;

    public VisitorEntity(EntityType<? extends HorrorEntity> t, Level l) { super(t, l); }

    public void baterEm(BlockPos porta) { this.porta = porta; }

    public void velarSono() { this.vigiaSono = true; }

    @Override
    protected void customServerAiStep() {
        ServerPlayer p = alvo();
        if (p == null || tickCount > 20 * 150) { discard(); return; }
        encarar(p);

        if (vigiaSono) {
            if (p.isSleeping()) {
                if (tickCount % 45 == 20) Phenomena.som(p, ModContent.SUSSURRO.get(), position().add(0, 2, 0), 1f, 0.75f);
            } else if (++acordado > 12) {
                // um vislumbre, e nada mais
                Mind.of(p).add(Mind.VIGILIA, 18);
                discard();
            }
            return;
        }

        if (porta != null) {
            BlockState s = level().getBlockState(porta);
            if (!(s.getBlock() instanceof DoorBlock) || s.getValue(DoorBlock.OPEN)) { sumir(p); return; }
            if (tickCount % 140 == 10 && tickCount < 800) {
                level().playSound(null, porta, ModContent.BATIDA.get(), net.minecraft.sounds.SoundSource.HOSTILE, 1.5f, 1f);
            }
        }

        boolean olhando = observadoPor(p, 0.75);
        if (olhando) {
            visto = true;
            semOlhar = 0;
            Mind.of(p).add(Mind.VIGILIA, 0.04f);
        } else if (visto && ++semOlhar > 40) {
            aproximar(p);
            visto = false;
            semOlhar = 0;
        }

        if (tickCount > 20 * 110 && porta != null && !olhando && Config.PORTAS.get()) {
            BlockState s = level().getBlockState(porta);
            if (s.getBlock() instanceof DoorBlock d) d.setOpen(this, level(), s, porta, true);
            Phenomena.som(p, ModContent.RESPIRACAO.get(), Phenomena.atras(p, 2), 1f, 0.8f);
            Mind.of(p).add(Mind.VIGILIA, 25);
            discard();
        }
    }

    private void aproximar(ServerPlayer p) {
        Vec3 destino = porta != null ? Vec3.atBottomCenterOf(porta) : p.position();
        Vec3 passo = destino.subtract(position());
        if (passo.horizontalDistance() < 2.0) return;
        Vec3 novo = position().add(new Vec3(passo.x, 0, passo.z).normalize().scale(1.5));
        BlockPos b = BlockPos.containing(novo);
        if (level().getBlockState(b).getCollisionShape(level(), b).isEmpty()
                && level().getBlockState(b.above()).getCollisionShape(level(), b.above()).isEmpty()) {
            teleportTo(novo.x, novo.y, novo.z);
        }
    }

    private void sumir(ServerPlayer p) {
        Mind.of(p).add(Mind.VIGILIA, 12);
        Phenomena.som(p, ModContent.ESTALO.get(), Phenomena.atras(p, 4), 1f, 0.7f);
        discard();
    }

    @Override
    public boolean hurt(DamageSource src, float amount) {
        if (!level().isClientSide && src.getEntity() instanceof ServerPlayer p) { sumir(p); return false; }
        return super.hurt(src, amount);
    }
}
