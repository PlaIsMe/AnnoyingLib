package com.pla.annoyinglib.mixin.compat.epicfight;

import com.llamalad7.mixinextras.sugar.Local;
import com.pla.annoyinglib.client.cape.PlayerPhysicsCapeLayer;
import net.minecraft.client.player.AbstractClientPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "yesman.epicfight.client.renderer.patched.layer.PatchedCapeLayer", remap = false)
public abstract class PatchedCapeLayerMixin {
    @Inject(method = "renderLayer", at = @At(value = "FIELD", target = "Lyesman/epicfight/config/ClientConfig;enableCosmetics:Z"),
            cancellable = true, require = 0)
    private void annoyingLib$hideAccountCapeForEquippedCape(CallbackInfo callback,
                                                            @Local(argsOnly = true) AbstractClientPlayer player) {
        if (PlayerPhysicsCapeLayer.replacesCosmeticCape(player)) callback.cancel();
    }
}
