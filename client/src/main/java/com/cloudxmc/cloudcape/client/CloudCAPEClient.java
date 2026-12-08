package com.cloudxmc.cloudcape.client;

import com.cloudxmc.cloudcape.client.net.CapeClientNetwork;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityFeatureRendererRegistrationCallback;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityType;
import org.lwjgl.glfw.GLFW;

public final class CloudCAPEClient implements ClientModInitializer {
    public static final ClientRuntime RUNTIME = new ClientRuntime();
    private static KeyMapping openWardrobe;

    @Override
    public void onInitializeClient() {
        CapeClientNetwork.register();
        openWardrobe = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.cloudcape.open_menu", GLFW.GLFW_KEY_Y, KeyMapping.Category.MISC));
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (openWardrobe.consumeClick()) {
                if (client.player != null && client.screen == null) client.setScreen(new CapeWardrobeScreen(client.screen));
            }
            RUNTIME.tick(client);
        });
        ClientTickEvents.START_CLIENT_TICK.register(client -> {
            if (client.level == null && RUNTIME.isConnected()) RUNTIME.clearSession();
        });
        ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> RUNTIME.connected());
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> RUNTIME.clearSession());
        LivingEntityFeatureRendererRegistrationCallback.EVENT.register((entityType, renderer, helper, context) -> {
            if (entityType == EntityType.PLAYER && renderer instanceof AvatarRenderer<?> avatar) {
                helper.register(new CloudCapeLayer(avatar, context.getModelSet()));
                helper.register(new CloudElytraLayer(avatar, context.getModelSet()));
            }
        });
    }
}
