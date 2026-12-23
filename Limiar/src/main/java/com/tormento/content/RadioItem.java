package com.tormento.content;

import com.tormento.entity.HorrorEntity;
import com.tormento.mind.Mind;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Rádio: detector imperfeito. O tom da estática sobe quando há algo por perto. */
public class RadioItem extends Item {
    public RadioItem(Properties p) { super(p); }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player instanceof ServerPlayer sp) {
            double perto = level.getEntitiesOfClass(HorrorEntity.class, player.getBoundingBox().inflate(96))
                    .stream().mapToDouble(e -> e.distanceTo(player)).min().orElse(96);
            float pitch = 0.7f + (float) (1.0 - Math.min(perto, 96) / 96.0) * 0.8f;
            level.playSound(null, player.blockPosition(), ModContent.RADIO.get(), SoundSource.PLAYERS, 1f, pitch);
            transmitir(sp, perto < 96);
            player.getCooldowns().addCooldown(this, 100);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    public static void transmitir(ServerPlayer p, boolean presenca) {
        Mind m = Mind.of(p);
        String chave;
        if (presenca) chave = "tormento.radio.perto." + p.getRandom().nextInt(3);
        else if (m.get(Mind.VIGILIA) > 40) chave = "tormento.radio.nome." + p.getRandom().nextInt(3);
        else chave = "tormento.radio.calmo." + p.getRandom().nextInt(3);
        p.sendSystemMessage(Component.translatable(chave, p.getName()).withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
    }
}
