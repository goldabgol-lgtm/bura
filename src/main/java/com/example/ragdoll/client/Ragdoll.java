package com.example.ragdoll.client;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.concurrent.ThreadLocalRandom;

/** Verlet skeleton. Particles are in world space. */
public final class Ragdoll {
    private static final double PX = 0.9375 / 16.0; // one player-model pixel in blocks
    private static final int NECK = 0, PELVIS = 1, HEAD = 2, L_SHOULDER = 3, R_SHOULDER = 4,
            L_HAND = 5, R_HAND = 6, L_HIP = 7, R_HIP = 8, L_FOOT = 9, R_FOOT = 10, COUNT = 11;

    private final Vec3[] pos = new Vec3[COUNT];
    private final Vec3[] prev = new Vec3[COUNT]; // Verlet history (encodes velocity)
    private final Vec3[] old = new Vec3[COUNT];  // last tick, for render interpolation
    private final double[][] links = new double[32][];
    private int linkCount;
    private Vec3 lastEntityPos;
    private Vec3 lastVelocity = Vec3.ZERO;
    private int age;

    public Ragdoll(Entity entity) {
        reset(entity);
        int[] torso = {NECK, PELVIS, L_SHOULDER, R_SHOULDER, L_HIP, R_HIP};
        for (int i = 0; i < torso.length; i++) {
            for (int j = i + 1; j < torso.length; j++) link(torso[i], torso[j], false);
        }
        link(NECK, HEAD, false);
        link(L_SHOULDER, L_HAND, false);
        link(R_SHOULDER, R_HAND, false);
        link(L_HIP, L_FOOT, false);
        link(R_HIP, R_FOOT, false);
        // Minimum distances stop the body folding through itself
        link(PELVIS, HEAD, true, 16 * PX);
        link(PELVIS, L_HAND, true, 5 * PX);
        link(PELVIS, R_HAND, true, 5 * PX);
        link(NECK, L_FOOT, true, 12 * PX);
        link(NECK, R_FOOT, true, 12 * PX);
        link(L_FOOT, R_FOOT, true, 4 * PX);
    }

    public static Vec3 leftOf(float yawDegrees) {
        double yaw = Math.toRadians(yawDegrees);
        return new Vec3(Math.cos(yaw), 0, Math.sin(yaw));
    }

    private void reset(Entity entity) {
        Vec3 base = entity.position();
        Vec3 left = leftOf(entity.getYRot());
        pos[NECK] = base.add(0, 24 * PX, 0);
        pos[PELVIS] = base.add(0, 12 * PX, 0);
        pos[HEAD] = pos[NECK].add(0, 8 * PX, 0);
        pos[L_SHOULDER] = pos[NECK].add(left.scale(5 * PX)).add(0, -2 * PX, 0);
        pos[R_SHOULDER] = pos[NECK].add(left.scale(-5 * PX)).add(0, -2 * PX, 0);
        pos[L_HAND] = pos[L_SHOULDER].add(0, -10 * PX, 0);
        pos[R_HAND] = pos[R_SHOULDER].add(0, -10 * PX, 0);
        pos[L_HIP] = pos[PELVIS].add(left.scale(1.9 * PX));
        pos[R_HIP] = pos[PELVIS].add(left.scale(-1.9 * PX));
        pos[L_FOOT] = pos[L_HIP].add(0, -12 * PX, 0);
        pos[R_FOOT] = pos[R_HIP].add(0, -12 * PX, 0);
        for (int i = 0; i < COUNT; i++) prev[i] = old[i] = pos[i];
        lastEntityPos = base;
    }

    private void link(int a, int b, boolean minimumOnly) {
        link(a, b, minimumOnly, pos[a].distanceTo(pos[b]));
    }

    private void link(int a, int b, boolean minimumOnly, double length) {
        links[linkCount++] = new double[] {a, b, length, minimumOnly ? 1 : 0};
    }

    /** Adds angular velocity (radians per tick) around the torso. */
    public void spin(Vec3 omega) {
        Vec3 center = pos[NECK].add(pos[PELVIS]).scale(0.5);
        for (int i = 0; i < COUNT; i++) {
            prev[i] = prev[i].subtract(omega.cross(pos[i].subtract(center)));
        }
    }

    public void tick(Entity entity, double bounce) {
        Vec3 now = entity.position();
        Vec3 velocity = now.subtract(lastEntityPos);
        if (velocity.lengthSqr() > 64) { // teleported
            reset(entity);
            return;
        }
        lastEntityPos = now;
        age++;

        // Simulate in the player's moving frame; old[] keeps the collision-free start
        for (int i = 0; i < COUNT; i++) {
            old[i] = pos[i];
            Vec3 inertia = pos[i].subtract(prev[i]).scale(entity.onGround() ? 0.85 : 0.985);
            prev[i] = pos[i].add(velocity);
            pos[i] = prev[i].add(inertia).add(velocity.scale(-0.012)).add(0, -0.035, 0);
        }

        // A sharp change in velocity means we bounced: tumble
        if (age > 2 && velocity.distanceTo(lastVelocity) > 0.35) {
            ThreadLocalRandom r = ThreadLocalRandom.current();
            spin(new Vec3(r.nextDouble(-0.4, 0.4), r.nextDouble(-0.25, 0.25), r.nextDouble(-0.4, 0.4)));
        }
        lastVelocity = velocity;

        for (int iteration = 0; iteration < 10; iteration++) {
            for (int i = 0; i < linkCount; i++) solve(links[i]);
        }

        // Pin the torso to the real (server-synced) player position
        double height = Math.max(0.35, 1.05 - age * 0.07);
        Vec3 shift = now.add(0, height, 0).subtract(pos[NECK].add(pos[PELVIS]).scale(0.5));
        for (int i = 0; i < COUNT; i++) {
            pos[i] = pos[i].add(shift);
            prev[i] = prev[i].add(shift);
            collide(entity.level(), i, bounce);
        }
    }

    private void solve(double[] link) {
        int a = (int) link[0], b = (int) link[1];
        Vec3 delta = pos[b].subtract(pos[a]);
        double length = delta.length();
        if (length < 1.0E-6 || (link[3] == 1 && length >= link[2])) return;
        Vec3 fix = delta.scale(0.5 * (length - link[2]) / length);
        pos[a] = pos[a].add(fix);
        pos[b] = pos[b].subtract(fix);
    }

    private static boolean free(Level level, double x, double y, double z) {
        double r = 0.07;
        return level.noCollision(new AABB(x - r, y - r, z - r, x + r, y + r, z + r));
    }

    private void collide(Level level, int i, double bounce) {
        Vec3 from = old[i], to = pos[i];
        if (!free(level, from.x, from.y, from.z)) return; // let stuck particles escape
        Vec3 v = to.subtract(prev[i]);
        double x = to.x, y = from.y, z = from.z;
        double vx = v.x, vy = v.y, vz = v.z;
        if (!free(level, x, y, z)) { x = from.x; vx = -vx * bounce; }
        y = to.y;
        if (!free(level, x, y, z)) { y = from.y; vy = -vy * bounce; vx *= 0.7; vz *= 0.7; }
        z = to.z;
        if (!free(level, x, y, z)) { z = from.z; vz = -vz * bounce; }
        pos[i] = new Vec3(x, y, z);
        prev[i] = pos[i].subtract(vx, vy, vz);
    }

    /**
     * Returns {x, y, z, xRot, yRot, zRot} for head, body, right arm, left arm,
     * right leg, left leg in model space (assumes the render state's bodyRot is 180).
     */
    public float[][] pose(Vec3 origin, float partialTick) {
        Vec3[] m = new Vec3[COUNT];
        for (int i = 0; i < COUNT; i++) {
            Vec3 w = old[i].lerp(pos[i], partialTick).subtract(origin).scale(1 / 0.9375);
            m[i] = new Vec3(-w.x * 16, (1.501 - w.y) * 16, w.z * 16);
        }
        Vec3 side = m[L_SHOULDER].subtract(m[R_SHOULDER]).normalize();
        return new float[][] {
                part(m[NECK], m[NECK].subtract(m[HEAD]), side),
                part(m[NECK], m[PELVIS].subtract(m[NECK]), side),
                part(m[R_SHOULDER], m[R_HAND].subtract(m[R_SHOULDER]), side),
                part(m[L_SHOULDER], m[L_HAND].subtract(m[L_SHOULDER]), side),
                part(m[R_HIP], m[R_FOOT].subtract(m[R_HIP]), side),
                part(m[L_HIP], m[L_FOOT].subtract(m[L_HIP]), side)
        };
    }

    /** Builds an orthonormal basis with +Y along the limb, as ZYX Euler angles. */
    private static float[] part(Vec3 pivot, Vec3 axis, Vec3 side) {
        Vec3 y = axis.normalize();
        Vec3 x = side.subtract(y.scale(side.dot(y)));
        if (x.lengthSqr() < 1.0E-4) x = y.cross(new Vec3(0, 0, 1));
        x = x.normalize();
        Vec3 z = x.cross(y);
        return new float[] {
                (float) pivot.x, (float) pivot.y, (float) pivot.z,
                (float) Math.atan2(y.z, z.z),
                (float) Math.asin(Math.max(-1, Math.min(1, -x.z))),
                (float) Math.atan2(x.y, x.x)
        };
    }
}
