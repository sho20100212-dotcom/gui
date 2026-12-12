package com.example.carpetgui.mixin;

import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.EndPortalBlock;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldView;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(EndPortalBlock.class)
public abstract class EndPortalPickMixin {

    @Inject(method = "getPickStack", at = @At("HEAD"), cancellable = true)
    private void carpetgui$pickEndPortal(WorldView world, BlockPos pos, BlockState state, boolean includeData,
                                         CallbackInfoReturnable<ItemStack> cir) {
        Item item = Blocks.END_PORTAL.asItem();
        if (item != Items.AIR) {
            cir.setReturnValue(new ItemStack(item));
        }
    }
}
