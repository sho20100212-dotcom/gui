package com.example.carpetgui.mixin;

import com.example.carpetgui.CarpetGuiCommon;
import net.minecraft.entity.mob.PiglinBrain;
import net.minecraft.entity.mob.PiglinEntity;
import net.minecraft.server.world.ServerWorld;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * モブインベントリ画面からピグリンのオフハンドに手動で置いた装備が、
 * バニラの PiglinBrain.consumeOffHandItem によって勝手に別スロットへ移動されるのを防ぎます。
 */
@Mixin(PiglinBrain.class)
public abstract class PiglinOffhandKeepMixin {

    @Inject(method = "consumeOffHandItem", at = @At("HEAD"), cancellable = true)
    private static void carpetgui$keepManualOffhandItem(ServerWorld world, PiglinEntity piglin, boolean barter, CallbackInfo ci) {
        if (piglin.getCommandTags().contains(CarpetGuiCommon.KEEP_OFFHAND_TAG)) {
            ci.cancel();
        }
    }
}
