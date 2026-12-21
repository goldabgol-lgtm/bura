package com.example.ragdoll.client;

import com.example.ragdoll.Payloads;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;

/** Client-side state, plus the local player's flight physics. */
public final class ClientRagdolls {
    private static final Map<Integer, Double> ACTIVE = new HashMap<>(); // entity id -> bounciness
    private static final Map<Integer, Ragdoll> BODIES = new HashMap<>();

    private static CameraType previousCamera;
    private static boolean localActive;
    private static int localAge;
    private static int restTicks;
    private static double localBounce;

    private ClientRagdolls() {}

    public static boolean isLocalActive() { return localActive; }

    public static Ragdoll body(int entityId) { return BODIES.get(entityId); }

    static void toggle(Minecraft client) {
        if (client.player == null) return;
        if (localActive) {
            stopLocal(client);
        } else if (ClientPlayNetworking.canSend(Payloads.Request.TYPE)) {
            ClientPlayNetworking.send(new Payloads.Request(true));
        }
    }

    static void accept(Minecraft client, Payloads.State state) {
        LocalPlayer player = client.player;
        boolean local = player != null && player.getId() == state.entityId();
        BODIES.remove(state.entityId());
        if (!state.active()) {
            ACTIVE.remove(state.entityId());
            if (local && localActive) endLocal(client);
            return;
        }
        ACTIVE.put(state.entityId(), state.bounciness());
        if (!local) return;

        localActive = true;
        localAge = 0;
        restTicks = 0;
        localBounce = state.bounciness();
        if (previousCamera == null) previousCamera = client.options.getCameraType();
        client.options.setCameraType(CameraType.THIRD_PERSON_BACK);
        if (player.getAbilities().flying) {
            player.getAbilities().flying = false;
            player.onUpdateAbilities();
        }
        // Create the body before moving, so it starts from the standing pose
        Ragdoll body = new Ragdoll(player);
        body.spin(Ragdoll.leftOf(player.getYRot()).scale(0.32));
        BODIES.put(player.getId(), body);
        player.setDeltaMovement(state.velocity());
    }

    /** Replaces vanilla travel() for the ragdolled local player. */
    public static void travel(LocalPlayer player) {
        Vec3 wanted = player.getDeltaMovement().add(0, -0.08, 0);
        Vec3 before = player.position();
        player.move(MoverType.SELF, wanted);
        Vec3 moved = player.position().subtract(before);

        boolean hitX = Math.abs(moved.x - wanted.x) > 1.0E-4;
        boolean hitZ = Math.abs(moved.z - wanted.z) > 1.0E-4;
        double x = hitX ? -wanted.x * localBounce : wanted.x * 0.99;
        double y = wanted.y * 0.98;
        double z = hitZ ? -wanted.z * localBounce : wanted.z * 0.99;

        if (player.verticalCollision) {
            boolean hardHit = Math.abs(wanted.y) > 0.25;
            y = hardHit ? -wanted.y * localBounce : 0;
            double friction = hardHit ? 0.8 : 0.7;
            x *= friction;
            z *= friction;
        }
        Vec3 result = new Vec3(x, y, z);
        if (player.isInWater() || player.isInLava()) result = result.scale(0.8);
        player.setDeltaMovement(result);
    }

    static void tick(Minecraft client) {
        if (client.level == null || client.player == null) {
            if (localActive || !ACTIVE.isEmpty()) clear(client);
            return;
        }
        if (client.isPaused()) return;

        for (Map.Entry<Integer, Double> entry : ACTIVE.entrySet()) {
            Entity entity = client.level.getEntity(entry.getKey().intValue());
            if (entity == null) {
                BODIES.remove(entry.getKey());
                continue;
            }
            BODIES.computeIfAbsent(entry.getKey(), id -> new Ragdoll(entity))
                    .tick(entity, entry.getValue());
        }

        if (!localActive) return;
        LocalPlayer player = client.player;
        localAge++;
        Vec3 v = player.getDeltaMovement();
        boolean slow = v.horizontalDistanceSqr() < 0.0036 && Math.abs(v.y) < 0.1;
        boolean supported = player.onGround() || player.isInWater() || player.onClimbable();
        restTicks = localAge > 10 && slow && supported ? restTicks + 1 : 0;
        if (restTicks >= 15 || localAge > 600 || !player.isAlive() || player.isPassenger()) stopLocal(client);
    }

    private static void stopLocal(Minecraft client) {
        int id = client.player.getId();
        ACTIVE.remove(id);
        BODIES.remove(id);
        client.player.setDeltaMovement(Vec3.ZERO);
        if (ClientPlayNetworking.canSend(Payloads.Request.TYPE)) {
            ClientPlayNetworking.send(new Payloads.Request(false));
        }
        endLocal(client);
    }

    private static void endLocal(Minecraft client) {
        localActive = false;
        if (previousCamera != null) {
            client.options.setCameraType(previousCamera);
            previousCamera = null;
        }
    }

    static void clear(Minecraft client) {
        ACTIVE.clear();
        BODIES.clear();
        endLocal(client);
    }
}
