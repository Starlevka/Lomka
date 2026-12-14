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

package lomka.starl.mixins.collections.render_buffers;

import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.VertexConsumer;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import java.util.Map;
import net.minecraft.client.renderer.MultiBufferSource;
//? if >=1.21.11 {
import net.minecraft.client.renderer.rendertype.RenderType;
//?} else {
/*import net.minecraft.client.renderer.RenderType;*/
//?}
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Replaces {@link MultiBufferSource.BufferSource}'s {@code HashMap} of active builders with a
 * flat {@link Object2ObjectOpenHashMap} and caches the most recently queried {@link RenderType}
 * for fast consecutive batching without interfering with {@code BufferBuilder} creation hooks.
 */
@Mixin(MultiBufferSource.BufferSource.class)
public abstract class MultiBufferSource_BufferSourceM {

    @Shadow @Final @Mutable
    protected Map<RenderType, BufferBuilder> startedBuilders;

    @Unique private RenderType lomka$lastType;
    @Unique private BufferBuilder lomka$lastBuilder;

    @Inject(method = "<init>", at = @At("TAIL"))
    private void lomka$initFastMap(CallbackInfo ci) {
        if (this.startedBuilders != null && !(this.startedBuilders instanceof Object2ObjectOpenHashMap)) {
            this.startedBuilders = this.startedBuilders.isEmpty()
                ? new Object2ObjectOpenHashMap<>(32, 0.5F)
                : new Object2ObjectOpenHashMap<>(this.startedBuilders, 0.5F);
        }
    }

    @Inject(method = "getBuffer", at = @At("HEAD"), cancellable = true)
    private void lomka$fastLastBuffer(RenderType type, CallbackInfoReturnable<VertexConsumer> cir) {
        if (type == this.lomka$lastType && this.lomka$lastBuilder != null && type.canConsolidateConsecutiveGeometry()) {
            cir.setReturnValue(this.lomka$lastBuilder);
        }
    }

    @Inject(method = "getBuffer", at = @At("RETURN"))
    private void lomka$rememberLastBuffer(RenderType type, CallbackInfoReturnable<VertexConsumer> cir) {
        VertexConsumer consumer = cir.getReturnValue();
        if (consumer instanceof BufferBuilder) {
            this.lomka$lastType = type;
            this.lomka$lastBuilder = (BufferBuilder) consumer;
        }
    }

    //? if >=1.21.11 {
    @Inject(method = "endBatch(Lnet/minecraft/client/renderer/rendertype/RenderType;)V", at = @At("HEAD"))
    //?} else {
    /*@Inject(method = "endBatch(Lnet/minecraft/client/renderer/RenderType;)V", at = @At("HEAD"))*/
    //?}
    private void lomka$clearCachedByType(RenderType type, CallbackInfo ci) {
        if (type == this.lomka$lastType) {
            this.lomka$lastType = null;
            this.lomka$lastBuilder = null;
        }
    }

    //? if >=1.21.11 {
    @Inject(method = "endBatch(Lnet/minecraft/client/renderer/rendertype/RenderType;Lcom/mojang/blaze3d/vertex/BufferBuilder;)V", at = @At("HEAD"))
    //?} else {
    /*@Inject(method = "endBatch(Lnet/minecraft/client/renderer/RenderType;Lcom/mojang/blaze3d/vertex/BufferBuilder;)V", at = @At("HEAD"))*/
    //?}
    private void lomka$clearCachedByBuilder(RenderType type, BufferBuilder builder, CallbackInfo ci) {
        if (type == this.lomka$lastType || builder == this.lomka$lastBuilder) {
            this.lomka$lastType = null;
            this.lomka$lastBuilder = null;
        }
    }
}
