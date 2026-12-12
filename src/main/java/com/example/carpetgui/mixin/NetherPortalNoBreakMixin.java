package com.example.carpetgui.mixin;

import com.example.carpetgui.PortalItems;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.NetherPortalBlock;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.WorldView;
import net.minecraft.world.tick.ScheduledTickView;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(NetherPortalBlock.class)
public abstract class NetherPortalNoBreakMixin {

    @Inject(method = "getStateForNeighborUpdate", at = @At("HEAD"), cancellable = true)
    private void carpetgui$keepPortalWithoutObsidian(BlockState state, WorldView world, ScheduledTickView tickView,
                                                     BlockPos pos, Direction direction, BlockPos neighborPos,
                                                     BlockState neighborState, Random random,
                                                     CallbackInfoReturnable<BlockState> cir) {
        if (PortalItems.keepFloatingPortals) {
            cir.setReturnValue(state);
        }
    }

    @Inject(method = "getPickStack", at = @At("HEAD"), cancellable = true)
    private void carpetgui$pickNetherPortal(WorldView world, BlockPos pos, BlockState state, boolean includeData,
                                            CallbackInfoReturnable<ItemStack> cir) {
        Item item = Blocks.NETHER_PORTAL.asItem();
        if (item != Items.AIR) {
            cir.setReturnValue(new ItemStack(item));
        }
    }
}
