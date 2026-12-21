package com.example.ragdoll.mixin;

import com.example.ragdoll.client.PoseHolder;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Poses the six skin parts (and armor, which shares this model class). */
@Mixin(HumanoidModel.class)
public abstract class HumanoidModelMixin {
    @Shadow @Final public ModelPart head;
    @Shadow @Final public ModelPart body;
    @Shadow @Final public ModelPart rightArm;
    @Shadow @Final public ModelPart leftArm;
    @Shadow @Final public ModelPart rightLeg;
    @Shadow @Final public ModelPart leftLeg;

    @Inject(method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/HumanoidRenderState;)V", at = @At("TAIL"))
    private void ragdoll$pose(HumanoidRenderState state, CallbackInfo ci) {
        float[][] pose = ((PoseHolder) state).ragdoll$getPose();
        if (pose == null) return;
        ModelPart[] parts = {head, body, rightArm, leftArm, rightLeg, leftLeg};
        for (int i = 0; i < parts.length; i++) {
            float[] p = pose[i];
            parts[i].x = p[0];
            parts[i].y = p[1];
            parts[i].z = p[2];
            parts[i].xRot = p[3];
            parts[i].yRot = p[4];
            parts[i].zRot = p[5];
        }
    }
}
