package com.quiu;

import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.ContainerComponent;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.Inventory;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.Slot;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.collection.DefaultedList;

/** Menu del saco: 3 filas x 6 columnas + inventario del jugador. */
public class SacoScreenHandler extends ScreenHandler {
    public static final int COLS = 6;
    public static final int ROWS = 3;
    public static final int SIZE = COLS * ROWS;

    /** Saco abierto (solo en el servidor; en el cliente es EMPTY). */
    private final ItemStack sack;
    private final Inventory inventory;

    /** Constructor del cliente. */
    public SacoScreenHandler(int syncId, PlayerInventory playerInventory) {
        this(syncId, playerInventory, ItemStack.EMPTY);
    }

    /** Constructor del servidor. */
    public SacoScreenHandler(int syncId, PlayerInventory playerInventory, ItemStack sack) {
        super(QuiuMod.SACO_HANDLER, syncId);
        this.sack = sack;
        this.inventory = new SacoInventory(sack);
        this.inventory.onOpen(playerInventory.player);

        // 6 columnas centradas en el ancho de 176 px (vanilla usa 9 columnas desde x=8).
        int startX = 8 + (9 - COLS) * 9;
        for (int row = 0; row < ROWS; row++) {
            for (int col = 0; col < COLS; col++) {
                this.addSlot(new SacoSlot(inventory, col + row * COLS, startX + col * 18, 18 + row * 18));
            }
        }
        // Inventario del jugador (misma posicion que un cofre de 3 filas).
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                this.addSlot(new LockedSlot(playerInventory, col + row * 9 + 9, 8 + col * 18, 85 + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            this.addSlot(new LockedSlot(playerInventory, col, 8 + col * 18, 143));
        }
    }

    @Override
    public boolean canUse(PlayerEntity player) {
        if (sack.isEmpty()) return true; // lado cliente
        PlayerInventory inv = player.getInventory();
        for (int i = 0; i < inv.size(); i++) {
            if (inv.getStack(i) == sack) return true;
        }
        return false;
    }

    @Override
    public ItemStack quickMove(PlayerEntity player, int index) {
        Slot slot = this.slots.get(index);
        if (slot == null || !slot.hasStack() || !slot.canTakeItems(player)) return ItemStack.EMPTY;
        ItemStack original = slot.getStack();
        ItemStack copy = original.copy();
        if (index < SIZE) {
            if (!this.insertItem(original, SIZE, this.slots.size(), true)) return ItemStack.EMPTY;
        } else {
            if (!this.insertItem(original, 0, SIZE, false)) return ItemStack.EMPTY;
        }
        if (original.isEmpty()) {
            slot.setStack(ItemStack.EMPTY);
        } else {
            slot.markDirty();
        }
        return copy;
    }

    @Override
    public void onClosed(PlayerEntity player) {
        super.onClosed(player);
        this.inventory.onClose(player);
        if (!player.getWorld().isClient()) {
            player.getWorld().playSound(null, player.getBlockPos(), SoundEvents.ITEM_BUNDLE_REMOVE_ONE, SoundCategory.PLAYERS, 0.8F, 0.9F);
        }
    }

    /** Inventario de 18 espacios guardado en el componente CONTAINER del saco. */
    private static class SacoInventory extends SimpleInventory {
        private final ItemStack sack;
        private boolean loading = true;

        SacoInventory(ItemStack sack) {
            super(SIZE);
            this.sack = sack;
            if (!sack.isEmpty()) {
                ContainerComponent comp = sack.get(DataComponentTypes.CONTAINER);
                if (comp != null) {
                    DefaultedList<ItemStack> tmp = DefaultedList.ofSize(SIZE, ItemStack.EMPTY);
                    comp.copyTo(tmp);
                    for (int i = 0; i < SIZE; i++) {
                        this.setStack(i, tmp.get(i));
                    }
                }
            }
            this.loading = false;
        }

        @Override
        public void markDirty() {
            super.markDirty();
            if (!loading && !sack.isEmpty()) {
                sack.set(DataComponentTypes.CONTAINER, ContainerComponent.fromStacks(this.getHeldStacks()));
            }
        }
    }

    /** Slot del saco: no admite otros sacos (evita meter un saco dentro de si mismo). */
    private static class SacoSlot extends Slot {
        SacoSlot(Inventory inventory, int index, int x, int y) {
            super(inventory, index, x, y);
        }

        @Override
        public boolean canInsert(ItemStack stack) {
            return !(stack.getItem() instanceof SacoItem);
        }
    }

    /** Slot del jugador: mientras el saco esta abierto, ningun saco se puede mover. */
    private static class LockedSlot extends Slot {
        LockedSlot(Inventory inventory, int index, int x, int y) {
            super(inventory, index, x, y);
        }

        @Override
        public boolean canTakeItems(PlayerEntity player) {
            return !(getStack().getItem() instanceof SacoItem);
        }

        @Override
        public boolean canInsert(ItemStack stack) {
            return !(stack.getItem() instanceof SacoItem);
        }
    }
}
