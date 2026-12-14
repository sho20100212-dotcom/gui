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
import net.minecraft.item.Item;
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
            // クライアント側で PASS を返すことで攻撃パケットがサーバーへ送信され、
            // サーバー側で SUCCESS を返してダメージを無効化しつつ画面を開く
            if (world.isClient) {
                return ActionResult.PASS;
            }
            player.openHandledScreen(new SimpleNamedScreenHandlerFactory(
                    (syncId, playerInv, p) -> new MobInventoryScreenHandler(syncId, playerInv, mob),
                    Text.literal(mob.getDisplayName().getString() + " - 装備・インベントリ")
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

        private static final Item[] EQUIP_GUIDE_ITEMS = {
                Items.IRON_SWORD,
                Items.IRON_HELMET,
                Items.IRON_CHESTPLATE,
                Items.IRON_LEGGINGS,
                Items.IRON_BOOTS,
                Items.SHIELD
        };

        private static final String[] EQUIP_GUIDE_LABELS = {
                "§fメインハンド §7(下の枠)",
                "§b頭 / ヘルメット §7(下の枠)",
                "§b胴 / チェストプレート §7(下の枠)",
                "§b脚 / レギンス §7(下の枠)",
                "§b足 / ブーツ §7(下の枠)",
                "§eオフハンド §7(下の枠)"
        };

        private final MobEntity mob;

        public MobInventoryScreenHandler(int syncId, PlayerInventory playerInv, MobEntity mob) {
            super(ScreenHandlerType.GENERIC_9X3, syncId, playerInv, new SimpleInventory(27), 3);
            this.mob = mob;
            Inventory backing = this.getInventory();

            // 1行目 (0..8): 装備スロットのガイドアイコン行
            for (int i = 0; i < EQUIP_SLOTS.length; i++) {
                lockIconSlot(backing, i, EQUIP_GUIDE_ITEMS[i], EQUIP_GUIDE_LABELS[i]);
            }
            for (int i = EQUIP_SLOTS.length; i < 9; i++) {
                lockIconSlot(backing, i, Items.BLACK_STAINED_GLASS_PANE, " ");
            }

            // 2行目 (9..17): 各ガイドの真下にメインハンド・防具4部位・オフハンドの実スロット
            for (int i = 0; i < EQUIP_SLOTS.length; i++) {
                int idx = 9 + i;
                EquipmentSlot eq = EQUIP_SLOTS[i];
                backing.setStack(idx, mob.getEquippedStack(eq).copy());
                Slot old = this.slots.get(idx);
                Slot rep = new EquipmentBackingSlot(backing, idx, old.x, old.y, mob, eq);
                rep.id = old.id;
                this.slots.set(idx, rep);
            }
            for (int i = 9 + EQUIP_SLOTS.length; i < 18; i++) {
                lockIconSlot(backing, i, Items.GRAY_STAINED_GLASS_PANE, " ");
            }

            // 3行目 (18..26): 内部インベントリの見出しアイコン + 最大8枠 (19..26)
            boolean hasInternalInv = mob instanceof InventoryOwner;
            lockIconSlot(backing, 18, Items.CHEST,
                    hasInternalInv ? "§aMob 内部インベントリ → §7(右の枠)" : "§7内部インベントリなし");

            if (mob instanceof InventoryOwner owner) {
                SimpleInventory mobInv = owner.getInventory();
                int count = Math.min(8, mobInv.size());
                for (int i = 0; i < count; i++) {
                    int idx = 19 + i;
                    Slot old = this.slots.get(idx);
                    Slot rep = new Slot(mobInv, i, old.x, old.y);
                    rep.id = old.id;
                    this.slots.set(idx, rep);
                }
                for (int i = count; i < 8; i++) {
                    lockIconSlot(backing, 19 + i, Items.GRAY_STAINED_GLASS_PANE, " ");
                }
            } else {
                for (int i = 19; i < 27; i++) {
                    lockIconSlot(backing, i, Items.GRAY_STAINED_GLASS_PANE, " ");
                }
            }
        }

        private void lockIconSlot(Inventory backing, int idx, Item icon, String label) {
            ItemStack item = new ItemStack(icon);
            item.set(DataComponentTypes.CUSTOM_NAME, Text.literal(label));
            backing.setStack(idx, item);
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
