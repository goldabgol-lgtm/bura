package com.example.ragdoll.mixin;

import com.example.ragdoll.client.ClientRagdolls;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Player.class)
public abstract class PlayerMixin {
    @Inject(method = "travel", at = @At("HEAD"), cancellable = true)
    private void ragdoll$travel(Vec3 input, CallbackInfo ci) {
        if ((Object) this instanceof LocalPlayer player && ClientRagdolls.isLocalActive()) {
            ClientRagdolls.travel(player);
            ci.cancel();
        }
    }

    @Inject(method = "jumpFromGround", at = @At("HEAD"), cancellable = true)
    private void ragdoll$noJump(CallbackInfo ci) {
        if ((Object) this instanceof LocalPlayer && ClientRagdolls.isLocalActive()) ci.cancel();
    }
}
