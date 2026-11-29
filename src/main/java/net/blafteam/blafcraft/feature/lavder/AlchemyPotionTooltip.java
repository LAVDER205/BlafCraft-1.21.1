package net.blafteam.blafcraft.feature.lavder;

import net.blafteam.blafcraft.BlafCraft;
import net.minecraft.network.chat.Component;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

@EventBusSubscriber(modid = BlafCraft.MODID)
public final class AlchemyPotionTooltip {
    private AlchemyPotionTooltip() {}

    @SubscribeEvent
    public static void tooltip(ItemTooltipEvent event) {
        var stack = event.getItemStack();
        if (!AlchemyRecipes.isPotion(stack)) return;
        int branch = AlchemyRecipes.branch(stack);
        if (branch == 0) return;
        String label = branch == 1 ? "Сила" : "Длительность";
        String numeral = switch (AlchemyRecipes.tier(stack)) { case 3 -> "III"; case 2 -> "II"; default -> "I"; };
        event.getToolTip().add(Component.literal(label + " " + numeral + " · другая ветка закрыта"));
    }
}
