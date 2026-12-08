package com.cloudxmc.cloudcape.client.mixin;

import com.cloudxmc.cloudcape.client.CloudCAPEClient;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.CapeLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(CapeLayer.class)
abstract class CapeLayerMixin {
    @Inject(method = "submit", at = @At("HEAD"), cancellable = true)
    private void cloudcape$replaceOfficialCape(PoseStack poseStack, SubmitNodeCollector collector, int packedLight,
                                                AvatarRenderState state, float yRot, float xRot, CallbackInfo ci) {
        if (Minecraft.getInstance().level == null) return;
        if (Minecraft.getInstance().level.getEntity(state.id) instanceof Player player
                && CloudCAPEClient.RUNTIME.hasCapeFor(player.getUUID())) ci.cancel();
    }
}
