package com.tormento.entity;

import com.tormento.content.ModContent;
import com.tormento.mind.Mind;
import com.tormento.mind.Phenomena;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.*;

/**
 * O Eco. Grava o que você faz e devolve depois, escondido. Aprende: a cada
 * flagrante fica mais cauteloso. Só embosca quem está sozinho e distraído.
 */
public class MimicEntity extends HorrorEntity {
    private record Gravacao(SoundEvent som, float pitch) {}
    private static final Map<UUID, Deque<Gravacao>> MEMORIA = new HashMap<>();
    private int fuga;

    public MimicEntity(EntityType<? extends HorrorEntity> t, Level l) { super(t, l); }

    public static void ouvir(ServerPlayer p, SoundEvent som, float pitch) {
        Deque<Gravacao> d = MEMORIA.computeIfAbsent(p.getUUID(), k -> new ArrayDeque<>());
        d.addLast(new Gravacao(som, pitch));
        while (d.size() > 40) d.removeFirst();
    }

    public static void esquecer(UUID id) { MEMORIA.remove(id); }

    @Override
    protected void customServerAiStep() {
        ServerPlayer p = alvo();
        if (p == null || tickCount > 20 * 300) { discard(); return; }
        Mind m = Mind.of(p);
        int cautela = Math.min(m.num("flagrantes"), 10);
        double d = distanceTo(p);

        if (fuga > 0) {
            if (--fuga == 0) discard();
            return;
        }
        if (observadoPor(p, 0.8) && d < 48) {
            m.setNum("flagrantes", m.num("flagrantes") + 1);
            m.add(Mind.PARANOIA, 10);
            Vec3 longe = position().add(position().subtract(p.position()).normalize().scale(20));
            getNavigation().moveTo(longe.x, longe.y, longe.z, 1.7);
            level().playSound(null, blockPosition(), ModContent.ESTALO.get(), SoundSource.HOSTILE, 1f, 1.3f);
            fuga = 40;
            return;
        }

        boolean sozinho = level().players().stream().noneMatch(o -> o != p && o.distanceTo(p) < 32);
        double desejada = sozinho && m.get(Mind.PARANOIA) > 60 ? 1.5 : 10 + cautela * 1.5;
        if (tickCount % 15 == 0) {
            if (d > desejada + 2) {
                Vec3 atras = Phenomena.atras(p, desejada);
                getNavigation().moveTo(atras.x, atras.y, atras.z, sozinho ? 1.0 : 0.7);
            } else {
                getNavigation().stop();
            }
        }
        getLookControl().setLookAt(p, 30, 30);

        if (tickCount % (70 + cautela * 12) == 0) {
            Deque<Gravacao> g = MEMORIA.get(p.getUUID());
            if (g != null && !g.isEmpty()) {
                List<Gravacao> lista = new ArrayList<>(g);
                Gravacao x = lista.get(random.nextInt(lista.size()));
                Phenomena.som(p, x.som(), position(), 1f, x.pitch() * 0.94f);
                m.add(Mind.PARANOIA, 4);
            }
        }

        if (sozinho && d < 2.2) {
            doHurtTarget(p);
            p.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 100));
            m.add(Mind.PARANOIA, 20);
            discard();
        }
    }

    @Override
    public boolean hurt(DamageSource s, float a) {
        boolean r = super.hurt(s, a);
        if (r && isAlive() && s.getEntity() != null) fuga = 30;
        return r;
    }
}
