package com.cloudxmc.cloudcape.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.player.PlayerCapeModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;

public final class CloudCapeLayer extends RenderLayer<AvatarRenderState, net.minecraft.client.model.player.PlayerModel> {
    private final PlayerCapeModel capeModel;

    public CloudCapeLayer(RenderLayerParent<AvatarRenderState, net.minecraft.client.model.player.PlayerModel> parent,
                          EntityModelSet models) {
        super(parent);
        capeModel = new PlayerCapeModel(models.bakeLayer(ModelLayers.PLAYER_CAPE));
    }

    @Override
    public void submit(PoseStack poseStack, SubmitNodeCollector collector, int light,
                       AvatarRenderState state, float limbSwing, float limbSwingAmount) {
        if (state.isInvisible || !state.showCape) return;
        Player player = Minecraft.getInstance().level == null ? null
                : Minecraft.getInstance().level.getEntity(state.id) instanceof Player found ? found : null;
        if (player == null || player.isFallFlying()) return;
        var texture = CloudCAPEClient.RUNTIME.capeTexture(player.getUUID());
        if (texture == null) return;
        capeModel.setupAnim(state);
        RenderLayer.renderColoredCutoutModel(capeModel, texture, poseStack, collector, light, state,
                0xFFFFFFFF, OverlayTexture.NO_OVERLAY);
    }
}
