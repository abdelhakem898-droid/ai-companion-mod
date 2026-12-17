package com.djelloul.aicompanion.inventory;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.items.ItemStackHandler;

public class CompanionInventory extends ItemStackHandler {
    public CompanionInventory(int size) {
        super(size);
    }

    @Override
    protected void onContentsChanged(int slot) {
        // Mark entity as dirty when inventory changes
        // This will be called by the entity
    }

    @Override
    public boolean isItemValid(int slot, ItemStack stack) {
        return true; // Accept all items
    }

    @Override
    public int getSlotLimit(int slot) {
        return 64; // Standard stack size
    }

    public void insertItem(ItemStack stack) {
        if (stack.isEmpty()) return;
        for (int i = 0; i < getSlots(); i++) {
            ItemStack existing = getStackInSlot(i);
            if (existing.isEmpty() || (ItemStack.isSameItem(existing, stack) && existing.getCount() < existing.getMaxStackSize())) {
                insertItem(i, stack, false);
                return;
            }
        }
        // No space - drop or ignore
    }

    public boolean hasItem(ItemStack stack) {
        for (int i = 0; i < getSlots(); i++) {
            ItemStack existing = getStackInSlot(i);
            if (ItemStack.isSameItem(existing, stack) && existing.getCount() >= stack.getCount()) {
                return true;
            }
        }
        return false;
    }

    public ListTag serializeNBT() {
        ListTag list = new ListTag();
        for (int i = 0; i < getSlots(); i++) {
            ItemStack stack = getStackInSlot(i);
            if (!stack.isEmpty()) {
                CompoundTag tag = new CompoundTag();
                tag.putByte("Slot", (byte) i);
                stack.save(tag);
                list.add(tag);
            }
        }
        return list;
    }

    public void deserializeNBT(ListTag list) {
        for (int i = 0; i < list.size(); i++) {
            CompoundTag tag = list.getCompound(i);
            int slot = tag.getByte("Slot");
            if (slot >= 0 && slot < getSlots()) {
                setStackInSlot(slot, ItemStack.of(tag));
            }
        }
    }

    // Extract item by Item type (not slot index)
    public int extractItem(net.minecraft.world.item.Item item, int amount, boolean simulate) {
        int remaining = amount;
        for (int i = 0; i < getSlots() && remaining > 0; i++) {
            ItemStack stack = getStackInSlot(i);
            if (!stack.isEmpty() && stack.is(item)) {
                int take = Math.min(stack.getCount(), remaining);
                if (!simulate) {
                    stack.shrink(take);
                    if (stack.isEmpty()) {
                        setStackInSlot(i, ItemStack.EMPTY);
                    }
                    onContentsChanged(i);
                }
                remaining -= take;
            }
        }
        return amount - remaining;
    }
}