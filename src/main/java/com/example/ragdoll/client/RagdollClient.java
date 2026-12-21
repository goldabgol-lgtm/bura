package com.example.ragdoll.client;

import com.example.ragdoll.Payloads;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;

public class RagdollClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        KeyMapping.Category category = KeyMapping.Category.register(
                Identifier.fromNamespaceAndPath("playerragdoll", "main"));
        KeyMapping key = KeyMappingHelper.registerKeyMapping(
                new KeyMapping("key.playerragdoll.launch", InputConstants.KEY_R, category));

        ClientPlayNetworking.registerGlobalReceiver(Payloads.State.TYPE,
                (payload, context) -> ClientRagdolls.accept(context.client(), payload));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (key.consumeClick()) ClientRagdolls.toggle(client);
            ClientRagdolls.tick(client);
        });

        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) ->
                client.execute(() -> ClientRagdolls.clear(client)));
    }
}
