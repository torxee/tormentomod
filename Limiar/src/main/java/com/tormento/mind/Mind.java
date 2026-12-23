package com.tormento.mind;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;

/**
 * Três tormentos independentes, cada um alimentado por experiências diferentes
 * e responsável por fenômenos diferentes. Persiste após a morte.
 */
public class Mind {
    public static final String PARANOIA = "paranoia";   // imitação: "isso fui eu?"
    public static final String VIGILIA = "vigilia";     // ser observado
    public static final String PAVOR = "pavor";         // insignificância diante do colossal

    private final CompoundTag tag;

    private Mind(CompoundTag tag) { this.tag = tag; }

    public static Mind of(ServerPlayer p) {
        CompoundTag root = p.getPersistentData();
        CompoundTag salvo = root.getCompound(Player.PERSISTED_NBT_TAG);
        root.put(Player.PERSISTED_NBT_TAG, salvo);
        CompoundTag m = salvo.getCompound("tormento");
        salvo.put("tormento", m);
        return new Mind(m);
    }

    public float get(String k) { return tag.getFloat(k); }

    public void add(String k, float v) { tag.putFloat(k, Mth.clamp(get(k) + v, 0, 100)); }

    public int num(String k) { return tag.getInt(k); }

    public void setNum(String k, int v) { tag.putInt(k, v); }

    @Override
    public String toString() {
        return String.format("paranoia=%.0f vigilia=%.0f pavor=%.0f exposicao=%ds flagrantes=%d",
                get(PARANOIA), get(VIGILIA), get(PAVOR), num("exposicao"), num("flagrantes"));
    }
}
