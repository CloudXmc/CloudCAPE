package com.cloudxmc.cloudcape.client.mixin;

import com.cloudxmc.cloudcape.client.CloudCAPEClient;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.EquipmentLayerRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.resources.ResourceKey;
import net.minecraft.client.resources.model.EquipmentClientInfo;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.client.model.Model;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(EquipmentLayerRenderer.class)
abstract class ElytraLayerMixin {
    @Inject(method = "renderLayers(Lnet/minecraft/client/resources/model/EquipmentClientInfo$LayerType;Lnet/minecraft/resources/ResourceKey;Lnet/minecraft/client/model/Model;Ljava/lang/Object;Lnet/minecraft/world/item/ItemStack;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;II)V",
            at = @At("HEAD"), cancellable = true)
    private void cloudcape$replaceElytraTexture(EquipmentClientInfo.LayerType layerType, ResourceKey<?> equipmentAsset,
                                                 Model model, Object renderState, ItemStack stack, PoseStack poseStack,
                                                 SubmitNodeCollector collector, int packedLight, int overlay,
                                                 CallbackInfo ci) {
        if (stack.is(Items.ELYTRA) && renderState instanceof AvatarRenderState state
                && Minecraft.getInstance().level != null
                && Minecraft.getInstance().level.getEntity(state.id) instanceof net.minecraft.world.entity.player.Player player
                && CloudCAPEClient.RUNTIME.elytraTexture(player.getUUID()) != null) ci.cancel();
    }
}
