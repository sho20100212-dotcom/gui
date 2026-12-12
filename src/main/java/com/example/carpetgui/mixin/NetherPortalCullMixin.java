package com.example.carpetgui.mixin;

import net.minecraft.block.AbstractBlock;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.NetherPortalBlock;
import net.minecraft.util.math.Direction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractBlock.class)
public abstract class NetherPortalCullMixin {

    @Inject(method = "isSideInvisible", at = @At("HEAD"), cancellable = true)
    private void carpetgui$cullConnectedNetherPortals(BlockState state, BlockState stateFrom, Direction direction,
                                                     CallbackInfoReturnable<Boolean> cir) {
        if (state.isOf(Blocks.NETHER_PORTAL) && stateFrom.isOf(Blocks.NETHER_PORTAL)) {
            if (state.get(NetherPortalBlock.AXIS) == stateFrom.get(NetherPortalBlock.AXIS)) {
                cir.setReturnValue(true);
            }
        }
    }
}
