package ru.flags;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;

@EventBusSubscriber(modid = Flags.ID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class FlagRender implements BlockEntityRenderer<FlagEntity> {
    private static final ResourceLocation POLE = ResourceLocation.withDefaultNamespace("textures/block/oak_planks.png");

    // Древко высотой h блоков (минимум 2) и полотно w x h у верхушки
    static void draw(Flags.FlagData d, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        float top = Math.max(2, d.height() + 1), r = 0.05f;
        var pole = buffers.getBuffer(RenderType.entityCutoutNoCull(POLE));
        quad(pole, pose, -r, 0, r, r, top, r, light, overlay);
        quad(pole, pose, -r, 0, -r, r, top, -r, light, overlay);
        quad(pole, pose, r, 0, r, r, top, -r, light, overlay);
        quad(pole, pose, -r, 0, -r, -r, top, r, light, overlay);
        var cloth = buffers.getBuffer(RenderType.entityCutoutNoCull(ClientFlags.texture(d.image())));
        quad(cloth, pose, r, top - d.height(), 0, r + d.width(), top, 0, light, overlay);
    }

    private static void quad(VertexConsumer v, PoseStack stack, float x1, float y1, float z1,
                             float x2, float y2, float z2, int light, int overlay) {
        var p = stack.last();
        float[][] points = {{x1, y1, z1, 0, 1}, {x2, y1, z2, 1, 1}, {x2, y2, z2, 1, 0}, {x1, y2, z1, 0, 0}};
        for (float[] q : points)
            v.addVertex(p, q[0], q[1], q[2]).setColor(-1).setUv(q[3], q[4])
                    .setOverlay(overlay).setLight(light).setNormal(p, 0, 1, 0);
    }

    @Override public void render(FlagEntity e, float t, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        pose.pushPose();
        pose.translate(0.5, 0, 0.5);
        pose.mulPose(Axis.YP.rotationDegrees(-e.getBlockState().getValue(FlagBlock.FACING).toYRot()));
        draw(e.data, pose, buffers, light, overlay);
        pose.popPose();
    }

    @Override public AABB getRenderBoundingBox(FlagEntity e) { return new AABB(e.getBlockPos()).inflate(10); }

    @SubscribeEvent static void renderers(EntityRenderersEvent.RegisterRenderers e) {
        e.registerBlockEntityRenderer(Flags.ENTITY.get(), c -> new FlagRender());
    }

    @SubscribeEvent static void items(RegisterClientExtensionsEvent e) {
        e.registerItem(new IClientItemExtensions() {
            private BlockEntityWithoutLevelRenderer renderer;

            @Override public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                if (renderer == null) {
                    var mc = Minecraft.getInstance();
                    renderer = new BlockEntityWithoutLevelRenderer(mc.getBlockEntityRenderDispatcher(), mc.getEntityModels()) {
                        @Override public void renderByItem(ItemStack stack, ItemDisplayContext ctx, PoseStack pose,
                                                           MultiBufferSource buffers, int light, int overlay) {
                            var d = stack.getOrDefault(Flags.DATA.get(), Flags.FlagData.EMPTY);
                            float s = 0.9f / Math.max(d.width(), d.height() + 1);
                            pose.pushPose();
                            pose.translate(0.5 - d.width() * s / 2, 0.05, 0.5);
                            pose.scale(s, s, s);
                            draw(d, pose, buffers, light, overlay);
                            pose.popPose();
                        }
                    };
                }
                return renderer;
            }
        }, Flags.ITEM.get());
    }
}
