package com.techmonkey.tablekeeper.client;

import org.jspecify.annotations.Nullable;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.AnvilBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import com.techmonkey.tablekeeper.KeptItemsBlockEntity;

/**
 * Draws kept items lying just above the block's top. Crafting tables show the 3x3 grid and smithing
 * tables their three slots, turned to face whoever is looking, so recipes read the same as in the
 * screen. Anvils show their two items along the anvil's length.
 */
public class KeptItemsRenderer implements BlockEntityRenderer<KeptItemsBlockEntity, KeptItemsRenderState> {
    private static final float TOP = 1.0F;
    private final ItemModelResolver itemModelResolver;

    public KeptItemsRenderer(BlockEntityRendererProvider.Context context) {
        this.itemModelResolver = context.itemModelResolver();
    }

    @Override
    public KeptItemsRenderState createRenderState() {
        return new KeptItemsRenderState();
    }

    @Override
    public void extractRenderState(KeptItemsBlockEntity table, KeptItemsRenderState state, float partialTicks, Vec3 cameraPosition,
            ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(table, state, partialTicks, cameraPosition, breakProgress);
        NonNullList<ItemStack> items = table.items();
        state.ensureSlots(items.size());
        state.anyItems = false;
        int seed = (int) table.getBlockPos().asLong();
        for (int slot = 0; slot < items.size(); slot++) {
            ItemStack stack = items.get(slot);
            ItemStackRenderState itemState = state.items.get(slot);
            if (stack.isEmpty()) {
                itemState.clear();
            } else {
                itemModelResolver.updateForTopItem(itemState, stack, ItemDisplayContext.FIXED, table.getLevel(), null, seed + slot);
                state.anyItems = true;
            }
        }
        BlockState blockState = table.getBlockState();
        state.kind = KeptItemsBlockEntity.kindOf(blockState);
        if (state.kind == KeptItemsBlockEntity.Kind.ANVIL) {
            // The anvil's top runs along its facing axis.
            state.yaw = blockState.hasProperty(AnvilBlock.FACING) && blockState.getValue(AnvilBlock.FACING).getAxis() == Direction.Axis.Z ? 90.0F : 0.0F;
        } else {
            state.yaw = yawToward(table.getBlockPos().getX() + 0.5, table.getBlockPos().getZ() + 0.5, cameraPosition);
        }
        if (table.getLevel() != null) {
            // The block itself is solid and dark inside; light the items like the air above it.
            state.lightCoords = LightCoordsUtil.getLightCoords(table.getLevel(), table.getBlockPos().above());
        }
    }

    /** Which way to turn the layout so its bottom row is nearest the viewer: 0 south, 90 east, 180 north, 270 west. */
    private static float yawToward(double centerX, double centerZ, Vec3 camera) {
        double dx = camera.x - centerX;
        double dz = camera.z - centerZ;
        if (Math.abs(dx) > Math.abs(dz)) {
            return dx > 0 ? 90.0F : 270.0F;
        }
        return dz > 0 ? 0.0F : 180.0F;
    }

    @Override
    public void submit(KeptItemsRenderState state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        if (!state.anyItems) {
            return;
        }
        switch (state.kind) {
            case CRAFTING -> {
                for (int slot = 0; slot < 9 && slot < state.items.size(); slot++) {
                    drawFlat(state, slot, poseStack, collector, (slot % 3 - 1) * 0.1875F, (slot / 3 - 1) * 0.1875F, 0.18F);
                }
            }
            case SMITHING -> {
                for (int slot = 0; slot < 3 && slot < state.items.size(); slot++) {
                    drawFlat(state, slot, poseStack, collector, (slot - 1) * 0.25F, 0.0F, 0.2F);
                }
            }
            case ANVIL -> {
                for (int slot = 0; slot < 2 && slot < state.items.size(); slot++) {
                    drawFlat(state, slot, poseStack, collector, slot == 0 ? -0.2F : 0.2F, 0.0F, 0.24F);
                }
            }
        }
    }

    private static void drawFlat(KeptItemsRenderState state, int slot, PoseStack poseStack, SubmitNodeCollector collector, float x, float z, float scale) {
        ItemStackRenderState item = state.items.get(slot);
        if (item.isEmpty()) {
            return;
        }
        poseStack.pushPose();
        poseStack.translate(0.5F, TOP, 0.5F);
        poseStack.rotateDegrees(Axis.YP, state.yaw);
        // Lift by a quarter of the scale: flat items hover a little, block items sit on the top.
        poseStack.translate(x, scale * 0.25F + 0.005F, z);
        poseStack.rotateDegrees(Axis.XP, -90.0F);
        poseStack.scale(scale, scale, scale);
        item.submit(poseStack, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
        poseStack.popPose();
    }

    @Override
    public int getViewDistance() {
        return 32;
    }
}
