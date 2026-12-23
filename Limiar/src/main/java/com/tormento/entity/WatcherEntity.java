package com.tormento.entity;

import com.tormento.mind.Mind;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * A Testemunha. Nunca se aproxima. Mantém a mesma distância e o mesmo rumo
 * enquanto você viaja. Só você a vê. Caminhar até ela é inútil.
 */
public class WatcherEntity extends HorrorEntity {
    private double dx, dz, distancia;
    private int encarado;

    public WatcherEntity(EntityType<? extends HorrorEntity> t, Level l) { super(t, l); }

    @Override public boolean somenteAlvo() { return true; }

    @Override
    protected void customServerAiStep() {
        ServerPlayer p = alvo();
        if (p == null || tickCount > 20 * 600) { discard(); return; }
        if (tickCount == 1 || distancia == 0) {
            dx = getX() - p.getX();
            dz = getZ() - p.getZ();
            distancia = Math.sqrt(dx * dx + dz * dz);
            dx /= distancia;
            dz /= distancia;
        }
        encarar(p);
        boolean olhando = observadoPor(p, 0.99);
        if (olhando) {
            Mind.of(p).add(Mind.VIGILIA, 0.05f);
            if (++encarado > 160) { discard(); return; }
        }
        // só se reposiciona quando ninguém está olhando
        if (!olhando && tickCount % 20 == 0) {
            double x = p.getX() + dx * distancia, z = p.getZ() + dz * distancia;
            BlockPos b = BlockPos.containing(x, p.getY(), z);
            if (level().isLoaded(b)) {
                int y = level().getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, b.getX(), b.getZ());
                teleportTo(x, y, z);
            }
        }
        if (distanceTo(p) < distancia * 0.5) discard();
    }

    @Override public boolean hurt(DamageSource s, float a) { return false; }
    @Override public boolean isPickable() { return false; }
}
