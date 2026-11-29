package net.blafteam.blafcraft.feature.lavder;

import net.blafteam.blafcraft.feature.frigby.RelicRecipe;
import net.minecraft.core.HolderLookup;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SimpleCraftingRecipeSerializer;

import java.util.function.Supplier;

public final class AlchemyGuideRecipe extends CustomRecipe {
    private static final Supplier<SimpleCraftingRecipeSerializer<AlchemyGuideRecipe>> SERIALIZER =
            RelicRecipe.SERIALIZERS.register("alchemy_guide", () -> new SimpleCraftingRecipeSerializer<>(AlchemyGuideRecipe::new));

    public AlchemyGuideRecipe(CraftingBookCategory category) { super(category); }
    public static void register() {}

    @Override
    public boolean matches(CraftingInput input, net.minecraft.world.level.Level level) {
        if (input.ingredientCount() != 2) return false;
        boolean book = false;
        boolean bottle = false;
        for (int i = 0; i < input.size(); i++) {
            if (input.getItem(i).is(Items.BOOK)) book = true;
            else if (input.getItem(i).is(Items.GLASS_BOTTLE)) bottle = true;
        }
        return book && bottle;
    }

    @Override
    public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries) { return AlchemyGuide.create(); }
    @Override
    public ItemStack getResultItem(HolderLookup.Provider registries) { return AlchemyGuide.create(); }
    @Override
    public boolean canCraftInDimensions(int width, int height) { return width * height >= 2; }
    @Override
    public RecipeSerializer<?> getSerializer() { return SERIALIZER.get(); }
}
