package net.blafteam.blafcraft.feature.lavder;

import com.mojang.authlib.GameProfile;
import net.blafteam.blafcraft.component.ModAttachments;
import net.blafteam.blafcraft.social.SocialData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;
import java.util.UUID;

@GameTestHolder("blafcraft")
@PrefixGameTestTemplate(false)
public final class GardenGameTests {
    @GameTest(template = "alchemy_empty")
    public static void careAndHarvest(GameTestHelper helper) {
        var level = helper.getLevel();
        level.setDayTime(6000);
        var owner = new FakePlayer(level, new GameProfile(UUID.randomUUID(), "GardenOwner"));
        owner.setData(ModAttachments.CHARACTER_ID.get(), "lavder");
        var ally = new FakePlayer(level, new GameProfile(UUID.randomUUID(), "GardenAlly"));
        var outsider = new FakePlayer(level, new GameProfile(UUID.randomUUID(), "GardenOutsider"));
        var social = SocialData.get(level.getServer());
        String faction = "garden_" + owner.getUUID().toString().substring(0, 8);
        social.createFaction(faction, "Garden");
        social.join(faction, owner.getUUID(), "Owner", true);
        social.join(faction, ally.getUUID(), "Ally", false);

        BlockPos pos = helper.absolutePos(new BlockPos(1, 2, 1));
        level.setBlock(pos.below(), Blocks.FARMLAND.defaultBlockState(), 3);
        level.setBlock(pos, GardenRegistry.CROPS.get(GardenCrop.CRIMSON).get().defaultBlockState(), 3);
        var crop = (AlchemyCropEntity) level.getBlockEntity(pos);
        crop.setOwner(owner.getUUID());
        for (int i = 0; i < LavderBalance.GARDEN_FIRST_TICKS; i++) AlchemyCropEntity.tick(level, pos, level.getBlockState(pos), crop);
        helper.assertValueEqual(level.getBlockState(pos).getValue(AlchemyCropBlock.STAGE), 1, "crop reaches care stage");
        for (int i = 0; i < 500; i++) AlchemyCropEntity.tick(level, pos, level.getBlockState(pos), crop);
        helper.assertValueEqual(level.getBlockState(pos).getValue(AlchemyCropBlock.STAGE), 1, "waiting does not bypass care");
        outsider.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BONE_MEAL));
        crop.interact(outsider, InteractionHand.MAIN_HAND);
        helper.assertValueEqual(level.getBlockState(pos).getValue(AlchemyCropBlock.STAGE), 1, "outsider cannot tend");
        ally.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BONE_MEAL, 2));
        crop.interact(ally, InteractionHand.MAIN_HAND);
        helper.assertValueEqual(level.getBlockState(pos).getValue(AlchemyCropBlock.STAGE), 2, "faction member can tend");
        for (int i = 0; i < LavderBalance.GARDEN_SECOND_TICKS; i++) AlchemyCropEntity.tick(level, pos, level.getBlockState(pos), crop);
        helper.assertValueEqual(level.getBlockState(pos).getValue(AlchemyCropBlock.STAGE), 3, "crop ripens after care");
        crop.interact(ally, InteractionHand.MAIN_HAND);
        helper.assertTrue(level.isEmptyBlock(pos), "harvest ends growth cycle");
        int yield = ally.getInventory().items.stream().filter(stack -> stack.is(Items.NETHER_WART)).mapToInt(ItemStack::getCount).sum();
        helper.assertValueEqual(yield, LavderBalance.GARDEN_YIELD, "harvest given once");
        crop.interact(ally, InteractionHand.MAIN_HAND);
        int after = ally.getInventory().items.stream().filter(stack -> stack.is(Items.NETHER_WART)).mapToInt(ItemStack::getCount).sum();
        helper.assertValueEqual(after, yield, "stale crop cannot be harvested twice");
        int seeds = level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(2)).stream()
                .filter(entity -> entity.getItem().is(GardenCrop.CRIMSON.seed())).mapToInt(entity -> entity.getItem().getCount()).sum();
        helper.assertValueEqual(seeds, 1, "exactly one seed returned");
        social.deleteFaction(faction);
        helper.succeed();
    }

    @GameTest(template = "alchemy_empty")
    public static void differentArmorEffects(GameTestHelper helper) {
        var level = helper.getLevel();
        var attacker = new FakePlayer(level, new GameProfile(UUID.randomUUID(), "ArmorAttacker"));
        var defender = new Cow(EntityType.COW, level);
        defender.setPos(helper.absoluteVec(new Vec3(1, 1, 1)));
        level.addFreshEntity(defender);
        ItemStack chest = AlchemyRecipes.workshop(2, new ItemStack(Items.IRON_CHESTPLATE),
                PotionContents.createItemStack(Items.POTION, Potions.REGENERATION));
        ItemStack helmet = AlchemyRecipes.workshop(2, new ItemStack(Items.IRON_HELMET),
                PotionContents.createItemStack(Items.POTION, Potions.SWIFTNESS));
        defender.setItemSlot(EquipmentSlot.CHEST, chest);
        defender.setItemSlot(EquipmentSlot.HEAD, helmet);
        defender.hurt(attacker.damageSources().playerAttack(attacker), 1);
        helper.assertTrue(defender.hasEffect(net.minecraft.world.effect.MobEffects.REGENERATION)
                && defender.hasEffect(net.minecraft.world.effect.MobEffects.MOVEMENT_SPEED), "two distinct armor effects activate together");
        helper.assertValueEqual(chest.get(Coating.TYPE.get()).charges(), LavderBalance.ARMOR_CHARGES - 1, "first effect charged");
        helper.assertValueEqual(helmet.get(Coating.TYPE.get()).charges(), LavderBalance.ARMOR_CHARGES - 1, "second effect charged");
        defender.invulnerableTime = 0;
        defender.hurt(attacker.damageSources().playerAttack(attacker), 1);
        helper.assertValueEqual(chest.get(Coating.TYPE.get()).charges(), LavderBalance.ARMOR_CHARGES - 1, "per-effect cooldown");
        defender.discard();
        helper.succeed();
    }

    @GameTest(template = "alchemy_empty")
    public static void guideAndSeedRecipes(GameTestHelper helper) {
        var recipe = new AlchemyGuideRecipe(CraftingBookCategory.MISC);
        var input = CraftingInput.of(2, 1, List.of(new ItemStack(Items.BOOK), new ItemStack(Items.GLASS_BOTTLE)));
        helper.assertTrue(recipe.matches(input, helper.getLevel()), "guide has an ordinary crafting recipe");
        var guide = recipe.assemble(input, helper.getLevel().registryAccess());
        var content = guide.get(DataComponents.WRITTEN_BOOK_CONTENT);
        helper.assertTrue(content != null && content.pages().size() > 40, "guide is detailed");
        var encoded = net.minecraft.world.item.component.WrittenBookContent.CODEC.encodeStart(net.minecraft.nbt.NbtOps.INSTANCE, content);
        helper.assertTrue(encoded.isSuccess(), "guide serializes");
        String text = content.pages().stream().map(page -> page.raw().getString()).collect(java.util.stream.Collectors.joining("\n"));
        for (var synthesis : AlchemySupplies.RECIPES) helper.assertTrue(text.contains(synthesis.name().split(" ")[0]), "recipe documented");
        for (GardenCrop crop : GardenCrop.values()) {
            var seedRecipe = AlchemySupplies.RECIPES.stream().filter(synthesis -> synthesis.result() == crop.seed()).findFirst();
            helper.assertTrue(seedRecipe.isPresent(), "every crop has a starting seed recipe");
            helper.assertTrue(seedRecipe.get().ingredients().stream().noneMatch(material -> material.item() == Items.NETHER_WART
                    || material.item() == Items.BLAZE_POWDER), "starting seeds do not require their own harvest");
        }
        net.blafteam.blafcraft.BlafCraft.LOGGER.info("Alchemy guide verified: {} pages", content.pages().size());
        helper.succeed();
    }
}
