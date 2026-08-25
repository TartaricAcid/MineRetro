package com.github.tartaricacid.mineretro.client.render;

import com.github.tartaricacid.mineretro.common.world.ArcadeMachineBlockEntity;
import com.github.tartaricacid.mineretro.common.world.ArcadeMachineBlock;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;

public final class ArcadeMachineBlockEntityRenderer implements BlockEntityRenderer<ArcadeMachineBlockEntity> {
    public ArcadeMachineBlockEntityRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(ArcadeMachineBlockEntity machine, float partialTick, PoseStack poseStack,
                       MultiBufferSource bufferSource, int packedLight, int packedOverlay) {
        ArcadeMachineFrameCache.FrameTexture frame = ArcadeMachineFrameCache.frameAt(machine.getBlockPos());
        if (frame != null) {
            frame.uploadPending(machine.screenShaderIds());
        }
        if (frame == null || !frame.isReady()) {
            return;
        }

        var builder = bufferSource.getBuffer(RenderType.entityTranslucent(frame.location()));
        poseStack.pushPose();
        poseStack.translate(0.5F, 0.0F, 0.5F);
        poseStack.mulPose(Axis.YP.rotationDegrees(screenRotation(machine)));
        poseStack.translate(-0.5F, 0.0F, -0.5F);
        var pose = poseStack.last().pose();
        var normal = poseStack.last().normal();
        builder.vertex(pose, 3.1F / 16.0F, 6.1F / 16.0F, 4.0F / 16.0F - 0.002F)
                .color(255, 255, 255, 255).uv(1.0F, 1.0F).overlayCoords(packedOverlay).uv2(LightTexture.FULL_BRIGHT).normal(normal, 0, 0, -1).endVertex();
        builder.vertex(pose, 12.9F / 16.0F, 6.1F / 16.0F, 4.0F / 16.0F - 0.002F)
                .color(255, 255, 255, 255).uv(0.0F, 1.0F).overlayCoords(packedOverlay).uv2(LightTexture.FULL_BRIGHT).normal(normal, 0, 0, -1).endVertex();
        builder.vertex(pose, 12.9F / 16.0F, 13.9F / 16.0F, 4.0F / 16.0F - 0.002F)
                .color(255, 255, 255, 255).uv(0.0F, 0.0F).overlayCoords(packedOverlay).uv2(LightTexture.FULL_BRIGHT).normal(normal, 0, 0, -1).endVertex();
        builder.vertex(pose, 3.1F / 16.0F, 13.9F / 16.0F, 4.0F / 16.0F - 0.002F)
                .color(255, 255, 255, 255).uv(1.0F, 0.0F).overlayCoords(packedOverlay).uv2(LightTexture.FULL_BRIGHT).normal(normal, 0, 0, -1).endVertex();
        poseStack.popPose();
    }

    private static float screenRotation(ArcadeMachineBlockEntity machine) {
        return switch (machine.getBlockState().getValue(ArcadeMachineBlock.FACING)) {
            case NORTH -> 0.0F;
            case EAST -> 270.0F;
            case SOUTH -> 180.0F;
            case WEST -> 90.0F;
            default -> 0.0F;
        };
    }

    @Override
    public boolean shouldRenderOffScreen(ArcadeMachineBlockEntity machine) {
        return true;
    }
}
