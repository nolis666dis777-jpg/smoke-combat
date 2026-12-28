package com.smokearts;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

@Mod(SmokeMod.MODID)
public class SmokeMod {
    public static final String MODID = "smokearts";

    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MODID);
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(MODID);
    public static final DeferredRegister<EntityType<?>> ENTITIES =
            DeferredRegister.create(Registries.ENTITY_TYPE, MODID);

    public static final DeferredItem<Item> PIPE = ITEMS.register("smoke_pipe", () -> new PipeItem());
    public static final DeferredItem<Item> CIGAR = ITEMS.register("cigar",
            () -> new CigarItem(new Item.Properties()));

    public static final DeferredBlock<SmokeBlock> SOLID_SMOKE = BLOCKS.register("solid_smoke",
            () -> new SmokeBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GRAY)
                    .strength(0.6F).sound(SoundType.WOOL).noOcclusion().noLootTable()));

    public static final DeferredHolder<EntityType<?>, EntityType<SmokeSoldier>> SOLDIER =
            ENTITIES.register("smoke_soldier", () -> EntityType.Builder
                    .<SmokeSoldier>of(SmokeSoldier::new, MobCategory.MISC)
                    .sized(0.6F, 1.95F).build("smoke_soldier"));

    public SmokeMod(IEventBus modBus) {
        ITEMS.register(modBus);
        BLOCKS.register(modBus);
        ENTITIES.register(modBus);
        modBus.addListener(SmokeMod::attributes);
        modBus.addListener(SmokeMod::creativeTab);
        NeoForge.EVENT_BUS.addListener(Abilities::onPlayerTick);
        NeoForge.EVENT_BUS.addListener(Abilities::onServerTick);
    }

    private static void attributes(EntityAttributeCreationEvent event) {
        event.put(SOLDIER.get(), SmokeSoldier.createAttributes().build());
    }

    private static void creativeTab(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.COMBAT) {
            event.accept(PIPE.get());
            event.accept(CIGAR.get());
        }
    }
}
