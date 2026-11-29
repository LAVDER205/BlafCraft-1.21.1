package net.blafteam.blafcraft.feature.lavder;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.items.ItemStackHandler;

import java.util.List;

public final class AlchemySupplies {
    // Повторы — веса: редкие слёзы и лапка встречаются реже сахара и красной пыли.
    private static final List<Item> RANDOM_POOL = List.of(Items.SUGAR, Items.SUGAR, Items.SPIDER_EYE, Items.SPIDER_EYE,
            Items.REDSTONE, Items.REDSTONE, Items.GLOWSTONE_DUST, Items.GLOWSTONE_DUST, Items.GUNPOWDER,
            Items.GLISTERING_MELON_SLICE, Items.PUFFERFISH, Items.MAGMA_CREAM, Items.RABBIT_FOOT, Items.GHAST_TEAR);

    public record Material(Item item, int count) {}
    public record Synthesis(String name, Item result, int count, List<Material> ingredients) {}
    public static final List<Synthesis> RECIPES = List.of(
            new Synthesis("Слеза гаста", Items.GHAST_TEAR, 1, List.of(
                    new Material(Items.SLIME_BALL, 1), new Material(Items.SUGAR, 1), new Material(Items.LAPIS_LAZULI, 1))),
            new Synthesis("Магмовый крем", Items.MAGMA_CREAM, 1, List.of(
                    new Material(Items.SLIME_BALL, 1), new Material(Items.BLAZE_POWDER, 1))),
            new Synthesis("Светопыль", Items.GLOWSTONE_DUST, 1, List.of(
                    new Material(Items.GLOW_BERRIES, 2), new Material(Items.REDSTONE, 1))),
            new Synthesis("Дыхание дракона", Items.DRAGON_BREATH, 1, List.of(
                    new Material(Items.GHAST_TEAR, 2), new Material(Items.AMETHYST_SHARD, 4), new Material(Items.GLASS_BOTTLE, 1)))
    );

    private AlchemySupplies() {}

    public static int randomCount(LavderData state) {
        int count = 0;
        for (int slot = 2; slot < state.supplies.getSlots(); slot++) count += state.supplies.getStackInSlot(slot).getCount();
        return count;
    }

    public static void tick(ServerPlayer player, LavderData state) {
        // Возвращаем старые запасы по мере освобождения инвентаря, ничего не удаляем.
        for (int slot = 5; slot < state.supplies.getSlots(); slot++) {
            ItemStack old = state.supplies.getStackInSlot(slot);
            if (!old.isEmpty()) player.getInventory().add(old);
        }
        if (++state.baseSupplyTicks >= LavderBalance.BASE_SUPPLY_TICKS) {
            state.baseSupplyTicks = 0;
            addBase(state.supplies, 0, Items.NETHER_WART);
            addBase(state.supplies, 1, Items.BLAZE_POWDER);
        }
        if (randomCount(state) >= LavderBalance.RANDOM_SUPPLY_CAPACITY) {
            state.randomSupplyTicks = 0;
        } else if (++state.randomSupplyTicks >= LavderBalance.RANDOM_SUPPLY_TICKS) {
            state.randomSupplyTicks = 0;
            Item item = RANDOM_POOL.get(player.getRandom().nextInt(RANDOM_POOL.size()));
            for (int slot = 2; slot < 5; slot++) {
                if (state.supplies.insertItem(slot, new ItemStack(item), false).isEmpty()) break;
            }
        }
    }

    private static void addBase(ItemStackHandler supplies, int slot, Item item) {
        if (supplies.getStackInSlot(slot).getCount() < LavderBalance.BASE_SUPPLY_CAPACITY) {
            supplies.insertItem(slot, new ItemStack(item), false);
        }
    }

    public static boolean canSynthesize(ServerPlayer player, Synthesis recipe) {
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
        // Все проверки завершены до списания. Выход всегда помещается в пустую ячейку мастерской.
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
