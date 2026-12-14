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

package lomka.starl.mixins.render.model.entity;

//? if fabric || neoforge {
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
//?} else {
/*import org.spongepowered.asm.mixin.injection.Redirect;*/
//?}
import java.util.function.Function;
//? if >=1.21.4 {
import java.util.List;
import net.minecraft.client.model.geom.ModelPart;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;
//?}
import net.minecraft.client.model.Model;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Adds a 1-slot identity inline cache for {@link Model#renderType} and flat array iteration for
 * {@link Model#resetPose} to avoid repeated map lookups and polymorphic iterator allocations.
 */
@Mixin(Model.class)
public abstract class ModelM {

    @Unique private Object lomka$lastFn;
    @Unique private Object lomka$lastTexture;
    @Unique private Object lomka$lastRenderType;

    //? if >=1.21.4 {
    @Shadow @Final private List<ModelPart> allParts;
    @Unique private ModelPart[] lomka$allPartsArray;

    /**
     * @author Starlev
     * @reason Iterates a flat cached ModelPart[] array to avoid polymorphic List.iterator() allocations per entity.
     */
    @Overwrite
    public final void resetPose() {
        ModelPart[] parts = this.lomka$allPartsArray;
        if (parts == null) {
            parts = this.allParts.toArray(new ModelPart[0]);
            this.lomka$allPartsArray = parts;
        }
        for (int i = 0, len = parts.length; i < len; ++i) {
            parts[i].resetPose();
        }
    }
    //?}

    //? if fabric || neoforge {
    //? if >=1.21.11 {
    @WrapOperation(
        method = "renderType(Lnet/minecraft/resources/Identifier;)Lnet/minecraft/client/renderer/rendertype/RenderType;",
        at = @At(value = "INVOKE", target = "Ljava/util/function/Function;apply(Ljava/lang/Object;)Ljava/lang/Object;")
    )
    //?} else {
    /*@WrapOperation(
        method = "renderType(Lnet/minecraft/resources/ResourceLocation;)Lnet/minecraft/client/renderer/RenderType;",
        at = @At(value = "INVOKE", target = "Ljava/util/function/Function;apply(Ljava/lang/Object;)Ljava/lang/Object;")
    )*/
    //?}
    private Object lomka$cacheRenderType(Function<Object, Object> fn, Object texture, Operation<Object> original) {
        Object cached = this.lomka$lastRenderType;
        if (cached != null && texture == this.lomka$lastTexture && fn == this.lomka$lastFn) {
            return cached;
        }
        Object result = original.call(fn, texture);
        this.lomka$lastFn = fn;
        this.lomka$lastTexture = texture;
        this.lomka$lastRenderType = result;
        return result;
    }
    //?} else {
    /*@Redirect(
        method = "renderType(Lnet/minecraft/resources/ResourceLocation;)Lnet/minecraft/client/renderer/RenderType;",
        at = @At(value = "INVOKE", target = "Ljava/util/function/Function;apply(Ljava/lang/Object;)Ljava/lang/Object;")
    )
    private Object lomka$cacheRenderType(Function<Object, Object> fn, Object texture) {
        Object cached = this.lomka$lastRenderType;
        if (cached != null && texture == this.lomka$lastTexture && fn == this.lomka$lastFn) {
            return cached;
        }
        Object result = fn.apply(texture);
        this.lomka$lastFn = fn;
        this.lomka$lastTexture = texture;
        this.lomka$lastRenderType = result;
        return result;
    }*/
    //?}
}
