package com.example.ragdoll.mixin;

import com.example.ragdoll.client.PoseHolder;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(HumanoidRenderState.class)
public abstract class HumanoidRenderStateMixin implements PoseHolder {
    @Unique
    private float[][] ragdoll$pose;

    @Override
    public float[][] ragdoll$getPose() { return ragdoll$pose; }

    @Override
    public void ragdoll$setPose(float[][] pose) { ragdoll$pose = pose; }
}
