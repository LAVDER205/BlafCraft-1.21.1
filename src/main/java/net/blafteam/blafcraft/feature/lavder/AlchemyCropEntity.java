package net.blafteam.blafcraft.feature.lavder;

import net.blafteam.blafcraft.social.SocialData;
import net.blafteam.blafcraft.sound.AbilitySounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import java.util.UUID;

public final class AlchemyCropEntity extends BlockEntity {
    private UUID owner;
    private int growingTicks;

    public AlchemyCropEntity(BlockPos pos, BlockState state) {
        super(GardenRegistry.CROP_ENTITY.get(), pos, state);
    }

    public void setOwner(UUID player) { owner = player; setChanged(); }

    public boolean mayTend(ServerPlayer player) {
        return owner != null && (owner.equals(player.getUUID())
                || SocialData.get(player.serverLevel().getServer()).sameFaction(owner, player.getUUID()));
    }

    public static void tick(Level level, BlockPos pos, BlockState state, AlchemyCropEntity plant) {
        if (!level.getBlockState(pos.below()).is(Blocks.FARMLAND)) {
            level.removeBlock(pos, false);
            return;
        }
        int stage = state.getValue(AlchemyCropBlock.STAGE);
        if (stage == 1 || stage == 3 || level.getRawBrightness(pos, 0) < 9) return;
        GardenCrop crop = ((AlchemyCropBlock) state.getBlock()).crop;
        if (crop == GardenCrop.AQUATIC && !hasWater(level, pos)) return;
        // Растут только загруженные растения. Прогресс сохраняется вместе с блоком.
        int duration = stage == 0 ? LavderBalance.GARDEN_FIRST_TICKS : LavderBalance.GARDEN_SECOND_TICKS;
        if (++plant.growingTicks >= duration) {
            plant.growingTicks = 0;
            level.setBlock(pos, state.setValue(AlchemyCropBlock.STAGE, stage + 1), 3);
        }
        if (level.getGameTime() % 20 == 0) plant.setChanged();
    }

    private static boolean hasWater(Level level, BlockPos pos) {
        for (BlockPos nearby : BlockPos.betweenClosed(pos.offset(-1, -1, -1), pos.offset(1, 0, 1))) {
            if (level.getFluidState(nearby).is(net.minecraft.tags.FluidTags.WATER)) return true;
        }
        return false;
    }

    public boolean interact(Player rawPlayer, InteractionHand hand) {
        if (!(rawPlayer instanceof ServerPlayer player) || level == null || player.isSpectator() || isRemoved()
                || level.getBlockEntity(worldPosition) != this) return false;
        if (!mayTend(player)) {
            tell(player, "Уход доступен владельцу и его фракции");
            return true;
        }
        BlockState state = getBlockState();
        GardenCrop crop = ((AlchemyCropBlock) state.getBlock()).crop;
        int stage = state.getValue(AlchemyCropBlock.STAGE);
        if (stage == 3) {
            give(player, new ItemStack(crop.primaryHarvest(), LavderBalance.GARDEN_YIELD));
            if (crop == GardenCrop.SILVER) give(player, new ItemStack(GardenRegistry.FIBER.get(), 2));
            if (player.getRandom().nextInt(10) == 0) {
                var bonus = switch (player.getRandom().nextInt(4)) {
                    case 0 -> Items.SUGAR;
                    case 1 -> Items.REDSTONE;
                    case 2 -> Items.GLOWSTONE_DUST;
                    default -> Items.SPIDER_EYE;
                };
                give(player, new ItemStack(bonus));
            }
            // Сбор завершает цикл. onRemove вернёт ровно одно семя для новой посадки.
            level.removeBlock(worldPosition, false);
            AbilitySounds.play(player, SoundEvents.CROP_BREAK, 0.5F, 1.2F);
            return true;
        }
        if (stage != 1) {
            tell(player, stage == 0 ? "Росток растёт. Нужен свет 9+" : "Ухоженное растение созревает");
            return true;
        }
        ItemStack held = player.getItemInHand(hand);
        boolean aquatic = crop == GardenCrop.AQUATIC;
        if (aquatic ? !held.is(Items.WATER_BUCKET) : !held.is(Items.BONE_MEAL)) {
            tell(player, crop.careLabel());
            return true;
        }
        if (!player.hasInfiniteMaterials()) {
            if (aquatic) player.setItemInHand(hand, new ItemStack(Items.BUCKET));
            else held.shrink(1);
        }
        level.setBlock(worldPosition, state.setValue(AlchemyCropBlock.STAGE, 2), 3);
        growingTicks = 0;
        setChanged();
        if (level instanceof ServerLevel server) server.sendParticles(ParticleTypes.HAPPY_VILLAGER,
                worldPosition.getX() + 0.5, worldPosition.getY() + 0.5, worldPosition.getZ() + 0.5, 5, 0.2, 0.2, 0.2, 0);
        AbilitySounds.play(player, aquatic ? SoundEvents.BUCKET_EMPTY : SoundEvents.BONE_MEAL_USE, 0.5F, 1);
        return true;
    }

    private static void give(ServerPlayer player, ItemStack stack) {
        if (!player.getInventory().add(stack)) player.drop(stack, false);
    }

    private static void tell(ServerPlayer player, String text) { player.displayClientMessage(Component.literal(text), true); }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (owner != null) tag.putUUID("Owner", owner);
        tag.putInt("GrowingTicks", growingTicks);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        owner = tag.hasUUID("Owner") ? tag.getUUID("Owner") : null;
        growingTicks = Math.max(0, tag.getInt("GrowingTicks"));
    }
}
