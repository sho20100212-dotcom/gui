package com.example.carpetgui;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.InventoryOwner;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.Inventory;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.screen.GenericContainerScreenHandler;
import net.minecraft.screen.ScreenHandlerType;
import net.minecraft.screen.SimpleNamedScreenHandlerFactory;
import net.minecraft.screen.slot.Slot;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;

public class CarpetGuiCommon implements ModInitializer {
    public static volatile boolean mobInventoryEnabled = true;

    @Override
    public void onInitialize() {
        AttackEntityCallback.EVENT.register((player, world, hand, entity, hitResult) -> {
            if (!mobInventoryEnabled || hand != Hand.MAIN_HAND || player.isSpectator()) {
                return ActionResult.PASS;
            }
            if (!(entity instanceof MobEntity mob)) {
                return ActionResult.PASS;
            }
            if (!player.isCreative() && !player.hasPermissionLevel(2)) {
                return ActionResult.PASS;
            }
            if (world.isClient) {
                return ActionResult.SUCCESS;
            }
            player.openHandledScreen(new SimpleNamedScreenHandlerFactory(
                    (syncId, playerInv, p) -> new MobInventoryScreenHandler(syncId, playerInv, mob),
                    mob.getDisplayName()
            ));
            return ActionResult.SUCCESS;
        });
    }

    public static class MobInventoryScreenHandler extends GenericContainerScreenHandler {
        private static final EquipmentSlot[] EQUIP_SLOTS = {
                EquipmentSlot.MAINHAND,
                EquipmentSlot.HEAD,
                EquipmentSlot.CHEST,
                EquipmentSlot.LEGS,
                EquipmentSlot.FEET,
                EquipmentSlot.OFFHAND
        };

        private final MobEntity mob;

        public MobInventoryScreenHandler(int syncId, PlayerInventory playerInv, MobEntity mob) {
            super(ScreenHandlerType.GENERIC_9X2, syncId, playerInv, new SimpleInventory(18), 2);
            this.mob = mob;
            Inventory backing = this.getInventory();

            // 1行目 (0..5): メインハンド・防具4部位・オフハンド
            for (int i = 0; i < EQUIP_SLOTS.length; i++) {
                EquipmentSlot eq = EQUIP_SLOTS[i];
                backing.setStack(i, mob.getEquippedStack(eq).copy());
                Slot old = this.slots.get(i);
                Slot rep = new EquipmentBackingSlot(backing, i, old.x, old.y, mob, eq);
                rep.id = old.id;
                this.slots.set(i, rep);
            }

            // 1行目 (6..8): ロック枠
            for (int i = EQUIP_SLOTS.length; i < 9; i++) {
                lockSlot(backing, i);
            }

            // 2行目 (9..17): ピグリン / 襲撃者 / 村人などの内部インベントリ
            if (mob instanceof InventoryOwner owner) {
                SimpleInventory mobInv = owner.getInventory();
                int count = Math.min(9, mobInv.size());
                for (int i = 0; i < count; i++) {
                    int idx = 9 + i;
                    Slot old = this.slots.get(idx);
                    Slot rep = new Slot(mobInv, i, old.x, old.y);
                    rep.id = old.id;
                    this.slots.set(idx, rep);
                }
                for (int i = count; i < 9; i++) {
                    lockSlot(backing, 9 + i);
                }
            } else {
                for (int i = 9; i < 18; i++) {
                    lockSlot(backing, i);
                }
            }
        }

        private void lockSlot(Inventory backing, int idx) {
            ItemStack filler = new ItemStack(Items.GRAY_STAINED_GLASS_PANE);
            filler.set(DataComponentTypes.CUSTOM_NAME, Text.literal(" "));
            backing.setStack(idx, filler);
            Slot old = this.slots.get(idx);
            Slot rep = new LockedSlot(backing, idx, old.x, old.y);
            rep.id = old.id;
            this.slots.set(idx, rep);
        }

        @Override
        public boolean canUse(PlayerEntity player) {
            return !mob.isRemoved() && mob.isAlive() && player.squaredDistanceTo(mob) <= 64.0;
        }
    }

    private static final class EquipmentBackingSlot extends Slot {
        private final MobEntity mob;
        private final EquipmentSlot eqSlot;

        EquipmentBackingSlot(Inventory inventory, int index, int x, int y, MobEntity mob, EquipmentSlot eqSlot) {
            super(inventory, index, x, y);
            this.mob = mob;
            this.eqSlot = eqSlot;
        }

        @Override
        public void setStack(ItemStack stack) {
            super.setStack(stack);
            this.mob.equipStack(this.eqSlot, stack.copy());
        }

        @Override
        public void setStackNoCallbacks(ItemStack stack) {
            super.setStackNoCallbacks(stack);
            this.mob.equipStack(this.eqSlot, stack.copy());
        }

        @Override
        public void markDirty() {
            super.markDirty();
            this.mob.equipStack(this.eqSlot, this.getStack().copy());
        }
    }

    private static final class LockedSlot extends Slot {
        LockedSlot(Inventory inventory, int index, int x, int y) {
            super(inventory, index, x, y);
        }

        @Override
        public boolean canInsert(ItemStack stack) {
            return false;
        }

        @Override
        public boolean canTakeItems(PlayerEntity playerEntity) {
            return false;
        }

        @Override
        public boolean canBeHighlighted() {
            return false;
        }
    }
}
