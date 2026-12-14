package com.example.carpetgui;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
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
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.resource.featuretoggle.FeatureFlags;
import net.minecraft.screen.GenericContainerScreenHandler;
import net.minecraft.screen.PlayerScreenHandler;
import net.minecraft.screen.ScreenHandlerType;
import net.minecraft.screen.SimpleNamedScreenHandlerFactory;
import net.minecraft.screen.slot.Slot;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;

public class CarpetGuiCommon implements ModInitializer {
    public static volatile boolean mobInventoryEnabled = true;

    public static ScreenHandlerType<MobInventoryScreenHandler> MOB_INVENTORY_SCREEN_HANDLER;

    @Override
    public void onInitialize() {
        MOB_INVENTORY_SCREEN_HANDLER = Registry.register(
                Registries.SCREEN_HANDLER,
                Identifier.of("carpetgui", "mob_inventory"),
                new ScreenHandlerType<>(MobInventoryScreenHandler::new, FeatureFlags.VANILLA_FEATURES)
        );

        // 左クリック（既存挙動）でモブインベントリを開く
        AttackEntityCallback.EVENT.register((player, world, hand, entity, hitResult) ->
                tryOpenMobInventory(player, world.isClient, hand, entity));

        // スニーク＋右クリックでもモブインベントリを開く
        UseEntityCallback.EVENT.register((player, world, hand, entity, hitResult) -> {
            if (!player.isSneaking()) {
                return ActionResult.PASS;
            }
            return tryOpenMobInventory(player, world.isClient, hand, entity);
        });
    }

    private static ActionResult tryOpenMobInventory(PlayerEntity player, boolean isClient, Hand hand, Object entity) {
        if (!mobInventoryEnabled || hand != Hand.MAIN_HAND || player.isSpectator()) {
            return ActionResult.PASS;
        }
        if (!(entity instanceof MobEntity mob)) {
            return ActionResult.PASS;
        }
        if (!player.isCreative() && !player.hasPermissionLevel(2)) {
            return ActionResult.PASS;
        }
        if (isClient) {
            return ActionResult.SUCCESS;
        }
        player.openHandledScreen(new SimpleNamedScreenHandlerFactory(
                (syncId, playerInv, p) -> new MobInventoryScreenHandler(syncId, playerInv, mob),
                mob.getDisplayName().copy().append("'s Inventory")
        ));
        return ActionResult.SUCCESS;
    }

    private static boolean isLockFiller(ItemStack stack) {
        return stack.isOf(Items.STRUCTURE_VOID)
                && Text.literal(" ").equals(stack.get(DataComponentTypes.CUSTOM_NAME));
    }

    public static class MobInventoryScreenHandler extends GenericContainerScreenHandler {
        private static final Identifier EMPTY_MAINHAND_SLOT_TEXTURE = Identifier.ofVanilla("container/slot/sword");

        // 1行目レイアウト:
        // [0:ロック] [1:頭] [2:胴] [3:脚] [4:足] [5:ロック] [6:メインハンド] [7:オフハンド] [8:ロック]
        private static final int[] EQUIP_SLOT_INDICES = {1, 2, 3, 4, 6, 7};
        private static final EquipmentSlot[] EQUIP_SLOTS = {
                EquipmentSlot.HEAD,
                EquipmentSlot.CHEST,
                EquipmentSlot.LEGS,
                EquipmentSlot.FEET,
                EquipmentSlot.MAINHAND,
                EquipmentSlot.OFFHAND
        };
        private static final Identifier[] EQUIP_BG_SPRITES = {
                PlayerScreenHandler.EMPTY_HELMET_SLOT_TEXTURE,
                PlayerScreenHandler.EMPTY_CHESTPLATE_SLOT_TEXTURE,
                PlayerScreenHandler.EMPTY_LEGGINGS_SLOT_TEXTURE,
                PlayerScreenHandler.EMPTY_BOOTS_SLOT_TEXTURE,
                EMPTY_MAINHAND_SLOT_TEXTURE,
                PlayerScreenHandler.EMPTY_OFF_HAND_SLOT_TEXTURE
        };
        private static final int[] ROW1_LOCKED_INDICES = {0, 5, 8};

        private final MobEntity mob;
        private boolean hasBodyArmorSlot = false;

        /** クライアント側コンストラクタ（防具・メインハンド・オフハンドの枠アイコンを表示） */
        public MobInventoryScreenHandler(int syncId, PlayerInventory playerInv) {
            this(syncId, playerInv, null);
        }

        /** サーバー側コンストラクタ */
        public MobInventoryScreenHandler(int syncId, PlayerInventory playerInv, MobEntity mob) {
            super(MOB_INVENTORY_SCREEN_HANDLER, syncId, playerInv, new SimpleInventory(18), 2);
            this.mob = mob;
            Inventory backing = this.getInventory();

            // 1行目の装備枠 (頭・胴・脚・足・メインハンド・オフハンド)
            for (int i = 0; i < EQUIP_SLOTS.length; i++) {
                int slotIdx = EQUIP_SLOT_INDICES[i];
                EquipmentSlot eq = EQUIP_SLOTS[i];
                if (mob != null) {
                    backing.setStack(slotIdx, mob.getEquippedStack(eq).copy());
                }
                Slot old = this.slots.get(slotIdx);
                Slot rep = new EquipmentBackingSlot(backing, slotIdx, old.x, old.y, mob, eq, EQUIP_BG_SPRITES[i]);
                rep.id = old.id;
                this.slots.set(slotIdx, rep);
            }

            // 1行目のロック枠 (0, 5, 8)
            for (int idx : ROW1_LOCKED_INDICES) {
                lockSlot(backing, idx);
            }

            // 2行目 (9..17): ピグリン・村人・略奪者・アレイ等の内部インベントリ／動物用ボディ防具
            if (mob != null) {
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
                } else if (mob.canUseSlot(EquipmentSlot.BODY)) {
                    this.hasBodyArmorSlot = true;
                    backing.setStack(9, mob.getEquippedStack(EquipmentSlot.BODY).copy());
                    Slot old = this.slots.get(9);
                    Slot rep = new EquipmentBackingSlot(backing, 9, old.x, old.y, mob, EquipmentSlot.BODY, null);
                    rep.id = old.id;
                    this.slots.set(9, rep);
                    for (int i = 10; i < 18; i++) {
                        lockSlot(backing, i);
                    }
                } else {
                    for (int i = 9; i < 18; i++) {
                        lockSlot(backing, i);
                    }
                }
            } else {
                // クライアント側: 2行目のロック枠をハイライト・ドラッグ不可にする
                for (int i = 9; i < 18; i++) {
                    Slot old = this.slots.get(i);
                    Slot rep = new ClientRow2Slot(backing, i, old.x, old.y);
                    rep.id = old.id;
                    this.slots.set(i, rep);
                }
            }
        }

        private void lockSlot(Inventory backing, int idx) {
            if (this.mob != null) {
                ItemStack filler = new ItemStack(Items.STRUCTURE_VOID);
                filler.set(DataComponentTypes.CUSTOM_NAME, Text.literal(" "));
                backing.setStack(idx, filler);
            }
            Slot old = this.slots.get(idx);
            Slot rep = new LockedSlot(backing, idx, old.x, old.y);
            rep.id = old.id;
            this.slots.set(idx, rep);
        }

        private void syncFromMob() {
            if (this.mob == null) return;
            Inventory backing = this.getInventory();
            for (int i = 0; i < EQUIP_SLOTS.length; i++) {
                int slotIdx = EQUIP_SLOT_INDICES[i];
                ItemStack live = this.mob.getEquippedStack(EQUIP_SLOTS[i]);
                if (!ItemStack.areEqual(backing.getStack(slotIdx), live)) {
                    backing.setStack(slotIdx, live.copy());
                }
            }
            if (this.hasBodyArmorSlot) {
                ItemStack liveBody = this.mob.getEquippedStack(EquipmentSlot.BODY);
                if (!ItemStack.areEqual(backing.getStack(9), liveBody)) {
                    backing.setStack(9, liveBody.copy());
                }
            }
        }

        @Override
        public void sendContentUpdates() {
            syncFromMob();
            super.sendContentUpdates();
        }

        @Override
        public ItemStack quickMove(PlayerEntity player, int slotIndex) {
            if (slotIndex < 0 || slotIndex >= this.slots.size()) {
                return ItemStack.EMPTY;
            }
            Slot slot = this.slots.get(slotIndex);
            if (slot instanceof LockedSlot || !slot.hasStack() || isLockFiller(slot.getStack())) {
                return ItemStack.EMPTY;
            }
            ItemStack moved = super.quickMove(player, slotIndex);
            if (slot instanceof EquipmentBackingSlot eqSlot) {
                eqSlot.syncToMob();
            }
            return moved;
        }

        @Override
        public boolean canUse(PlayerEntity player) {
            if (this.mob == null) {
                return true;
            }
            return !mob.isRemoved() && mob.isAlive() && player.squaredDistanceTo(mob) <= 64.0;
        }
    }

    private static final class EquipmentBackingSlot extends Slot {
        private final MobEntity mob;
        private final EquipmentSlot eqSlot;
        private final Identifier bgSprite;

        EquipmentBackingSlot(Inventory inventory, int index, int x, int y,
                             MobEntity mob, EquipmentSlot eqSlot, Identifier bgSprite) {
            super(inventory, index, x, y);
            this.mob = mob;
            this.eqSlot = eqSlot;
            this.bgSprite = bgSprite;
        }

        @Override
        public Identifier getBackgroundSprite() {
            return this.bgSprite;
        }

        @Override
        public boolean canInsert(ItemStack stack) {
            return true;
        }

        @Override
        public boolean canTakeItems(PlayerEntity playerEntity) {
            return true;
        }

        void syncToMob() {
            if (this.mob != null) {
                this.mob.equipStack(this.eqSlot, this.getStack().copy());
            }
        }

        @Override
        public void setStack(ItemStack stack) {
            super.setStack(stack);
            syncToMob();
        }

        @Override
        public void setStackNoCallbacks(ItemStack stack) {
            super.setStackNoCallbacks(stack);
            syncToMob();
        }

        @Override
        public void onTakeItem(PlayerEntity player, ItemStack stack) {
            super.onTakeItem(player, stack);
            syncToMob();
        }

        @Override
        public void markDirty() {
            super.markDirty();
            syncToMob();
        }
    }

    private static final class ClientRow2Slot extends Slot {
        ClientRow2Slot(Inventory inventory, int index, int x, int y) {
            super(inventory, index, x, y);
        }

        @Override
        public boolean canInsert(ItemStack stack) {
            return !isLockFiller(this.getStack());
        }

        @Override
        public boolean canTakeItems(PlayerEntity playerEntity) {
            return !isLockFiller(this.getStack());
        }

        @Override
        public boolean canBeHighlighted() {
            return !isLockFiller(this.getStack());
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
