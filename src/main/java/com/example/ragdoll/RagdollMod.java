package com.example.ragdoll;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.EntityTrackingEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class RagdollMod implements ModInitializer {
    private static final int MAX_TICKS = 700;
    private static final int LANDING_GRACE = 60;

    private static final class Flight {
        int ticks;
        int grace = -1; // -1 while ragdolled, then counts down
    }

    private final Map<UUID, Flight> flights = new HashMap<>();
    private RagdollConfig config;

    @Override
    public void onInitialize() {
        config = RagdollConfig.load();
        PayloadTypeRegistry.serverboundPlay().register(Payloads.Request.TYPE, Payloads.Request.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(Payloads.State.TYPE, Payloads.State.CODEC);

        ServerPlayNetworking.registerGlobalReceiver(Payloads.Request.TYPE, (payload, context) -> {
            ServerPlayer player = context.player();
            if (payload.launch()) launch(player);
            else stop(player);
        });

        ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) ->
                !(config.fallDamageImmunity
                        && entity instanceof ServerPlayer
                        && flights.containsKey(entity.getUUID())
                        && source.is(DamageTypeTags.IS_FALL)));

        ServerTickEvents.END_SERVER_TICK.register(server -> flights.entrySet().removeIf(entry -> {
            ServerPlayer player = server.getPlayerList().getPlayer(entry.getKey());
            if (player == null) return true;
            Flight flight = entry.getValue();
            boolean dead = !player.isAlive();
            if (flight.grace < 0 && (dead || player.isSpectator() || ++flight.ticks > MAX_TICKS)) stop(player);
            return dead || (flight.grace >= 0 && flight.grace-- == 0);
        }));

        EntityTrackingEvents.START_TRACKING.register((entity, watcher) -> {
            Flight flight = flights.get(entity.getUUID());
            if (flight != null && flight.grace < 0) {
                ServerPlayNetworking.send(watcher,
                        new Payloads.State(entity.getId(), true, Vec3.ZERO, config.bounciness));
            }
        });

        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) ->
                flights.remove(handler.getPlayer().getUUID()));
    }

    private void launch(ServerPlayer player) {
        Flight old = flights.get(player.getUUID());
        if ((old != null && old.grace < 0) || !player.isAlive() || player.isSpectator()
                || player.isSleeping() || player.isPassenger()) return;
        flights.put(player.getUUID(), new Flight());
        Vec3 velocity = player.getLookAngle().scale(config.launchPower).add(0, config.upwardLift, 0);
        broadcast(player, new Payloads.State(player.getId(), true, velocity, config.bounciness));
    }

    private void stop(ServerPlayer player) {
        Flight flight = flights.get(player.getUUID());
        if (flight == null || flight.grace >= 0) return;
        flight.grace = LANDING_GRACE;
        broadcast(player, new Payloads.State(player.getId(), false, Vec3.ZERO, config.bounciness));
    }

    private static void broadcast(ServerPlayer player, Payloads.State state) {
        ServerPlayNetworking.send(player, state);
        for (ServerPlayer watcher : PlayerLookup.tracking(player)) {
            if (watcher != player) ServerPlayNetworking.send(watcher, state);
        }
    }
}
