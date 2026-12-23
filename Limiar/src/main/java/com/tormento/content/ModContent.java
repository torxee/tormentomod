package com.tormento.content;

import com.tormento.Tormento;
import com.tormento.entity.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CarpetBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModContent {
    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, Tormento.ID);
    private static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(Registries.SOUND_EVENT, Tormento.ID);
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, Tormento.ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, Tormento.ID);

    public static final RegistryObject<EntityType<VisitorEntity>> VISITANTE = entity("visitante",
            EntityType.Builder.of(VisitorEntity::new, MobCategory.MONSTER).sized(0.7f, 2.9f));
    public static final RegistryObject<EntityType<WatcherEntity>> VIGIA = entity("vigia",
            EntityType.Builder.of(WatcherEntity::new, MobCategory.MISC).sized(1.0f, 7.0f));
    public static final RegistryObject<EntityType<MimicEntity>> IMITADOR = entity("imitador",
            EntityType.Builder.of(MimicEntity::new, MobCategory.MONSTER).sized(0.9f, 1.4f));
    public static final RegistryObject<EntityType<WalkerEntity>> ANDARILHO = entity("andarilho",
            EntityType.Builder.of(WalkerEntity::new, MobCategory.MISC).sized(8.0f, 30.0f).fireImmune());

    public static final RegistryObject<SoundEvent> BATIDA = sound("batida");
    public static final RegistryObject<SoundEvent> SUSSURRO = sound("sussurro");
    public static final RegistryObject<SoundEvent> RESPIRACAO = sound("respiracao");
    public static final RegistryObject<SoundEvent> PASSO_COLOSSAL = sound("passo_colossal");
    public static final RegistryObject<SoundEvent> LAMENTO = sound("lamento");
    public static final RegistryObject<SoundEvent> ESTALO = sound("estalo");
    public static final RegistryObject<SoundEvent> RADIO = sound("radio");
    public static final RegistryObject<SoundEvent> SOCORRO = sound("socorro");

    public static final RegistryObject<Block> CARNE = BLOCKS.register("carne_latente", () -> new InfestationBlock(
            BlockBehaviour.Properties.of().strength(1.5f).sound(SoundType.SCULK).randomTicks()));
    public static final RegistryObject<Block> MARCA = BLOCKS.register("marca_de_mao", () -> new CarpetBlock(
            BlockBehaviour.Properties.of().instabreak().noCollission().noOcclusion().sound(SoundType.SLIME_BLOCK)));

    public static final RegistryObject<Item> CARNE_ITEM = ITEMS.register("carne_latente",
            () -> new BlockItem(CARNE.get(), new Item.Properties()));
    public static final RegistryObject<Item> RADIO_ITEM = ITEMS.register("radio",
            () -> new RadioItem(new Item.Properties().stacksTo(1)));

    private static <T extends net.minecraft.world.entity.Entity> RegistryObject<EntityType<T>> entity(String name, EntityType.Builder<T> b) {
        return ENTITIES.register(name, () -> b.clientTrackingRange(16).updateInterval(2).build(name));
    }

    private static RegistryObject<SoundEvent> sound(String name) {
        return SOUNDS.register(name, () -> SoundEvent.createVariableRangeEvent(new ResourceLocation(Tormento.ID, name)));
    }

    public static void register(IEventBus bus) {
        ENTITIES.register(bus);
        SOUNDS.register(bus);
        BLOCKS.register(bus);
        ITEMS.register(bus);
        bus.addListener((EntityAttributeCreationEvent e) -> {
            e.put(VISITANTE.get(), HorrorEntity.attributes().build());
            e.put(VIGIA.get(), HorrorEntity.attributes().build());
            e.put(IMITADOR.get(), HorrorEntity.attributes().build());
            e.put(ANDARILHO.get(), HorrorEntity.attributes().build());
        });
        bus.addListener((BuildCreativeModeTabContentsEvent e) -> {
            if (e.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
                e.accept(RADIO_ITEM);
                e.accept(CARNE_ITEM);
            }
        });
    }
}
