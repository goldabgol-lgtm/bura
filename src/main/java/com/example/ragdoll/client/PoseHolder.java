package com.example.ragdoll.client;

/** Added to HumanoidRenderState by mixin. */
public interface PoseHolder {
    float[][] ragdoll$getPose();

    void ragdoll$setPose(float[][] pose);
}
