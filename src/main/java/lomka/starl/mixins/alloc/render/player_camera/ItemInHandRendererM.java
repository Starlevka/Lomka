/*
 * This file is part of Lomka (https://github.com/Starlevka/Lomka)
 * Copyright (C) 2026 Starlev (a.k.a. Starlevka) and contributors
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Lesser General Public License as published by
 * the Free Software Foundation, version 3 of the License only.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 * GNU Lesser General Public License for more details.
 *
 * You should have received a copy of the GNU Lesser General Public License
 * along with this program. If not, see <https://www.gnu.org/licenses/>.
 *
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package lomka.starl.mixins.alloc.render.player_camera;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = ItemInHandRenderer.class, priority = 500) // compability for any scenarios
public abstract class ItemInHandRendererM {

    @Unique private static final int MAX_POOL_SIZE = 16;

    @Shadow @Final private ItemModelResolver itemModelResolver;

    @Unique private List<ItemStackRenderState> lomka$statePool;
    @Unique private boolean lomka$inRenderHands;
    @Unique private int lomka$poolIndex;

    @Inject(
        //? if >=26.2 {
        /*method = "submitHandsWithItems",
        *///?} else {
        method = "renderHandsWithItems",
        //?}
        at = @At("HEAD")
    )
    private void lomka$beginHandsFrame(float partialTick, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, LocalPlayer player, int packedLight, CallbackInfo ci) {
        this.lomka$poolIndex = 0;
        this.lomka$inRenderHands = true;
    }

    @Inject(
        //? if >=26.2 {
        /*method = "submitHandsWithItems",
        *///?} else {
        method = "renderHandsWithItems",
        //?}
        at = @At("RETURN")
    )
    private void lomka$endHandsFrame(float partialTick, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, LocalPlayer player, int packedLight, CallbackInfo ci) {
        this.lomka$inRenderHands = false;
        this.lomka$poolIndex = 0;
    }

    @Unique
    private ItemStackRenderState lomka$acquireState() {
        if (!this.lomka$inRenderHands) {
            return new ItemStackRenderState();
        }
        List<ItemStackRenderState> pool = this.lomka$statePool;
        if (pool == null) {
            this.lomka$statePool = pool = new ArrayList<>(2);
        }
        int idx = this.lomka$poolIndex++;
        if (idx < pool.size()) {
            return pool.get(idx);
        }
        ItemStackRenderState state = new ItemStackRenderState();
        if (pool.size() < MAX_POOL_SIZE) {
            pool.add(state);
        }
        return state;
    }

    /**
     * @author Starlev
     * @reason Reuses pooled ItemStackRenderState instances during renderHandsWithItems().
     */
    @Overwrite
    public void renderItem(LivingEntity livingentity, ItemStack itemstack, ItemDisplayContext itemdisplaycontext, PoseStack posestack, SubmitNodeCollector submitnodecollector, int i) {
        if (!itemstack.isEmpty()) {
            ItemStackRenderState state = this.lomka$acquireState();
            this.itemModelResolver.updateForTopItem(state, itemstack, itemdisplaycontext, livingentity.level(), livingentity, livingentity.getId() + itemdisplaycontext.ordinal());
            state.submit(posestack, submitnodecollector, i, OverlayTexture.NO_OVERLAY, 0);
        }
    }
}