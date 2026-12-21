package com.example.ragdoll;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;

public final class Payloads {
    private Payloads() {}

    private static <T extends CustomPacketPayload> CustomPacketPayload.Type<T> type(String name) {
        return new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath("playerragdoll", name));
    }

    /** Client to server: true = launch me, false = I've recovered. */
    public record Request(boolean launch) implements CustomPacketPayload {
        public static final Type<Request> TYPE = Payloads.type("request");
        public static final StreamCodec<RegistryFriendlyByteBuf, Request> CODEC =
                StreamCodec.composite(ByteBufCodecs.BOOL, Request::launch, Request::new);

        @Override
        public Type<Request> type() { return TYPE; }
    }

    /** Server to clients: a player's ragdoll state. */
    public record State(int entityId, boolean active, Vec3 velocity, double bounciness) implements CustomPacketPayload {
        public static final Type<State> TYPE = Payloads.type("state");
        public static final StreamCodec<RegistryFriendlyByteBuf, State> CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, State::entityId,
                ByteBufCodecs.BOOL, State::active,
                Vec3.STREAM_CODEC, State::velocity,
                ByteBufCodecs.DOUBLE, State::bounciness,
                State::new);

        @Override
        public Type<State> type() { return TYPE; }
    }
}
