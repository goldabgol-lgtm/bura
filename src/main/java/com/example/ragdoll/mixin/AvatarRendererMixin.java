package com.example.ragdoll.mixin;

import com.example.ragdoll.client.ClientRagdolls;
import com.example.ragdoll.client.PoseHolder;
import com.example.ragdoll.client.Ragdoll;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AvatarRenderer.class)
public abstract class AvatarRendererMixin {
    @Inject(method = "extractRenderState(Lnet/minecraft/world/entity/Avatar;Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;F)V",
            at = @At("TAIL"))
    private void ragdoll$extract(Avatar avatar, AvatarRenderState state, float partialTick, CallbackInfo ci) {
        Ragdoll body = ClientRagdolls.body(avatar.getId());
        PoseHolder holder = (PoseHolder) state;
        if (body == null) {
            holder.ragdoll$setPose(null); // states can be reused
            return;
        }
        holder.ragdoll$setPose(body.pose(new Vec3(state.x, state.y, state.z), partialTick));
        // Remove every whole-body transform so the limbs are placed purely by physics
        state.bodyRot = 180.0F;
        state.yRot = 0.0F;
        state.xRot = 0.0F;
        state.isCrouching = false;
        state.isFallFlying = false;
        state.isAutoSpinAttack = false;
        state.swimAmount = 0.0F;
    }
}
