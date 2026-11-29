package net.blafteam.blafcraft.feature.lavder;

import com.mojang.authlib.GameProfile;
import net.blafteam.blafcraft.component.ModAttachments;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@GameTestHolder("blafcraft")
@PrefixGameTestTemplate(false)
public final class AlchemySupplyGameTests {
    @GameTest(template = "alchemy_empty")
    public static void partialAndMixedArrows(GameTestHelper helper) {
        var player = new FakePlayer(helper.getLevel(), new GameProfile(UUID.randomUUID(), "ArrowTest"));
        player.setData(ModAttachments.CHARACTER_ID.get(), "lavder");
        var state = AlchemyLaboratory.data(player);
        var menu = new AlchemyMenu(1, player.getInventory(), state);
        menu.clickMenuButton(player, 1);
        var mixed = new ItemStack(Items.POTION);
        var contents = new PotionContents(Optional.empty(), Optional.empty(), List.of(
                new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 200), new MobEffectInstance(MobEffects.POISON, 200)));
        mixed.set(DataComponents.POTION_CONTENTS, contents);
        for (int count : new int[]{1, 3, 7, 8, 12}) {
            state.inventory.setStackInSlot(5, new ItemStack(Items.ARROW, count));
            state.inventory.setStackInSlot(6, mixed.copy());
            state.inventory.setStackInSlot(7, ItemStack.EMPTY);
            helper.assertTrue(menu.clickMenuButton(player, 10), "partial batch is available");
            int made = Math.min(count, 8);
            var result = state.inventory.getStackInSlot(7);
            helper.assertValueEqual(result.getCount(), made, "batch output");
            helper.assertValueEqual(result.get(DataComponents.POTION_CONTENTS), contents, "all positive and negative effects preserved");
            helper.assertValueEqual(state.inventory.getStackInSlot(5).getCount(), count - made, "exact arrow cost");
            helper.assertTrue(state.inventory.getStackInSlot(6).isEmpty(), "one entire potion consumed");
        }
        helper.succeed();
    }

    @GameTest(template = "alchemy_empty")
    public static void twoUpgradePaths(GameTestHelper helper) {
        var speed = PotionContents.createItemStack(Items.POTION, Potions.SWIFTNESS);
        var glowstone = new ItemStack(Items.GLOWSTONE_DUST);
        var redstone = new ItemStack(Items.REDSTONE);
        var second = AlchemyRecipes.brew(helper.getLevel(), speed, glowstone);
        helper.assertTrue(second.get(DataComponents.POTION_CONTENTS).is(Potions.STRONG_SWIFTNESS), "existing vanilla potion reused");
        helper.assertTrue(second.get(DataComponents.CUSTOM_NAME) == null, "vanilla name kept");
        var third = AlchemyRecipes.brew(helper.getLevel(), second, glowstone);
        helper.assertValueEqual(AlchemyRecipes.tier(third), 3, "third strength stage");
        helper.assertFalse(third.getHoverName().getString().contains("Алхимическое"), "no extra name prefix");
        helper.assertTrue(AlchemyRecipes.brew(helper.getLevel(), third, redstone).isEmpty(), "cannot switch strength to duration");

        var extended = AlchemyRecipes.brew(helper.getLevel(), speed, redstone);
        var longest = AlchemyRecipes.brew(helper.getLevel(), extended, redstone);
        helper.assertValueEqual(AlchemyRecipes.tier(longest), 3, "third duration stage");
        helper.assertValueEqual(AlchemyRecipes.effects(longest.get(DataComponents.POTION_CONTENTS)).getFirst().getAmplifier(), 0, "duration keeps base strength");
        helper.assertTrue(AlchemyRecipes.brew(helper.getLevel(), longest, glowstone).isEmpty(), "cannot switch duration to strength");
        var importedLong = PotionContents.createItemStack(Items.POTION, Potions.LONG_SWIFTNESS);
        helper.assertTrue(AlchemyRecipes.brew(helper.getLevel(), importedLong, glowstone).isEmpty(), "imported vanilla long potion respects branch");
        var vision = PotionContents.createItemStack(Items.POTION, Potions.NIGHT_VISION);
        helper.assertTrue(AlchemyRecipes.brew(helper.getLevel(), vision, glowstone).isEmpty(), "no fake strength for night vision");
        helper.assertFalse(AlchemyRecipes.brew(helper.getLevel(), vision, redstone).isEmpty(), "night vision can be extended");
        var harm = PotionContents.createItemStack(Items.POTION, Potions.HARMING);
        helper.assertTrue(AlchemyRecipes.brew(helper.getLevel(), harm, redstone).isEmpty(), "instant effect has no duration upgrade");
        var harmedTwice = AlchemyRecipes.brew(helper.getLevel(), AlchemyRecipes.brew(helper.getLevel(), harm, glowstone), glowstone);
        helper.assertValueEqual(AlchemyRecipes.effects(harmedTwice.get(DataComponents.POTION_CONTENTS)).getFirst().getAmplifier(), 2, "instant damage III");

        // Проверяем каждое ванильное зелье, включая новые составы 1.21 и смешанный состав черепахи.
        net.minecraft.core.registries.BuiltInRegistries.POTION.holders().forEach(holder -> {
            if (!holder.key().location().getNamespace().equals("minecraft") || holder.value().getEffects().isEmpty()) return;
            var bottle = PotionContents.createItemStack(Items.POTION, holder);
            AlchemyRecipes.brew(helper.getLevel(), bottle, glowstone);
            AlchemyRecipes.brew(helper.getLevel(), bottle, redstone);
            helper.assertFalse(AlchemyRecipes.workshop(1, new ItemStack(Items.ARROW), bottle).isEmpty(), "every effect potion can coat arrows");
        });
        helper.succeed();
    }

    @GameTest(template = "alchemy_empty")
    public static void suppliesPersistAndSynthesisPays(GameTestHelper helper) {
        var player = new FakePlayer(helper.getLevel(), new GameProfile(UUID.randomUUID(), "SupplyTest"));
        player.setData(ModAttachments.CHARACTER_ID.get(), "lavder");
        var state = AlchemyLaboratory.data(player);
        for (int i = 0; i < LavderBalance.BASE_SUPPLY_TICKS; i++) AlchemySupplies.tick(player, state);
        helper.assertValueEqual(state.supplies.getStackInSlot(0).getCount(), 1, "wart accumulated without ingredients");
        helper.assertValueEqual(state.supplies.getStackInSlot(1).getCount(), 1, "fuel accumulated without ingredients");
        for (int i = 0; i < 20 * LavderBalance.RANDOM_SUPPLY_TICKS; i++) AlchemySupplies.tick(player, state);
        helper.assertValueEqual(state.supplies.getStackInSlot(0).getCount(), 8, "wart storage cap");
        helper.assertValueEqual(state.supplies.getStackInSlot(1).getCount(), 8, "fuel storage cap");
        helper.assertValueEqual(AlchemySupplies.randomCount(state), 3, "random reagents storage cap");
        var restored = new LavderData();
        restored.deserializeNBT(helper.getLevel().registryAccess(), state.serializeNBT(helper.getLevel().registryAccess()));
        helper.assertValueEqual(AlchemySupplies.randomCount(restored), 3, "reagent storage survives save");
        helper.assertValueEqual(restored.supplies.getStackInSlot(0).getCount(), 8, "base storage survives save");
        var recipe = AlchemySupplies.RECIPES.getFirst();
        helper.assertFalse(AlchemySupplies.synthesize(player, recipe), "no free synthesis");
        player.getInventory().add(new ItemStack(Items.SLIME_BALL));
        player.getInventory().add(new ItemStack(Items.SUGAR));
        player.getInventory().add(new ItemStack(Items.LAPIS_LAZULI));
        helper.assertTrue(AlchemySupplies.synthesize(player, recipe), "ghast tear from overworld materials");
        helper.assertTrue(state.inventory.getStackInSlot(7).is(Items.GHAST_TEAR), "synthesis output");
        helper.assertFalse(AlchemySupplies.synthesize(player, recipe), "output cannot duplicate");
        helper.succeed();
    }
    @GameTest(template = "alchemy_empty")
    public static void oldSupplySlotsReturnWithoutLoss(GameTestHelper helper) {
        var player = new FakePlayer(helper.getLevel(), new GameProfile(UUID.randomUUID(), "SupplyMigration"));
        var state = new LavderData();
        state.supplies.setStackInSlot(9, new ItemStack(Items.GHAST_TEAR, 5));
        var restored = new LavderData();
        restored.deserializeNBT(helper.getLevel().registryAccess(), state.serializeNBT(helper.getLevel().registryAccess()));
        // Полный инвентарь не должен уничтожить запас из убранной ячейки.
        for (int slot = 0; slot < player.getInventory().items.size(); slot++)
            player.getInventory().items.set(slot, new ItemStack(Items.STONE, 64));
        AlchemySupplies.tick(player, restored);
        helper.assertValueEqual(restored.supplies.getStackInSlot(9).getCount(), 5, "old stock waits for space");
        player.getInventory().items.set(0, ItemStack.EMPTY);
        AlchemySupplies.tick(player, restored);
        helper.assertTrue(restored.supplies.getStackInSlot(9).isEmpty(), "old slot emptied after return");
        helper.assertTrue(player.getInventory().getItem(0).is(Items.GHAST_TEAR), "original item returned");
        helper.assertValueEqual(player.getInventory().getItem(0).getCount(), 5, "original count returned");
        var menu = new AlchemyMenu(1, player.getInventory(), restored);
        helper.assertValueEqual(menu.slots.size(), 17 + 36, "five supply slots on server and client");
        helper.succeed();
    }

    @GameTest(template = "alchemy_empty")
    public static void recipeBookCraftsAndSerializes(GameTestHelper helper) {
        var recipe = new AlchemyGuideRecipe(net.minecraft.world.item.crafting.CraftingBookCategory.MISC);
        var input = net.minecraft.world.item.crafting.CraftingInput.of(2, 1,
                List.of(new ItemStack(Items.BOOK), new ItemStack(Items.GLASS_BOTTLE)));
        helper.assertTrue(recipe.matches(input, helper.getLevel()), "book and bottle craft guide");
        var book = recipe.assemble(input, helper.getLevel().registryAccess());
        var content = book.get(DataComponents.WRITTEN_BOOK_CONTENT);
        helper.assertTrue(content != null && !content.pages().isEmpty(), "guide contains recipes");
        helper.assertTrue(net.minecraft.world.item.component.WrittenBookContent.CODEC
                .encodeStart(net.minecraft.nbt.NbtOps.INSTANCE, content).isSuccess(), "guide saves as valid book");
        helper.succeed();
    }
}