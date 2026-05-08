package dev.stevestorey.charlottetnt;

import com.mojang.logging.LogUtils;
import dev.stevestorey.charlottetnt.block.MansionTntBlock;
import dev.stevestorey.charlottetnt.block.MegaTntBlock;
import dev.stevestorey.charlottetnt.entity.PrimedMansionTnt;
import dev.stevestorey.charlottetnt.entity.PrimedMegaTnt;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.slf4j.Logger;

@Mod(CharlotteTnt.MODID)
public class CharlotteTnt {
    public static final String MODID = "charlottetnt";
    public static final Logger LOGGER = LogUtils.getLogger();

    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MODID);
    public static final DeferredRegister<EntityType<?>> ENTITY_TYPES =
            DeferredRegister.create(Registries.ENTITY_TYPE, MODID);
    public static final DeferredRegister<CreativeModeTab> CREATIVE_MODE_TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MODID);

    // ----- MegaTNT -----
    public static final DeferredBlock<MegaTntBlock> MEGA_TNT = BLOCKS.registerBlock(
            "mega_tnt",
            MegaTntBlock::new,
            () -> BlockBehaviour.Properties.ofFullCopy(Blocks.TNT)
    );

    public static final DeferredItem<BlockItem> MEGA_TNT_ITEM = ITEMS.registerSimpleBlockItem(MEGA_TNT);

    public static final DeferredHolder<EntityType<?>, EntityType<PrimedMegaTnt>> PRIMED_MEGA_TNT = ENTITY_TYPES.register(
            "primed_mega_tnt",
            () -> EntityType.Builder.<PrimedMegaTnt>of(PrimedMegaTnt::new, MobCategory.MISC)
                    .fireImmune()
                    .sized(0.98F, 0.98F)
                    .clientTrackingRange(10)
                    .updateInterval(10)
                    .build(ResourceKey.create(Registries.ENTITY_TYPE,
                            Identifier.fromNamespaceAndPath(MODID, "primed_mega_tnt")))
    );

    // ----- MansionTNT -----
    public static final DeferredBlock<MansionTntBlock> MANSION_TNT = BLOCKS.registerBlock(
            "mansion_tnt",
            MansionTntBlock::new,
            () -> BlockBehaviour.Properties.ofFullCopy(Blocks.TNT)
    );

    public static final DeferredItem<BlockItem> MANSION_TNT_ITEM = ITEMS.registerSimpleBlockItem(MANSION_TNT);

    public static final DeferredHolder<EntityType<?>, EntityType<PrimedMansionTnt>> PRIMED_MANSION_TNT = ENTITY_TYPES.register(
            "primed_mansion_tnt",
            () -> EntityType.Builder.<PrimedMansionTnt>of(PrimedMansionTnt::new, MobCategory.MISC)
                    .fireImmune()
                    .sized(0.98F, 0.98F)
                    .clientTrackingRange(10)
                    .updateInterval(10)
                    .build(ResourceKey.create(Registries.ENTITY_TYPE,
                            Identifier.fromNamespaceAndPath(MODID, "primed_mansion_tnt")))
    );

    // ----- Creative tab -----
    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> CHARLOTTE_TAB =
            CREATIVE_MODE_TABS.register("charlotte_tab", () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup." + MODID))
                    .withTabsBefore(CreativeModeTabs.COMBAT)
                    .icon(() -> MEGA_TNT_ITEM.get().getDefaultInstance())
                    .displayItems((parameters, output) -> {
                        output.accept(MEGA_TNT_ITEM.get());
                        output.accept(MANSION_TNT_ITEM.get());
                    })
                    .build());

    public CharlotteTnt(IEventBus modEventBus, ModContainer modContainer) {
        BLOCKS.register(modEventBus);
        ITEMS.register(modEventBus);
        ENTITY_TYPES.register(modEventBus);
        CREATIVE_MODE_TABS.register(modEventBus);

        LOGGER.info("Charlotte's TNT loaded.");
    }
}
