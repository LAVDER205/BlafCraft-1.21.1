package net.blafteam.blafcraft.feature.lavder;

import net.blafteam.blafcraft.BlafCraft;
import net.blafteam.blafcraft.character.CharacterAssignments;
import net.blafteam.blafcraft.character.CharacterKit;
import net.blafteam.blafcraft.component.ModAttachments;
import net.blafteam.blafcraft.sound.AbilitySounds;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameRules;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

@EventBusSubscriber(modid = BlafCraft.MODID)
public final class AlchemyLaboratory {
    private AlchemyLaboratory() {}

    public static boolean isLavder(ServerPlayer player) {
        return CharacterAssignments.get(player) == CharacterKit.LAVDER;
    }

    public static LavderData data(ServerPlayer player) {
        return player.getData(ModAttachments.LAVDER.get());
    }

    public static boolean hasBrew(ServerPlayer player) {
        var inventory = data(player).inventory;
        ItemStack ingredient = inventory.getStackInSlot(3);
        for (int slot = 0; slot < 3; slot++) {
            if (!AlchemyRecipes.brew(player.level(), inventory.getStackInSlot(slot), ingredient).isEmpty()) return true;
        }
        return false;
    }

    public static boolean start(ServerPlayer player) {
        var state = data(player);
        if (state.brewRemaining > 0 || !hasBrew(player)) return false;
        if (state.fuel == 0) {
            ItemStack powder = state.inventory.getStackInSlot(4);
            if (!powder.is(Items.BLAZE_POWDER)) return false;
            powder.shrink(1);
            state.fuel = LavderBalance.BREWS_PER_FUEL;
        }
        state.fuel--;
        state.brewRemaining = LavderBalance.BREW_TICKS;
        AbilitySounds.play(player, SoundEvents.BREWING_STAND_BREW, 0.5F, 1.1F);
        return true;
    }

    @SubscribeEvent
    public static void tick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !player.isAlive() || !isLavder(player)) return;
        var state = data(player);
        if (!player.isSpectator()) AlchemySupplies.tick(player, state);
        if (state.brewRemaining <= 0 || --state.brewRemaining > 0) return;
        ItemStack reagent = state.inventory.getStackInSlot(3);
        boolean changed = false;
        for (int slot = 0; slot < 3; slot++) {
            ItemStack output = AlchemyRecipes.brew(player.level(), state.inventory.getStackInSlot(slot), reagent);
            if (output.isEmpty()) continue;
            state.inventory.setStackInSlot(slot, output);
            changed = true;
        }
        if (changed) {
            ItemStack used = state.inventory.extractItem(3, 1, false);
            if (used.hasCraftingRemainingItem()) {
                ItemStack remainder = used.getCraftingRemainingItem();
                if (!player.getInventory().add(remainder)) player.drop(remainder, false);
            }
            AbilitySounds.play(player, SoundEvents.BREWING_STAND_BREW, 0.7F, 1.3F);
        }
    }

    @SubscribeEvent
    public static void onDeath(LivingDropsEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !player.hasData(ModAttachments.LAVDER.get())) return;
        var state = data(player);
        state.previousEffect = null;
        state.stimulant = null;
        state.stimulantTicks = state.sicknessTicks = state.strikeTicks = state.leapTicks = state.ramTicks = 0;
        if (player.level().getGameRules().getBoolean(GameRules.RULE_KEEPINVENTORY)) return;
        for (int slot = 0; slot < state.inventory.getSlots(); slot++) {
            ItemStack stack = state.inventory.getStackInSlot(slot);
            if (!stack.isEmpty()) {
                event.getDrops().add(new ItemEntity(player.level(), player.getX(), player.getY(), player.getZ(), stack.copy()));
                state.inventory.setStackInSlot(slot, ItemStack.EMPTY);
            }
        }
        for (int slot = 0; slot < state.supplies.getSlots(); slot++) {
            ItemStack stack = state.supplies.getStackInSlot(slot);
            if (!stack.isEmpty()) event.getDrops().add(new ItemEntity(player.level(), player.getX(), player.getY(), player.getZ(), stack.copy()));
            state.supplies.setStackInSlot(slot, ItemStack.EMPTY);
        }
        state.baseSupplyTicks = state.randomSupplyTicks = 0;
        state.brewRemaining = state.fuel = 0;
    }
}
