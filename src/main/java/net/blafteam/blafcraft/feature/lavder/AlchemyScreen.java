package net.blafteam.blafcraft.feature.lavder;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

import java.util.stream.IntStream;

public final class AlchemyScreen extends AbstractContainerScreen<AlchemyMenu> {
    private static final String[] TABS = {"Варка", "Стрелы", "Пропитка", "Усиление", "Синтез"};
    private CycleButton<Integer> synthesis;

    public AlchemyScreen(AlchemyMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = 250;
        imageHeight = 230;
        inventoryLabelX = 44;
        inventoryLabelY = 134;
        titleLabelX = 8;
        titleLabelY = 6;
    }

    @Override
    protected void init() {
        super.init();
        for (int tab = 0; tab < TABS.length; tab++) {
            final int choice = tab;
            addRenderableWidget(Button.builder(Component.literal(TABS[tab]), button -> send(choice))
                    .bounds(leftPos + 4 + 49 * tab, topPos + 18, 47, 18).build());
        }
        synthesis = addRenderableWidget(CycleButton.<Integer>builder(index -> Component.literal(AlchemySupplies.RECIPES.get(index).name()))
                .withValues(IntStream.range(0, AlchemySupplies.RECIPES.size()).boxed().toList())
                .withInitialValue(menu.synthesisIndex()).displayOnlyValue()
                .create(leftPos + 8, topPos + 108, 128, 20, Component.empty(), (button, index) -> send(20 + index)));
        addRenderableWidget(Button.builder(Component.literal("Приготовить"), button -> send(10))
                .bounds(leftPos + 145, topPos + 108, 96, 20).build());
    }

    private void send(int button) {
        if (minecraft != null && minecraft.gameMode != null) minecraft.gameMode.handleInventoryButtonClick(menu.containerId, button);
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        synthesis.visible = menu.tab() == 4;
        if (menu.tab() != 4) return;
        synthesis.setValue(menu.synthesisIndex());
        Component recipe = Component.literal("Из инвентаря: ");
        var selected = AlchemySupplies.RECIPES.get(menu.synthesisIndex());
        for (int i = 0; i < selected.ingredients().size(); i++) {
            var ingredient = selected.ingredients().get(i);
            if (i > 0) recipe = recipe.copy().append(", ");
            recipe = recipe.copy().append(Component.translatable(ingredient.item().getDescriptionId())).append(" ×" + ingredient.count());
        }
        synthesis.setTooltip(Tooltip.create(recipe));
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        synthesis.visible = menu.tab() == 4;
        graphics.fill(leftPos, topPos, leftPos + imageWidth, topPos + imageHeight, 0xFF24252B);
        for (var slot : menu.slots) {
            if (slot.isActive()) {
                int color = slot.index >= 8 && slot.index < 12 ? 0xFF386A55 : 0xFF777B85;
                graphics.fill(leftPos + slot.x - 1, topPos + slot.y - 1, leftPos + slot.x + 17, topPos + slot.y + 17, color);
                graphics.fill(leftPos + slot.x, topPos + slot.y, leftPos + slot.x + 16, topPos + slot.y + 16, 0xFF15171C);
            }
        }
        if (menu.tab() == 0) {
            int progress = (LavderBalance.BREW_TICKS - menu.remaining()) * 112 / LavderBalance.BREW_TICKS;
            graphics.fill(leftPos + 20, topPos + 69, leftPos + 132, topPos + 73, 0xFF414650);
            if (menu.remaining() > 0) graphics.fill(leftPos + 20, topPos + 69, leftPos + 20 + progress, topPos + 73, 0xFF8FD8AE);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(font, title, titleLabelX, titleLabelY, 0xFFFFFF, false);
        graphics.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, 0xC9D3DE, false);
        if (menu.tab() == 0) {
            graphics.drawString(font, "Зелья", 26, 34, 0xFFFFFF, false);
            graphics.drawString(font, "Реагент", 140, 34, 0xFFFFFF, false);
            graphics.drawString(font, "Топливо", 190, 34, 0xFFFFFF, false);
            graphics.drawString(font, "Результат", 20, 76, 0xA1E0BE, false);
            if (menu.remaining() == 0) graphics.drawString(font, menu.status(), 12, 125, 0xC9D3DE, false);
            String status = menu.remaining() > 0 ? "Варка: " + ((menu.remaining() + 19) / 20) + " с" : "Топливо: " + menu.fuel();
            graphics.drawString(font, status, 12, 113, 0xFFFFFF, false);
        } else if (menu.tab() == 4) {
            graphics.drawString(font, "Реагенты", 12, 34, 0xFFFFFF, false);
            graphics.drawString(font, "Нарост", 140, 34, 0xFFFFFF, false);
            graphics.drawString(font, "Порошок", 188, 34, 0xFFFFFF, false);
            graphics.drawString(font, "Основа: " + menu.baseSupplySeconds() + "с", 12, 64, 0xC9D3DE, false);
            graphics.drawString(font, "Реагент: " + menu.randomSupplySeconds() + "с", 12, 74, 0xC9D3DE, false);
            graphics.drawString(font, menu.status(), 12, 98, 0xC9D3DE, false);
        } else {
            graphics.drawString(font, menu.tab() == 1 ? "1–8 стрел" : menu.tab() == 2 ? "Предмет" : "Корпус", 20, 54, 0xFFFFFF, false);
            graphics.drawString(font, "Зелье", 88, 54, 0xFFFFFF, false);
            graphics.drawString(font, "Пример", 140, 54, 0xA1E0BE, false);
            graphics.drawString(font, "Выход", 185, 54, 0xFFFFFF, false);
            graphics.drawString(font, menu.status(), 12, 96, 0xC9D3DE, false);
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
    }
}
