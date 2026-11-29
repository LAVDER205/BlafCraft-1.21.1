package net.blafteam.blafcraft.feature.lavder;

import com.mojang.authlib.GameProfile;
import java.util.UUID;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.blafteam.blafcraft.component.ModAttachments;
import net.blafteam.blafcraft.effect.ModEffects;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("blafcraft")
@PrefixGameTestTemplate(false)
public final class AlchemyGameTests {
    @GameTest(template = "alchemy_empty")
    public static void brewingAndCoatings(GameTestHelper helper) {
        var water = PotionContents.createItemStack(Items.POTION, Potions.WATER);
        var awkward = AlchemyRecipes.brew(helper.getLevel(), water, new ItemStack(Items.NETHER_WART));
        helper.assertTrue(awkward.get(DataComponents.POTION_CONTENTS).is(Potions.AWKWARD), "water + wart");
        var speed = AlchemyRecipes.brew(helper.getLevel(), awkward, new ItemStack(Items.SUGAR));
        var stronger = AlchemyRecipes.brew(helper.getLevel(), speed, new ItemStack(Items.GLOWSTONE_DUST));
        var strongest = AlchemyRecipes.brew(helper.getLevel(), stronger, new ItemStack(Items.GLOWSTONE_DUST));
        helper.assertValueEqual(AlchemyRecipes.effects(strongest.get(DataComponents.POTION_CONTENTS)).getFirst().getAmplifier(), 2, "speed III");
        helper.assertTrue(AlchemyRecipes.brew(helper.getLevel(), strongest, new ItemStack(Items.GLOWSTONE_DUST)).isEmpty(), "cannot exceed cap");
        helper.assertTrue(AlchemyRecipes.brew(helper.getLevel(), strongest, new ItemStack(Items.REDSTONE)).isEmpty(), "strong and extended exclude each other");
        var splash = AlchemyRecipes.brew(helper.getLevel(), strongest, new ItemStack(Items.GUNPOWDER));
        helper.assertTrue(splash.is(Items.SPLASH_POTION), "custom potion can be thrown");
        var poison = PotionContents.createItemStack(Items.POTION, Potions.POISON);
        var coated = AlchemyRecipes.workshop(2, new ItemStack(Items.IRON_SWORD), poison);
        helper.assertValueEqual(coated.get(Coating.TYPE.get()).charges(), LavderBalance.WEAPON_CHARGES, "coating charges");
        helper.assertFalse(coated.isEmpty(), "weapon can be coated");
        helper.succeed();
    }

    @GameTest(template = "alchemy_empty")
    public static void inventoryAndTransactions(GameTestHelper helper) {
        var player = new FakePlayer(helper.getLevel(), new GameProfile(UUID.randomUUID(), "AlchemyTest"));
        player.setData(ModAttachments.CHARACTER_ID.get(), "lavder");
        var state = AlchemyLaboratory.data(player);
        state.inventory.setStackInSlot(5, new ItemStack(Items.ARROW, 16));
        state.inventory.setStackInSlot(6, PotionContents.createItemStack(Items.POTION, Potions.POISON));
        var menu = new AlchemyMenu(1, player.getInventory(), state);
        helper.assertTrue(menu.clickMenuButton(player, 1), "select arrow tab");
        helper.assertTrue(menu.clickMenuButton(player, 10), "craft arrow batch");
        helper.assertValueEqual(state.inventory.getStackInSlot(7).getCount(), 8, "eight tipped arrows");
        helper.assertValueEqual(state.inventory.getStackInSlot(5).getCount(), 8, "exactly eight arrows consumed");
        helper.assertTrue(state.inventory.getStackInSlot(6).isEmpty(), "potion consumed");
        helper.assertFalse(menu.clickMenuButton(player, 10), "output cannot be crafted twice");

        state.inventory.setStackInSlot(0, PotionContents.createItemStack(Items.POTION, Potions.WATER));
        state.inventory.setStackInSlot(3, new ItemStack(Items.NETHER_WART));
        state.inventory.setStackInSlot(4, new ItemStack(Items.BLAZE_POWDER));
        menu.clickMenuButton(player, 0);
        helper.assertTrue(menu.slots.get(0).mayPickup(player), "bottle is accessible before brewing");
        helper.assertTrue(AlchemyLaboratory.start(player), "begin brew");
        helper.assertFalse(menu.slots.get(0).mayPickup(player), "active brewing locks bottles");
        var loaded = new LavderData();
        loaded.deserializeNBT(helper.getLevel().registryAccess(), state.serializeNBT(helper.getLevel().registryAccess()));
        helper.assertValueEqual(loaded.brewRemaining, LavderBalance.BREW_TICKS, "saved brew progress");
        helper.assertValueEqual(loaded.inventory.getStackInSlot(7).getCount(), 8, "saved output");
        for (int i = 0; i < LavderBalance.BREW_TICKS; i++) {
            AlchemyLaboratory.tick(new net.neoforged.neoforge.event.tick.PlayerTickEvent.Post(player));
        }
        helper.assertTrue(state.inventory.getStackInSlot(0).get(DataComponents.POTION_CONTENTS).is(Potions.AWKWARD),
                "closed laboratory completes brewing");
        helper.assertTrue(state.inventory.getStackInSlot(3).isEmpty(), "one ingredient consumed on completion");
        player.setData(ModAttachments.CHARACTER_ID.get(), "none");
        helper.assertFalse(menu.clickMenuButton(player, 10), "other character cannot use laboratory");
        helper.succeed();
    }

    @GameTest(template = "alchemy_empty")
    public static void coatingTriggers(GameTestHelper helper) {
        var player = new FakePlayer(helper.getLevel(), new GameProfile(UUID.randomUUID(), "CoatingTest"));
        var target = new net.minecraft.world.entity.animal.Cow(net.minecraft.world.entity.EntityType.COW, helper.getLevel());
        target.setPos(helper.absoluteVec(new net.minecraft.world.phys.Vec3(1, 1, 1)));
        helper.getLevel().addFreshEntity(target);
        var poison = PotionContents.createItemStack(Items.POTION, Potions.POISON);
        ItemStack weapon = AlchemyRecipes.workshop(2, new ItemStack(Items.IRON_SWORD), poison);
        player.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND, weapon);
        helper.assertTrue(target.hurt(player.damageSources().playerAttack(player), 1), "successful melee hit");
        helper.assertTrue(target.hasEffect(MobEffects.POISON), "coating applies poison");
        helper.assertValueEqual(weapon.get(Coating.TYPE.get()).charges(), LavderBalance.WEAPON_CHARGES - 1, "one weapon charge");
        target.invulnerableTime = 0;
        target.hurt(player.damageSources().playerAttack(player), 1);
        helper.assertValueEqual(weapon.get(Coating.TYPE.get()).charges(), LavderBalance.WEAPON_CHARGES - 1, "coating cooldown");

        var defender = new net.minecraft.world.entity.animal.Cow(net.minecraft.world.entity.EntityType.COW, helper.getLevel());
        defender.setPos(helper.absoluteVec(new net.minecraft.world.phys.Vec3(2, 1, 1)));
        var regeneration = PotionContents.createItemStack(Items.POTION, Potions.REGENERATION);
        ItemStack chest = AlchemyRecipes.workshop(2, new ItemStack(Items.IRON_CHESTPLATE), regeneration);
        ItemStack helmet = AlchemyRecipes.workshop(2, new ItemStack(Items.IRON_HELMET), regeneration);
        defender.setItemSlot(net.minecraft.world.entity.EquipmentSlot.CHEST, chest);
        defender.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD, helmet);
        helper.getLevel().addFreshEntity(defender);
        helper.assertTrue(defender.hurt(player.damageSources().playerAttack(player), 1), "armor hit");
        helper.assertTrue(defender.hasEffect(MobEffects.REGENERATION), "protective armor effect");
        int charges = chest.get(Coating.TYPE.get()).charges() + helmet.get(Coating.TYPE.get()).charges();
        helper.assertValueEqual(charges, 2 * LavderBalance.ARMOR_CHARGES - 1, "one response for full armor set");
        target.discard();
        defender.discard();
        helper.succeed();
    }

    @GameTest(template = "alchemy_empty")
    public static void stimulantCosts(GameTestHelper helper) {
        var player = new FakePlayer(helper.getLevel(), new GameProfile(UUID.randomUUID(), "AlchemyTest"));
        player.setData(ModAttachments.CHARACTER_ID.get(), "lavder");
        helper.assertTrue(LavderController.start(player, StimKind.STRENGTH), "stimulator starts");
        var state = AlchemyLaboratory.data(player);
        helper.assertFalse(LavderController.start(player, StimKind.SPEED), "cannot stack stimulants");
        LavderController.cast(player);
        helper.assertValueEqual(state.stimulantTicks, LavderBalance.STIM_DURATION - LavderBalance.ACTIVE_COST, "active costs eight seconds");
        helper.assertTrue(player.hasEffect(MobEffects.DAMAGE_BOOST), "active preserves stimulant buff");
        player.removeEffect(MobEffects.DAMAGE_BOOST);
        LavderController.tick(new net.neoforged.neoforge.event.tick.PlayerTickEvent.Post(player));
        helper.assertValueEqual(state.sicknessTicks, LavderBalance.SICKNESS_DURATION, "removing buff starts vulnerability");
        player.removeEffect(ModEffects.POTION_SICKNESS_EFFECT);
        helper.assertTrue(player.hasEffect(ModEffects.POTION_SICKNESS_EFFECT), "milk cannot bypass vulnerability");
        helper.assertTrue(player.addEffect(new net.minecraft.world.effect.MobEffectInstance(MobEffects.MOVEMENT_SPEED, 100, 0)),
                "ordinary potions remain usable during sickness");
        int remaining = state.stimulantTicks;
        LavderController.cast(player);
        helper.assertValueEqual(state.stimulantTicks, remaining, "cooldown prevents repeat payment");
        helper.succeed();
    }
}
