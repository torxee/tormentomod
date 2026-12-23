package com.tormento.entity;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.Optional;
import java.util.UUID;

/** Base: cada entidade tem um alvo e não é salva no mundo (a memória fica no jogador). */
public abstract class HorrorEntity extends PathfinderMob {
    private static final EntityDataAccessor<Optional<UUID>> ALVO =
            SynchedEntityData.defineId(HorrorEntity.class, EntityDataSerializers.OPTIONAL_UUID);

    protected HorrorEntity(EntityType<? extends HorrorEntity> type, Level level) {
        super(type, level);
        this.noCulling = true;
    }

    public static AttributeSupplier.Builder attributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 200)
                .add(Attributes.MOVEMENT_SPEED, 0.3)
                .add(Attributes.FOLLOW_RANGE, 128)
                .add(Attributes.ATTACK_DAMAGE, 3);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(ALVO, Optional.empty());
    }

    public void setAlvo(ServerPlayer p) { entityData.set(ALVO, Optional.of(p.getUUID())); }

    public UUID alvoId() { return entityData.get(ALVO).orElse(null); }

    /** Se verdadeiro, só o alvo consegue ver (ver MeshRenderer). */
    public boolean somenteAlvo() { return false; }

    protected ServerPlayer alvo() {
        UUID id = alvoId();
        if (id == null || level().getServer() == null) return null;
        ServerPlayer p = level().getServer().getPlayerList().getPlayer(id);
        return p != null && p.isAlive() && !p.isSpectator() && p.level() == level() ? p : null;
    }

    public boolean observadoPor(ServerPlayer p, double limite) {
        Vec3 para = position().add(0, getBbHeight() * 0.7, 0).subtract(p.getEyePosition()).normalize();
        return para.dot(p.getViewVector(1f)) > limite && p.hasLineOfSight(this);
    }

    protected void encarar(ServerPlayer p) {
        float yaw = (float) (Mth.atan2(p.getZ() - getZ(), p.getX() - getX()) * Mth.RAD_TO_DEG) - 90f;
        setYRot(yaw);
        yBodyRot = yaw;
        yHeadRot = yaw;
    }

    @Override public boolean removeWhenFarAway(double d) { return false; }
    @Override public boolean shouldBeSaved() { return false; }
    @Override public boolean isPushable() { return false; }
    @Override public boolean shouldRenderAtSqrDistance(double d) { return d < 256 * 256; }
    @Override public void readAdditionalSaveData(CompoundTag t) { super.readAdditionalSaveData(t); }
}
