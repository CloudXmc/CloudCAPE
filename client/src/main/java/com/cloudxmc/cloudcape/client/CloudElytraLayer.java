package com.cloudxmc.cloudcape.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.object.equipment.ElytraModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;

public final class CloudElytraLayer extends RenderLayer<AvatarRenderState, net.minecraft.client.model.player.PlayerModel> {
    private final ElytraModel elytraModel;

    public CloudElytraLayer(RenderLayerParent<AvatarRenderState, net.minecraft.client.model.player.PlayerModel> parent,
                            EntityModelSet models) {
        super(parent);
        elytraModel = new ElytraModel(models.bakeLayer(ModelLayers.ELYTRA));
    }

    @Override
    public void submit(PoseStack poseStack, SubmitNodeCollector collector, int light,
                       AvatarRenderState state, float limbSwing, float limbSwingAmount) {
        if (state.isInvisible || !state.chestEquipment.is(Items.ELYTRA)) return;
        Player player = Minecraft.getInstance().level == null ? null
                : Minecraft.getInstance().level.getEntity(state.id) instanceof Player found ? found : null;
        if (player == null) return;
        var texture = CloudCAPEClient.RUNTIME.elytraTexture(player.getUUID());
        if (texture == null) return;
        elytraModel.setupAnim(state);
        RenderLayer.renderColoredCutoutModel(elytraModel, texture, poseStack, collector, light, state,
                0xFFFFFFFF, OverlayTexture.NO_OVERLAY);
    }
}
