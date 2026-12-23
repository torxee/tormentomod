package com.tormento.entity;

import com.tormento.Config;
import com.tormento.content.ModContent;
import com.tormento.mind.Mind;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * O Andarilho. 30 blocos de altura. Não sabe que você existe. Atravessa a
 * paisagem, afunda o chão e arranca copas de árvores.
 */
public class WalkerEntity extends HorrorEntity {
    private double vx, vz;
    private boolean esquerdo;

    public WalkerEntity(EntityType<? extends HorrorEntity> t, Level l) {
        super(t, l);
        this.noPhysics = true;
        setNoGravity(true);
    }

    public void rumo(double x, double z) {
        double n = Math.sqrt(x * x + z * z);
        vx = x / n * 0.09;
        vz = z / n * 0.09;
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!(level() instanceof ServerLevel sl)) return;
        BlockPos proximo = BlockPos.containing(getX() + vx * 20, getY(), getZ() + vz * 20);
        if (tickCount > 20 * 120 || !sl.isLoaded(proximo)) { discard(); return; }

        float yaw = (float) (Math.atan2(vz, vx) * 180 / Math.PI) - 90f;
        setYRot(yaw);
        yBodyRot = yaw;
        yHeadRot = yaw;
        int chao = sl.getHeight(Heightmap.Types.OCEAN_FLOOR, (int) Math.floor(getX()), (int) Math.floor(getZ()));
        setDeltaMovement(0, 0, 0);
        setPos(getX() + vx, getY() + (chao - getY()) * 0.03, getZ() + vz);

        if (tickCount % 40 == 0) passo(sl);
    }

    private void passo(ServerLevel sl) {
        esquerdo = !esquerdo;
        double lado = esquerdo ? 5 : -5;
        double n = Math.sqrt(vx * vx + vz * vz);
        if (n == 0) return;
        double px = getX() - vz / n * lado, pz = getZ() + vx / n * lado;
        sl.playSound(null, BlockPos.containing(px, getY(), pz), ModContent.PASSO_COLOSSAL.get(),
                SoundSource.HOSTILE, 10f, 1f);
        for (ServerPlayer p : sl.players()) {
            if (p.distanceTo(this) < 160) Mind.of(p).add(Mind.PAVOR, 0.8f);
        }
        boolean altera = Config.PEGADAS.get() && sl.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING)
                && sl.players().stream().noneMatch(p -> p.distanceToSqr(px, p.getY(), pz) < 100);
        for (int x = -2; x <= 2; x++) {
            for (int z = -2; z <= 2; z++) {
                if (x * x + z * z > 5) continue;
                int bx = (int) Math.floor(px) + x, bz = (int) Math.floor(pz) + z;
                BlockPos topo = new BlockPos(bx, sl.getHeight(Heightmap.Types.MOTION_BLOCKING, bx, bz) - 1, bz);
                BlockState s = sl.getBlockState(topo);
                sl.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, bx + 0.5, topo.getY() + 1, bz + 0.5, 1, 0.3, 0.1, 0.3, 0.01);
                if (!altera) continue;
                if (s.getBlock() instanceof LeavesBlock && !s.getValue(LeavesBlock.PERSISTENT)) {
                    sl.destroyBlock(topo, false);
                } else if (s.is(BlockTags.DIRT) || s.is(BlockTags.SAND)) {
                    // só afunda se houver terreno natural embaixo, nunca sobre construções ocas
                    BlockState baixo = sl.getBlockState(topo.below());
                    if (baixo.is(BlockTags.DIRT) || baixo.is(BlockTags.BASE_STONE_OVERWORLD)) {
                        sl.setBlockAndUpdate(topo, Blocks.AIR.defaultBlockState());
                        sl.setBlockAndUpdate(topo.below(), Blocks.COARSE_DIRT.defaultBlockState());
                    }
                }
            }
        }
    }

    @Override public boolean hurt(DamageSource s, float a) { return false; }
    @Override public boolean isPickable() { return false; }
}
