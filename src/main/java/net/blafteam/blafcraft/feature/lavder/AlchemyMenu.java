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
    private final Player owner;
    private final ItemStackHandler inventory;
    private final ItemStackHandler previews = new ItemStackHandler(4);
    private final ContainerData data;

    public AlchemyMenu(int id, Inventory playerInventory, FriendlyByteBuf buffer) {
        this(id, playerInventory, new ItemStackHandler(8), new SimpleContainerData(4));
    }

    public AlchemyMenu(int id, Inventory playerInventory, LavderData state) {
        this(id, playerInventory, state.inventory, new ContainerData() {
            private int tab;
            private int status;
            public int get(int index) {
                return switch (index) { case 0 -> tab; case 1 -> state.brewRemaining; case 2 -> state.fuel; default -> status; };
            }
            public void set(int index, int value) { if (index == 0) tab = value; else if (index == 3) status = value; }
            public int getCount() { return 4; }
        });
    }

    private AlchemyMenu(int id, Inventory playerInventory, ItemStackHandler inventory, ContainerData data) {
        super(ModMenuTypes.ALCHEMY_MENU.get(), id);
        this.owner = playerInventory.player;
        this.inventory = inventory;
        this.data = data;
        // Слоты 0..4 — варка, 5..7 — мастерская. Предпросмотр не отдаёт предметы.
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
            int x = brewing ? 26 + 36 * index : 150;
            int y = brewing ? 85 : 68;
            addSlot(new SlotItemHandler(previews, index, x, y) {
                public boolean mayPlace(ItemStack stack) { return false; }
                public boolean mayPickup(Player player) { return false; }
                public boolean isActive() { return brewing == (tab() == 0); }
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
            public boolean isActive() { return brewing == (tab() == 0); }
            public boolean mayPickup(Player player) { return isActive() && (!brewing || data.get(1) == 0); }
            public boolean mayPlace(ItemStack stack) {
                if (!isActive() || output || brewing && data.get(1) > 0) return false;
                if (index <= 2) return AlchemyRecipes.isPotion(stack);
                if (index == 4) return stack.is(Items.BLAZE_POWDER);
                if (index == 6) return AlchemyRecipes.isPotion(stack);
                return true;
            }
            public int getMaxStackSize(ItemStack stack) { return index <= 2 || index == 6 ? 1 : super.getMaxStackSize(stack); }
        });
    }

    public int tab() { return data.get(0); }
    public int remaining() { return data.get(1); }
    public int fuel() { return data.get(2); }
    public String status() {
        return switch (data.get(3)) {
            case 1 -> "Нужны зелья и реагент";
            case 2 -> "Этот реагент не меняет состав";
            case 3 -> "Нужен огненный порошок";
            case 4 -> "Освободи ячейку выхода";
            case 5 -> "Предмет и состав несовместимы";
            default -> "Можно приготовить";
        };
    }

    public boolean hasPreview() { return !previews.getStackInSlot(3).isEmpty(); }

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
            previews.setStackInSlot(3, AlchemyRecipes.workshop(tab(), inventory.getStackInSlot(5), inventory.getStackInSlot(6)));
            int status = 0;
            if (tab() == 0) {
                if (inventory.getStackInSlot(3).isEmpty()) status = 1;
                else if (!AlchemyLaboratory.hasBrew(serverPlayer)) status = 2;
                else if (data.get(2) == 0 && !inventory.getStackInSlot(4).is(Items.BLAZE_POWDER)) status = 3;
            } else if (!inventory.getStackInSlot(7).isEmpty()) status = 4;
            else if (previews.getStackInSlot(3).isEmpty()) status = 5;
            data.set(3, status);
        }
        super.broadcastChanges();
    }

    @Override
    public boolean clickMenuButton(Player player, int button) {
        if (!(player instanceof ServerPlayer serverPlayer) || !stillValid(player)) return false;
        if (button >= 0 && button <= 3) {
            data.set(0, button);
            broadcastChanges();
            return true;
        }
        if (button != 10) return false;
        if (tab() == 0) return AlchemyLaboratory.start(serverPlayer);
        ItemStack output = AlchemyRecipes.workshop(tab(), inventory.getStackInSlot(5), inventory.getStackInSlot(6));
        if (output.isEmpty() || !inventory.getStackInSlot(7).isEmpty()) return false;
        inventory.extractItem(5, tab() == 1 ? 8 : 1, false);
        inventory.extractItem(6, 1, false);
        inventory.setStackInSlot(7, output);
        if (!player.getInventory().add(new ItemStack(Items.GLASS_BOTTLE))) player.drop(new ItemStack(Items.GLASS_BOTTLE), false);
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
        if (index < 8) {
            if (!moveItemStackTo(stack, 12, slots.size(), true)) return ItemStack.EMPTY;
        } else if (index >= 12) {
            if (!moveItemStackTo(stack, tab() == 0 ? 0 : 5, tab() == 0 ? 5 : 7, false)) return ItemStack.EMPTY;
        } else return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        return copy;
    }
}
