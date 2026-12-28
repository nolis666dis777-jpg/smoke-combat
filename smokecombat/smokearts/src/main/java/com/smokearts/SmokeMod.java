package com.smokearts;

import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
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
            () -> new CigarItem(new Item.Properties(), 60));
    public static final DeferredItem<Item> CIGARETTE = ITEMS.register("cigarette",
            () -> new CigarItem(new Item.Properties(), 35));

    public static final DeferredItem<Item> BLACK_LUNG = ITEMS.register("black_lung",
            () -> new BlackLungItem(new Item.Properties().stacksTo(1).fireResistant()));
    public static final DeferredItem<Item> RING = ITEMS.register("command_ring",
            () -> new CommandRingItem(new Item.Properties().stacksTo(1)));
    public static final DeferredRegister<ParticleType<?>> PARTICLES =
            DeferredRegister.create(Registries.PARTICLE_TYPE, MODID);
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> WISP =
            PARTICLES.register("wisp", () -> new SimpleParticleType(false));

    public static final DeferredBlock<SmokeBlock> SOLID_SMOKE = BLOCKS.register("solid_smoke",
            () -> new SmokeBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GRAY)
                    .strength(0.6F).sound(SoundType.WOOL).noOcclusion().noLootTable()));

    public static final DeferredHolder<EntityType<?>, EntityType<SmokeSoldier>> SOLDIER =
            ENTITIES.register("smoke_soldier", () -> EntityType.Builder
                    .<SmokeSoldier>of(SmokeSoldier::new, MobCategory.MISC)
                    .sized(0.6F, 1.95F).build("smoke_soldier"));

    public static final DeferredHolder<EntityType<?>, EntityType<SmokeNimbus>> NIMBUS =
            ENTITIES.register("smoke_nimbus", () -> EntityType.Builder
                    .<SmokeNimbus>of(SmokeNimbus::new, MobCategory.MISC)
                    .sized(1.4F, 0.45F).build("smoke_nimbus"));
    public static final DeferredItem<Item> SMOKE_CAKE = ITEMS.register("smoke_cake",
            () -> new SmokeCakeItem(new Item.Properties()));

    public SmokeMod(IEventBus modBus) {
        ITEMS.register(modBus);
        BLOCKS.register(modBus);
        ENTITIES.register(modBus);
        PARTICLES.register(modBus);
        modBus.addListener(Veil::register);
        modBus.addListener(SmokeMod::attributes);
        modBus.addListener(SmokeMod::creativeTab);
        NeoForge.EVENT_BUS.addListener(Abilities::onPlayerTick);
        NeoForge.EVENT_BUS.addListener(Abilities::onServerTick);
        NeoForge.EVENT_BUS.addListener(Powers::onPlayerTick);
        NeoForge.EVENT_BUS.addListener(Powers::onDamage);
        NeoForge.EVENT_BUS.addListener(Progress::commands);
    }

    private static void attributes(EntityAttributeCreationEvent event) {
        event.put(SOLDIER.get(), SmokeSoldier.createAttributes().build());
        event.put(NIMBUS.get(), net.minecraft.world.entity.Mob.createMobAttributes().build());
    }

    private static void creativeTab(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.COMBAT) {
            event.accept(BLACK_LUNG.get());
            event.accept(PIPE.get());
            event.accept(CIGAR.get());
            event.accept(CIGARETTE.get());
            event.accept(SMOKE_CAKE.get());
            event.accept(RING.get());
        }
    }
}
