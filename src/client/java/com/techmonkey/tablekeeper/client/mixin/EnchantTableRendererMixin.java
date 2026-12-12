package com.techmonkey.tablekeeper.client.mixin;

import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.EnchantTableRenderer;
import net.minecraft.client.renderer.blockentity.state.EnchantTableRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.EnchantingTableBlockEntity;
import net.minecraft.world.phys.Vec3;

import com.techmonkey.tablekeeper.KeptLapis;
import com.techmonkey.tablekeeper.client.KeptLapisRenderState;

/** Draws the stored lapis lying in a corner of the enchanting table, below the floating book. */
@Mixin(EnchantTableRenderer.class)
public abstract class EnchantTableRendererMixin {
    @Inject(method = "extractRenderState(Lnet/minecraft/world/level/block/entity/EnchantingTableBlockEntity;Lnet/minecraft/client/renderer/blockentity/state/EnchantTableRenderState;FLnet/minecraft/world/phys/Vec3;Lnet/minecraft/client/renderer/feature/ModelFeatureRenderer$CrumblingOverlay;)V", at = @At("TAIL"))
    private void tablekeeper$extractLapis(EnchantingTableBlockEntity table, EnchantTableRenderState state, float partialTicks, Vec3 cameraPosition,
            ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress, CallbackInfo ci) {
        ItemStackRenderState lapisState = ((KeptLapisRenderState) state).tablekeeper$lapis();
        ItemStack lapis = ((KeptLapis) table).tablekeeper$getLapis();
        if (lapis.isEmpty()) {
            lapisState.clear();
        } else {
            Minecraft.getInstance().getItemModelResolver().updateForTopItem(lapisState, lapis, ItemDisplayContext.FIXED, table.getLevel(), null, (int) table.getBlockPos().asLong());
        }
    }

    @Inject(method = "submit(Lnet/minecraft/client/renderer/blockentity/state/EnchantTableRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V", at = @At("TAIL"))
    private void tablekeeper$submitLapis(EnchantTableRenderState state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera, CallbackInfo ci) {
        ItemStackRenderState lapis = ((KeptLapisRenderState) state).tablekeeper$lapis();
        if (lapis.isEmpty()) {
            return;
        }
        float scale = 0.22F;
        poseStack.pushPose();
        poseStack.translate(0.78F, 0.75F + scale * 0.25F + 0.005F, 0.78F);
        poseStack.rotateDegrees(Axis.YP, 45.0F);
        poseStack.rotateDegrees(Axis.XP, -90.0F);
        poseStack.scale(scale, scale, scale);
        lapis.submit(poseStack, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
        poseStack.popPose();
    }
}
