package net.blafteam.blafcraft.item.custom;

import net.blafteam.blafcraft.feature.lavder.AlchemyLaboratory;
import net.blafteam.blafcraft.feature.lavder.AlchemyRecipes;
import net.blafteam.blafcraft.feature.lavder.LavderController;
import net.blafteam.blafcraft.feature.lavder.StimKind;
import net.blafteam.blafcraft.item.ModItems;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

public class StimulatorItem extends Item {
    public StimulatorItem(Properties properties) { super(properties); }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide) return InteractionResultHolder.success(stack);
        if (!(player instanceof ServerPlayer serverPlayer) || !AlchemyLaboratory.isLavder(serverPlayer)) {
            player.displayClientMessage(Component.literal("Стимулятор доступен только Лавдеру"), true);
            return InteractionResultHolder.fail(stack);
        }
        if (stack.is(ModItems.STIMULATOR.get())) {
            // Сохраняем удобное старое действие: корпус в правой руке, зелье в левой.
            if (hand != InteractionHand.MAIN_HAND) return InteractionResultHolder.pass(stack);
            ItemStack result = AlchemyRecipes.workshop(3, stack, player.getOffhandItem());
            if (result.isEmpty()) return InteractionResultHolder.fail(stack);
            player.getOffhandItem().shrink(1);
            if (!player.getInventory().add(new ItemStack(Items.GLASS_BOTTLE))) player.drop(new ItemStack(Items.GLASS_BOTTLE), false);
            return InteractionResultHolder.consume(result);
        }
        StimKind kind = StimKind.fromItem(stack);
        if (kind == null || !LavderController.start(serverPlayer, kind)) return InteractionResultHolder.fail(stack);
        return InteractionResultHolder.consume(new ItemStack(ModItems.STIMULATOR.get()));
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        StimKind kind = StimKind.fromItem(stack);
        lines.add(Component.literal(kind == null ? "Заряжается зельем в лаборатории Лавдера" :
                kind.label + " · " + (kind.amplifier + 1) + " уровень · " + (net.blafteam.blafcraft.feature.lavder.LavderBalance.STIM_DURATION / 20) + " секунд"));
        if (kind != null) lines.add(Component.literal("Активное действие сокращает усиление на " + (net.blafteam.blafcraft.feature.lavder.LavderBalance.ACTIVE_COST / 20) + " секунд"));
    }
}
