package net.blafteam.blafcraft.feature.lavder;

import net.blafteam.blafcraft.block.ModBlocks;
import net.blafteam.blafcraft.block.entity.ModBlockEntities;
import net.blafteam.blafcraft.item.ModItems;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;

import java.util.EnumMap;
import java.util.function.Supplier;

public final class GardenRegistry {
    public static final DeferredItem<Item> ALCHEMICAL_SLIME = material("alchemical_slime");
    public static final DeferredItem<Item> VENOM_EXTRACT = material("venom_extract");
    public static final DeferredItem<Item> VITAL_SAP = material("vital_sap");
    public static final DeferredItem<Item> FIBER = material("alchemy_fiber");
    public static final DeferredItem<Item> AQUATIC_EXTRACT = material("aquatic_extract");
    public static final EnumMap<GardenCrop, DeferredBlock<AlchemyCropBlock>> CROPS = new EnumMap<>(GardenCrop.class);
    public static final EnumMap<GardenCrop, DeferredItem<BlockItem>> SEEDS = new EnumMap<>(GardenCrop.class);
    public static final Supplier<BlockEntityType<AlchemyCropEntity>> CROP_ENTITY;

    static {
        for (GardenCrop crop : GardenCrop.values()) {
            var block = ModBlocks.BLOCKS.register(crop.id + "_crop", () -> new AlchemyCropBlock(crop,
                    BlockBehaviour.Properties.of().noCollission().strength(0).sound(SoundType.CROP).noLootTable()));
            CROPS.put(crop, block);
            SEEDS.put(crop, ModItems.ITEMS.register(crop.id + "_seed", () -> new BlockItem(block.get(), new Item.Properties()) {
                @Override
                public InteractionResult place(BlockPlaceContext context) {
                    if (context.getPlayer() instanceof ServerPlayer player && !AlchemyLaboratory.isLavder(player)) {
                        player.displayClientMessage(net.minecraft.network.chat.Component.literal("Посадку начинает Лавдер"), true);
                        return InteractionResult.FAIL;
                    }
                    if (context.getPlayer() == null) return InteractionResult.FAIL;
                    return super.place(context);
                }
            }));
        }
        CROP_ENTITY = ModBlockEntities.BLOCK_ENTITIES.register("alchemy_crop",
                () -> BlockEntityType.Builder.of(AlchemyCropEntity::new,
                        CROPS.values().stream().map(Supplier::get).toArray(AlchemyCropBlock[]::new)).build(null));
    }

    private static DeferredItem<Item> material(String id) {
        return ModItems.ITEMS.register(id, () -> new Item(new Item.Properties()));
    }

    public static void register() {}
    private GardenRegistry() {}
}
