package com.tormento.world;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.tormento.Config;
import com.tormento.Tormento;
import com.tormento.content.ModContent;
import com.tormento.content.RadioItem;
import com.tormento.entity.*;
import com.tormento.mind.Mind;
import com.tormento.mind.Phenomena;
import com.tormento.net.Network;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.List;

/** O diretor decide quando e o que acontece, conforme o contexto de cada jogador. */
@Mod.EventBusSubscriber(modid = Tormento.ID)
public class Director {
    private static final List<String> EVENTOS = List.of("visitante", "sono", "vigia", "imitador",
            "andarilho", "silencio", "invasao", "infestacao", "transmissao", "alucinacao");

    @SubscribeEvent
    public static void tick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.player instanceof ServerPlayer p) || p.isSpectator()) return;
        Mind m = Mind.of(p);
        ServerLevel l = p.serverLevel();

        // velar o sono acontece antes de a noite ser pulada
        if (p.isSleeping() && p.getSleepTimer() == 30 && m.num("exposicao") > 900 && p.getRandom().nextInt(4) == 0) {
            executar(p, "sono");
        }
        if (p.tickCount % 20 != 0) return;

        m.setNum("exposicao", m.num("exposicao") + 1);
        boolean noite = l.isNight();
        boolean claro = !noite && l.canSeeSky(p.blockPosition());
        float alivio = claro ? -0.08f : -0.02f;
        m.add(Mind.PARANOIA, alivio);
        m.add(Mind.VIGILIA, alivio);
        m.add(Mind.PAVOR, alivio);

        int espera = m.num("espera");
        if (espera > 0) { m.setNum("espera", espera - 1); return; }
        if (m.num("exposicao") < 300) return; // primeiros 5 minutos: nada

        RandomSource r = p.getRandom();
        double base = Config.INTERVALO.get() / Config.INTENSIDADE.get();
        m.setNum("espera", (int) (base * (0.5 + r.nextDouble())));
        escolher(p, m, r);
    }

    private static void escolher(ServerPlayer p, Mind m, RandomSource r) {
        int minutos = m.num("exposicao") / 60;
        boolean dentro = !p.serverLevel().canSeeSky(p.blockPosition());
        boolean noite = p.serverLevel().isNight();
        boolean ok = false;
        int x = r.nextInt(100);
        if (noite && dentro && minutos > 20 && x < 35) ok = executar(p, "visitante");
        else if (dentro && minutos > 40 && x < 45) ok = executar(p, "invasao");
        else if (!dentro && minutos > 10 && x < 20) ok = executar(p, "vigia");
        else if (minutos > 30 && x < 40) ok = executar(p, "imitador");
        else if (!dentro && minutos > 45 && x < 46) ok = executar(p, "andarilho");
        else if (x < 58) ok = executar(p, "silencio");
        else if (minutos > 60 && x < 62) ok = executar(p, "infestacao");
        else if (minutos > 15 && x < 68) ok = executar(p, "transmissao");
        if (!ok) executar(p, "alucinacao");
    }

    private static <T extends HorrorEntity> boolean criar(ServerPlayer p, net.minecraft.world.entity.EntityType<T> tipo,
                                                          BlockPos pos, java.util.function.Consumer<T> config) {
        if (pos == null) return false;
        ServerLevel l = p.serverLevel();
        // no máximo uma de cada tipo por jogador
        if (!l.getEntities(tipo, a -> p.getUUID().equals(a.alvoId())).isEmpty()) return false;
        T e = tipo.create(l);
        if (e == null) return false;
        e.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 0, 0);
        e.setAlvo(p);
        config.accept(e);
        return l.addFreshEntity(e);
    }

    /** Ponto de superfície ao redor do jogador, apenas em área que de fato processa entidades. */
    private static BlockPos superficie(ServerPlayer p, double dist, double angulo) {
        ServerLevel l = p.serverLevel();
        int sim = l.getServer().getPlayerList().getSimulationDistance();
        dist = Math.min(dist, Math.max(16, (sim - 1) * 16));
        int x = (int) Math.floor(p.getX() + Math.cos(angulo) * dist);
        int z = (int) Math.floor(p.getZ() + Math.sin(angulo) * dist);
        if (!l.isPositionEntityTicking(new BlockPos(x, p.getBlockY(), z))) return null;
        return new BlockPos(x, l.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
    }

    private static BlockPos porta(ServerPlayer p) {
        for (BlockPos b : BlockPos.withinManhattan(p.blockPosition(), 10, 3, 10)) {
            BlockState s = p.level().getBlockState(b);
            if (s.getBlock() instanceof DoorBlock && s.getValue(DoorBlock.HALF) == DoubleBlockHalf.LOWER) return b.immutable();
        }
        return null;
    }

    private static boolean livre(ServerLevel l, BlockPos b) {
        return l.getBlockState(b.below()).isFaceSturdy(l, b.below(), Direction.UP)
                && l.getBlockState(b).getCollisionShape(l, b).isEmpty()
                && l.getBlockState(b.above()).getCollisionShape(l, b.above()).isEmpty()
                && l.getBlockState(b.above(2)).getCollisionShape(l, b.above(2)).isEmpty();
    }

    public static boolean executar(ServerPlayer p, String evento) {
        ServerLevel l = p.serverLevel();
        RandomSource r = p.getRandom();
        double ang = r.nextDouble() * Math.PI * 2;
        Mind m = Mind.of(p);
        switch (evento) {
            case "visitante" -> {
                BlockPos d = porta(p);
                if (d == null) return false;
                for (Direction dir : Direction.Plane.HORIZONTAL) {
                    for (int n = 3; n >= 1; n--) {
                        BlockPos fora = d.relative(dir, n);
                        if (l.canSeeSky(fora) && livre(l, fora)) {
                            return criar(p, ModContent.VISITANTE.get(), fora, v -> v.baterEm(d));
                        }
                    }
                }
                return false;
            }
            case "sono" -> {
                for (BlockPos b : BlockPos.withinManhattan(p.blockPosition(), 3, 1, 3)) {
                    if (b.distManhattan(p.blockPosition()) >= 2 && livre(l, b)) {
                        return criar(p, ModContent.VISITANTE.get(), b.immutable(), VisitorEntity::velarSono);
                    }
                }
                return false;
            }
            case "vigia" -> {
                return criar(p, ModContent.VIGIA.get(), superficie(p, 100, ang), v -> {});
            }
            case "imitador" -> {
                BlockPos b = null;
                BlockPos a = BlockPos.containing(Phenomena.atras(p, 14));
                for (int dy = 5; dy >= -5 && b == null; dy--) if (livre(l, a.above(dy))) b = a.above(dy);
                return criar(p, ModContent.IMITADOR.get(), b, v -> {});
            }
            case "andarilho" -> {
                BlockPos b = superficie(p, 90, ang);
                // caminha em tangente: passa pelo jogador sem vir na direção dele
                return criar(p, ModContent.ANDARILHO.get(), b,
                        v -> v.rumo(-Math.sin(ang) - Math.cos(ang) * 0.3, Math.cos(ang) - Math.sin(ang) * 0.3));
            }
            case "silencio" -> {
                Network.silencio(p, 20 * (30 + r.nextInt(60)));
                m.add(Mind.VIGILIA, 8);
                return true;
            }
            case "invasao" -> {
                BlockPos d = porta(p);
                if (d != null && Config.PORTAS.get()) {
                    BlockState s = l.getBlockState(d);
                    ((DoorBlock) s.getBlock()).setOpen(null, l, s, d, true);
                }
                for (int i = 0; i < 20; i++) {
                    BlockPos b = p.blockPosition().offset(r.nextInt(11) - 5, r.nextInt(3) - 1, r.nextInt(11) - 5);
                    BlockState marca = ModContent.MARCA.get().defaultBlockState();
                    if (b.distSqr(p.blockPosition()) > 6 && l.getBlockState(b).isAir()
                            && l.getBlockState(b.below()).isFaceSturdy(l, b.below(), Direction.UP)) {
                        l.setBlockAndUpdate(b, marca);
                        Phenomena.som(p, ModContent.ESTALO.get(), b.getCenter().add(0, 3, 0), 0.8f, 0.6f);
                        m.add(Mind.VIGILIA, 6);
                        return true;
                    }
                }
                return false;
            }
            case "infestacao" -> {
                if (!Config.INFESTACAO.get()) return false;
                BlockPos b = p.blockPosition().offset(r.nextInt(33) - 16, -14 - r.nextInt(10), r.nextInt(33) - 16);
                if (b.getY() <= l.getMinBuildHeight() + 5 || !l.isLoaded(b)
                        || !l.getBlockState(b).is(net.minecraft.tags.BlockTags.BASE_STONE_OVERWORLD)) return false;
                l.setBlockAndUpdate(b, ModContent.CARNE.get().defaultBlockState());
                return true;
            }
            case "transmissao" -> {
                if (!p.getInventory().contains(ModContent.RADIO_ITEM.get().getDefaultInstance())) return false;
                Phenomena.som(p, ModContent.RADIO.get(), p.position(), 0.8f, 0.8f);
                RadioItem.transmitir(p, false);
                return true;
            }
            default -> {
                Phenomena.aleatorio(p);
                return true;
            }
        }
    }

    // ---- o Eco aprende com você ----
    @SubscribeEvent
    public static void minerou(BlockEvent.BreakEvent e) {
        if (e.getPlayer() instanceof ServerPlayer p) {
            MimicEntity.ouvir(p, e.getState().getSoundType().getBreakSound(), 0.8f);
        }
    }

    @SubscribeEvent
    public static void colocou(BlockEvent.EntityPlaceEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) {
            MimicEntity.ouvir(p, e.getPlacedBlock().getSoundType().getPlaceSound(), 0.8f);
        }
    }

    @SubscribeEvent
    public static void usou(PlayerInteractEvent.RightClickBlock e) {
        if (e.getEntity() instanceof ServerPlayer p && p.level().getBlockState(e.getPos()).getBlock() instanceof DoorBlock) {
            MimicEntity.ouvir(p, net.minecraft.sounds.SoundEvents.WOODEN_DOOR_OPEN, 1f);
        }
    }

    @SubscribeEvent
    public static void saiu(PlayerEvent.PlayerLoggedOutEvent e) {
        MimicEntity.esquecer(e.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void comandos(RegisterCommandsEvent e) {
        e.getDispatcher().register(Commands.literal("tormento").requires(s -> s.hasPermission(2))
                .then(Commands.literal("estado").executes(c -> {
                    String t = Mind.of(c.getSource().getPlayerOrException()).toString();
                    c.getSource().sendSuccess(() -> Component.literal(t), false);
                    return 1;
                }))
                .then(Commands.literal("evento").then(Commands.argument("nome", StringArgumentType.word())
                        .suggests((c, b) -> net.minecraft.commands.SharedSuggestionProvider.suggest(EVENTOS, b))
                        .executes(c -> {
                            String nome = StringArgumentType.getString(c, "nome");
                            boolean ok = EVENTOS.contains(nome) && executar(c.getSource().getPlayerOrException(), nome);
                            c.getSource().sendSuccess(() -> Component.literal(ok ? "..." : "Nada respondeu (condições não atendidas)."), false);
                            return ok ? 1 : 0;
                        }))));
    }
}
