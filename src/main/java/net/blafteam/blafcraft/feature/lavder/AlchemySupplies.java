package net.blafteam.blafcraft.feature.lavder;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.List;

public final class AlchemySupplies {
    public record Material(Item item, int count) {}
    public record Synthesis(String name, Item result, int count, List<Material> ingredients) {}

    // Полный каталог синтеза. Его же читает книга, поэтому рецепты в справочнике не расходятся с игрой.
    public static final List<Synthesis> RECIPES = List.of(
            recipe("Слеза гаста", Items.GHAST_TEAR, 1, material(GardenRegistry.VITAL_SAP.get(), 3), material(Items.SUGAR, 1), material(Items.LAPIS_LAZULI, 1)),
            recipe("Магмовый крем", Items.MAGMA_CREAM, 1, material(Items.SLIME_BALL, 1), material(Items.BLAZE_POWDER, 1)),
            recipe("Светопыль", Items.GLOWSTONE_DUST, 1, material(Items.GLOW_BERRIES, 2), material(Items.REDSTONE, 1)),
            recipe("Дыхание дракона", Items.DRAGON_BREATH, 1, material(Items.GHAST_TEAR, 2), material(Items.AMETHYST_SHARD, 4), material(Items.GLASS_BOTTLE, 1)),
            recipe("Слизь", Items.SLIME_BALL, 1, material(GardenRegistry.ALCHEMICAL_SLIME.get(), 2)),
            recipe("Паучий глаз", Items.SPIDER_EYE, 1, material(GardenRegistry.VENOM_EXTRACT.get(), 2), material(Items.BROWN_MUSHROOM, 1)),
            recipe("Кроличья лапка", Items.RABBIT_FOOT, 1, material(GardenRegistry.FIBER.get(), 2), material(Items.CARROT, 1), material(Items.SUGAR, 1)),
            recipe("Мембрана фантома", Items.PHANTOM_MEMBRANE, 1, material(GardenRegistry.FIBER.get(), 3), material(Items.FEATHER, 1), material(Items.LAPIS_LAZULI, 1)),
            recipe("Иглобрюх", Items.PUFFERFISH, 1, material(GardenRegistry.AQUATIC_EXTRACT.get(), 3), material(Items.COD, 1)),
            recipe("Черепаший панцирь", Items.TURTLE_HELMET, 1, material(GardenRegistry.AQUATIC_EXTRACT.get(), 8), material(Items.BONE_MEAL, 5), material(Items.GOLD_INGOT, 1)),
            recipe("Порох", Items.GUNPOWDER, 1, material(GardenRegistry.VENOM_EXTRACT.get(), 2), material(Items.COAL, 1), material(Items.REDSTONE, 1)),
            recipe("Паутина", Items.COBWEB, 1, material(Items.STRING, 4), material(Items.SLIME_BALL, 1)),
            recipe("Нить", Items.STRING, 2, material(GardenRegistry.FIBER.get(), 3)),
            recipe("Стержень вихря", Items.BREEZE_ROD, 1, material(GardenRegistry.FIBER.get(), 4), material(Items.AMETHYST_SHARD, 4), material(Items.BLAZE_POWDER, 1)),
            recipe("Семя: багряный гриб", GardenCrop.CRIMSON.seed(), 1, material(Items.RED_MUSHROOM, 1), material(Items.BEETROOT, 1)),
            recipe("Семя: жароцвет", GardenCrop.EMBER.seed(), 1, material(Items.POPPY, 1), material(Items.COAL, 1), material(Items.BONE_MEAL, 1)),
            recipe("Семя: слизистый гриб", GardenCrop.SLIME.seed(), 1, material(Items.BROWN_MUSHROOM, 1), material(Items.WHEAT, 1), material(Items.SUGAR, 1)),
            recipe("Семя: паслён", GardenCrop.VENOM.seed(), 1, material(Items.BROWN_MUSHROOM, 1), material(Items.POTATO, 1), material(Items.DANDELION, 1)),
            recipe("Семя: серебролист", GardenCrop.SILVER.seed(), 1, material(Items.OXEYE_DAISY, 1), material(Items.WHEAT_SEEDS, 1), material(Items.LAPIS_LAZULI, 1)),
            recipe("Семя: водная культура", GardenCrop.AQUATIC.seed(), 1, material(Items.KELP, 1), material(Items.SEAGRASS, 1), material(Items.WHEAT_SEEDS, 1))
    );

    private AlchemySupplies() {}
    private static Material material(Item item, int count) { return new Material(item, count); }
    private static Synthesis recipe(String name, Item result, int count, Material... materials) {
        return new Synthesis(name, result, count, List.of(materials));
    }

    public static boolean canSynthesize(ServerPlayer player, Synthesis recipe) {
        if (!AlchemyLaboratory.isLavder(player)) return false;
        for (Material ingredient : recipe.ingredients()) {
            int available = 0;
            for (ItemStack stack : player.getInventory().items) if (stack.is(ingredient.item())) available += stack.getCount();
            if (available < ingredient.count()) return false;
        }
        return true;
    }

    public static boolean synthesize(ServerPlayer player, Synthesis recipe) {
        var inventory = AlchemyLaboratory.data(player).inventory;
        if (!inventory.getStackInSlot(7).isEmpty() || !canSynthesize(player, recipe)) return false;
        for (Material ingredient : recipe.ingredients()) {
            int needed = ingredient.count();
            for (ItemStack stack : player.getInventory().items) {
                if (!stack.is(ingredient.item())) continue;
                int used = Math.min(needed, stack.getCount());
                stack.shrink(used);
                needed -= used;
                if (needed == 0) break;
            }
        }
        inventory.setStackInSlot(7, new ItemStack(recipe.result(), recipe.count()));
        return true;
    }
}
