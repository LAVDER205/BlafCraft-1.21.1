package net.blafteam.blafcraft.feature.lavder;

import net.blafteam.blafcraft.screen.ModMenuTypes;
import net.blafteam.blafcraft.sound.AbilitySounds;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.items.ItemStackHandler;
import net.neoforged.neoforge.items.SlotItemHandler;

public final class AlchemyMenu extends AbstractContainerMenu {
    private static final int PLAYER_FIRST_SLOT = 24; // 8 рабочих + 4 образца + 12 слотов снабжения.
    private final Player owner;
    private final ItemStackHandler inventory;
    private final ItemStackHandler previews = new ItemStackHandler(4);
    private final ContainerData data;

    public AlchemyMenu(int id, Inventory playerInventory, FriendlyByteBuf buffer) {
        this(id, playerInventory, new ItemStackHandler(8), new ItemStackHandler(12), new SimpleContainerData(7));
    }

    public AlchemyMenu(int id, Inventory playerInventory, LavderData state) {
        this(id, playerInventory, state.inventory, state.supplies, new ContainerData() {
            private int tab;
            private int status;
            private int synthesis;
            public int get(int index) {
                return switch (index) {
                    case 0 -> tab;
                    case 1 -> state.brewRemaining;
                    case 2 -> state.fuel;
                    case 3 -> status;
                    case 4 -> synthesis;
                    case 5 -> (LavderBalance.BASE_SUPPLY_TICKS - state.baseSupplyTicks + 19) / 20;
                    default -> (LavderBalance.RANDOM_SUPPLY_TICKS - state.randomSupplyTicks + 19) / 20;
                };
            }
            public void set(int index, int value) {
                switch (index) {
                    case 0 -> tab = value;
                    case 3 -> status = value;
                    case 4 -> synthesis = value;
                    default -> {}
                }
            }
            public int getCount() { return 7; }
        });
    }

    private AlchemyMenu(int id, Inventory playerInventory, ItemStackHandler inventory, ItemStackHandler supplies, ContainerData data) {
        super(ModMenuTypes.ALCHEMY_MENU.get(), id);
        this.owner = playerInventory.player;
        this.inventory = inventory;
        this.data = data;
        addInput(0, 26, 43, true, false);
        addInput(1, 62, 43, true, false);
        addInput(2, 98, 43, true, false);
        addInput(3, 150, 43, true, false);
        addInput(4, 198, 43, true, false);
        addInput(5, 42, 68, false, false);
        addInput(6, 96, 68, false, false);
        addInput(7, 190, 68, false, true);
        for (int index = 0; index < 4; index++) {
            final boolean brewing = index < 3;
            addSlot(new SlotItemHandler(previews, index, brewing ? 26 + 36 * index : 150, brewing ? 85 : 68) {
                public boolean mayPlace(ItemStack stack) { return false; }
                public boolean mayPickup(Player player) { return false; }
                public boolean isActive() { return brewing == (tab() == 0); }
            });
        }
        for (int index = 0; index < supplies.getSlots(); index++) {
            int x = index < 2 ? 150 + index * 40 : 14 + (index - 2) % 5 * 24;
            int y = index < 2 ? 43 : 43 + (index - 2) / 5 * 42;
            addSlot(new SlotItemHandler(supplies, index, x, y) {
                public boolean isActive() { return tab() == 4; }
                public boolean mayPlace(ItemStack stack) { return false; }
                public boolean mayPickup(Player player) { return isActive(); }
            });
        }
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) {
                addSlot(new Slot(playerInventory, column + row * 9 + 9, 44 + column * 18, 146 + row * 18));
            }
        }
        for (int column = 0; column < 9; column++) addSlot(new Slot(playerInventory, column, 44 + column * 18, 204));
        addDataSlots(data);
    }

    private void addInput(int index, int x, int y, boolean brewing, boolean output) {
        addSlot(new SlotItemHandler(inventory, index, x, y) {
            public boolean isActive() {
                if (brewing) return tab() == 0;
                return tab() != 0 && (output || tab() < 4);
            }
            public boolean mayPickup(Player player) { return isActive() && (!brewing || remaining() == 0); }
            public boolean mayPlace(ItemStack stack) {
                if (!isActive() || output || brewing && remaining() > 0) return false;
                if (index <= 2 || index == 6) return AlchemyRecipes.isPotion(stack);
                if (index == 4) return stack.is(Items.BLAZE_POWDER);
                return true;
            }
            public int getMaxStackSize(ItemStack stack) { return index <= 2 || index == 6 ? 1 : super.getMaxStackSize(stack); }
        });
    }

    public int tab() { return data.get(0); }
    public int remaining() { return data.get(1); }
    public int fuel() { return data.get(2); }
    public int synthesisIndex() { return data.get(4); }
    public int baseSupplySeconds() { return data.get(5); }
    public int randomSupplySeconds() { return data.get(6); }

    public String status() {
        return switch (data.get(3)) {
            case 1 -> "Нужны зелья и реагент";
            case 2 -> "Эта ветка или ступень недоступна";
            case 3 -> "Нужен огненный порошок";
            case 4 -> "Освободи ячейку выхода";
            case 5 -> "Предмет и состав несовместимы";
            case 6 -> "Не хватает материалов в инвентаре";
            default -> "Можно приготовить";
        };
    }

    @Override
    public boolean stillValid(Player player) {
        return player == owner && player.isAlive() && (!(player instanceof ServerPlayer serverPlayer)
                || AlchemyLaboratory.isLavder(serverPlayer));
    }

    @Override
    public void broadcastChanges() {
        if (owner instanceof ServerPlayer serverPlayer) {
            for (int i = 0; i < 3; i++) {
                previews.setStackInSlot(i, AlchemyRecipes.brew(owner.level(), inventory.getStackInSlot(i), inventory.getStackInSlot(3)));
            }
            var synthesis = AlchemySupplies.RECIPES.get(synthesisIndex());
            previews.setStackInSlot(3, tab() == 4 ? new ItemStack(synthesis.result(), synthesis.count())
                    : AlchemyRecipes.workshop(tab(), inventory.getStackInSlot(5), inventory.getStackInSlot(6)));
            int status = 0;
            if (tab() == 0) {
                if (inventory.getStackInSlot(3).isEmpty()) status = 1;
                else if (!AlchemyLaboratory.hasBrew(serverPlayer)) status = 2;
                else if (fuel() == 0 && !inventory.getStackInSlot(4).is(Items.BLAZE_POWDER)) status = 3;
            } else if (!inventory.getStackInSlot(7).isEmpty()) status = 4;
            else if (tab() == 4 && !AlchemySupplies.canSynthesize(serverPlayer, synthesis)) status = 6;
            else if (previews.getStackInSlot(3).isEmpty()) status = 5;
            data.set(3, status);
        }
        super.broadcastChanges();
    }

    @Override
    public boolean clickMenuButton(Player player, int button) {
        if (!(player instanceof ServerPlayer serverPlayer) || !stillValid(player)) return false;
        if (button >= 0 && button <= 4) {
            data.set(0, button);
            broadcastChanges();
            return true;
        }
        if (button >= 20 && button < 20 + AlchemySupplies.RECIPES.size()) {
            data.set(4, button - 20);
            broadcastChanges();
            return true;
        }
        if (button != 10) return false;
        if (tab() == 0) return AlchemyLaboratory.start(serverPlayer);
        if (tab() == 4) {
            if (!AlchemySupplies.synthesize(serverPlayer, AlchemySupplies.RECIPES.get(synthesisIndex()))) return false;
        } else {
            ItemStack output = AlchemyRecipes.workshop(tab(), inventory.getStackInSlot(5), inventory.getStackInSlot(6));
            if (output.isEmpty() || !inventory.getStackInSlot(7).isEmpty()) return false;
            inventory.extractItem(5, tab() == 1 ? output.getCount() : 1, false);
            inventory.extractItem(6, 1, false);
            inventory.setStackInSlot(7, output);
            if (!player.getInventory().add(new ItemStack(Items.GLASS_BOTTLE))) player.drop(new ItemStack(Items.GLASS_BOTTLE), false);
        }
        AbilitySounds.play(serverPlayer, SoundEvents.BREWING_STAND_BREW, 0.6F, 1.2F);
        broadcastChanges();
        return true;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        if (index < 0 || index >= slots.size()) return ItemStack.EMPTY;
        Slot slot = slots.get(index);
        if (!slot.hasItem() || !slot.mayPickup(player)) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();
        if (index < PLAYER_FIRST_SLOT) {
            if (!moveItemStackTo(stack, PLAYER_FIRST_SLOT, slots.size(), true)) return ItemStack.EMPTY;
        } else {
            if (tab() == 4 || !moveItemStackTo(stack, tab() == 0 ? 0 : 5, tab() == 0 ? 5 : 7, false)) return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        return copy;
    }
}
