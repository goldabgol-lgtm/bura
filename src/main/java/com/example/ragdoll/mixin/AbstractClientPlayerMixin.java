package com.example.ragdoll.mixin;

import com.example.ragdoll.client.ClientRagdolls;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractClientPlayer.class)
public abstract class AbstractClientPlayerMixin {
    /** Speed-based FOV boost. The camera already eases between values. */
    @Inject(method = "getFieldOfViewModifier", at = @At("RETURN"), cancellable = true)
    private void ragdoll$fov(boolean firstPerson, float effectScale, CallbackInfoReturnable<Float> cir) {
        if ((Object) this instanceof LocalPlayer player && ClientRagdolls.isLocalActive()) {
            float speed = (float) Math.min(player.getDeltaMovement().length() / 2.5, 1.0);
            cir.setReturnValue(cir.getReturnValueF() * (1.0F + 0.4F * speed * effectScale));
        }
    }
}
