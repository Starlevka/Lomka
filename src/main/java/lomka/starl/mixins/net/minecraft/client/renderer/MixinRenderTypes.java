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

package lomka.starl.mixins.net.minecraft.client.renderer;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
//? if fabric || neoforge {
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.function.BiFunction;
//?}
/*? if >=1.21.11 { */
import net.minecraft.client.renderer.rendertype.RenderType;
/*?} else { */
/*import net.minecraft.client.renderer.RenderType;
*//*?} */
/*? if >=1.21.11 { */
import net.minecraft.resources.Identifier;
/*?} else { */
/*import net.minecraft.resources.ResourceLocation;
*//*?} */
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Direct texture-keyed caches for the outline path of the two per-entity render type
 * factories, bypassing the Pair-keyed memoized lookup.
 *
 * <p>On Fabric and NeoForge the cache wraps the memoized {@code BiFunction#apply} call,
 * the same point ZakoOpt uses. This mixin runs at priority 999, so ZakoOpt's default-priority
 * wrapper is applied after it and becomes the outer wrapper: its cache is consulted first,
 * and ours still answers when ZakoOpt's cache is disabled or misses. Forge keeps the
 * cancellable HEAD/RETURN injections because MixinExtras is not available there.
 *
 * <p>Cache idea adapted from ZakoOpt (https://t.me/StarikZako).
 */
//? if >=1.21.11 {
@Mixin(value = net.minecraft.client.renderer.rendertype.RenderTypes.class, priority = 999)
//?} else {
/*@Mixin(value = RenderType.class, priority = 999)
*/
//?}
public abstract class MixinRenderTypes {

    // Keys use the game's resource identifier type; it erases to Object, so one map shape fits every version.
    @Unique private static final Map<Object, RenderType> lomka$cutoutNoCull = new ConcurrentHashMap<>();
    @Unique private static final Map<Object, RenderType> lomka$translucent = new ConcurrentHashMap<>();

    //? if fabric || neoforge {
    @Unique
    private static Object lomka$lookup(Map<Object, RenderType> cache, BiFunction<Object, Object, Object> memo,
                                       Object texture, Object affectsOutline, Operation<Object> original) {
        if (!(Boolean) affectsOutline) {
            return original.call(memo, texture, affectsOutline);
        }
        RenderType type = cache.get(texture);
        if (type == null) {
            type = (RenderType) original.call(memo, texture, affectsOutline);
            cache.putIfAbsent(texture, type);
        }
        return type;
    }
    //?}

    // 26.1+ dropped the entityCutoutNoCull factory and folded the no-cull variant into entityCutout,
    // so the method name alone carries the version split; the parameter type carries the <1.21.11 one.
    //? if (fabric || neoforge) && >=26.1 {
    /*@WrapOperation(method = "entityCutout(Lnet/minecraft/resources/Identifier;Z)Lnet/minecraft/client/renderer/rendertype/RenderType;", at = @At(value = "INVOKE", target = "Ljava/util/function/BiFunction;apply(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;"))
    private static Object lomka$cutoutNoCull(BiFunction<Object, Object, Object> memo, Object texture, Object affectsOutline, Operation<Object> original) {
        return lomka$lookup(lomka$cutoutNoCull, memo, texture, affectsOutline, original);
    }
    *///?}
    //? if (fabric || neoforge) && >=1.21.11 && <26.1 {
    @WrapOperation(method = "entityCutoutNoCull(Lnet/minecraft/resources/Identifier;Z)Lnet/minecraft/client/renderer/rendertype/RenderType;", at = @At(value = "INVOKE", target = "Ljava/util/function/BiFunction;apply(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;"))
    private static Object lomka$cutoutNoCull(BiFunction<Object, Object, Object> memo, Object texture, Object affectsOutline, Operation<Object> original) {
        return lomka$lookup(lomka$cutoutNoCull, memo, texture, affectsOutline, original);
    }
    //?}
    //? if (fabric || neoforge) && <1.21.11 {
    /*@WrapOperation(method = "entityCutoutNoCull(Lnet/minecraft/resources/ResourceLocation;Z)Lnet/minecraft/client/renderer/RenderType;", at = @At(value = "INVOKE", target = "Ljava/util/function/BiFunction;apply(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;"))
    private static Object lomka$cutoutNoCull(BiFunction<Object, Object, Object> memo, Object texture, Object affectsOutline, Operation<Object> original) {
        return lomka$lookup(lomka$cutoutNoCull, memo, texture, affectsOutline, original);
    }
    *///?}
    //? if forge {
    /*@Inject(method = "entityCutoutNoCull(Lnet/minecraft/resources/ResourceLocation;Z)Lnet/minecraft/client/renderer/RenderType;", at = @At("HEAD"), cancellable = true)
    private static void lomka$cutoutNoCull(ResourceLocation texture, boolean affectsOutline, CallbackInfoReturnable<RenderType> cir) {
        if (affectsOutline) {
            RenderType type = lomka$cutoutNoCull.get(texture);
            if (type != null) {
                cir.setReturnValue(type);
            }
        }
    }

    @Inject(method = "entityCutoutNoCull(Lnet/minecraft/resources/ResourceLocation;Z)Lnet/minecraft/client/renderer/RenderType;", at = @At("RETURN"))
    private static void lomka$storeCutoutNoCull(ResourceLocation texture, boolean affectsOutline, CallbackInfoReturnable<RenderType> cir) {
        if (affectsOutline) {
            lomka$cutoutNoCull.putIfAbsent(texture, cir.getReturnValue());
        }
    }
    *///?}

    //? if (fabric || neoforge) && >=1.21.11 {
    @WrapOperation(method = "entityTranslucent(Lnet/minecraft/resources/Identifier;Z)Lnet/minecraft/client/renderer/rendertype/RenderType;", at = @At(value = "INVOKE", target = "Ljava/util/function/BiFunction;apply(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;"))
    private static Object lomka$translucent(BiFunction<Object, Object, Object> memo, Object texture, Object affectsOutline, Operation<Object> original) {
        return lomka$lookup(lomka$translucent, memo, texture, affectsOutline, original);
    }
    //?}
    //? if (fabric || neoforge) && <1.21.11 {
    /*@WrapOperation(method = "entityTranslucent(Lnet/minecraft/resources/ResourceLocation;Z)Lnet/minecraft/client/renderer/RenderType;", at = @At(value = "INVOKE", target = "Ljava/util/function/BiFunction;apply(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;"))
    private static Object lomka$translucent(BiFunction<Object, Object, Object> memo, Object texture, Object affectsOutline, Operation<Object> original) {
        return lomka$lookup(lomka$translucent, memo, texture, affectsOutline, original);
    }
    *///?}
    //? if forge {
    /*@Inject(method = "entityTranslucent(Lnet/minecraft/resources/ResourceLocation;Z)Lnet/minecraft/client/renderer/RenderType;", at = @At("HEAD"), cancellable = true)
    private static void lomka$translucent(ResourceLocation texture, boolean affectsOutline, CallbackInfoReturnable<RenderType> cir) {
        if (affectsOutline) {
            RenderType type = lomka$translucent.get(texture);
            if (type != null) {
                cir.setReturnValue(type);
            }
        }
    }

    @Inject(method = "entityTranslucent(Lnet/minecraft/resources/ResourceLocation;Z)Lnet/minecraft/client/renderer/RenderType;", at = @At("RETURN"))
    private static void lomka$storeTranslucent(ResourceLocation texture, boolean affectsOutline, CallbackInfoReturnable<RenderType> cir) {
        if (affectsOutline) {
            lomka$translucent.putIfAbsent(texture, cir.getReturnValue());
        }
    }
    *///?}
}
