package com.example.ragdoll;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/** config/playerragdoll.json. The server's copy is authoritative. */
public final class RagdollConfig {
    public double launchPower = 2.6;   // blocks per tick along the look direction
    public double upwardLift = 0.9;    // extra blocks per tick straight up
    public double bounciness = 0.6;    // 0 = sack of potatoes, 0.95 = super ball
    public boolean fallDamageImmunity = true;

    public static RagdollConfig load() {
        Gson gson = new GsonBuilder().setPrettyPrinting().create();
        Path path = FabricLoader.getInstance().getConfigDir().resolve("playerragdoll.json");
        RagdollConfig config = new RagdollConfig();
        try {
            if (Files.exists(path)) {
                RagdollConfig read = gson.fromJson(Files.readString(path), RagdollConfig.class);
                if (read != null) config = read;
            } else {
                Files.writeString(path, gson.toJson(config));
            }
        } catch (IOException | RuntimeException e) {
            System.err.println("[playerragdoll] Bad config, using defaults: " + e.getMessage());
        }
        config.launchPower = clamp(config.launchPower, 0, 6);
        config.upwardLift = clamp(config.upwardLift, 0, 3);
        config.bounciness = clamp(config.bounciness, 0, 0.95);
        return config;
    }

    private static double clamp(double v, double min, double max) {
        return Math.max(min, Math.min(max, v));
    }
}
