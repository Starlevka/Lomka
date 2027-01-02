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

package lomka.starl.mixins.resources.font_warnings;

//? if fabric || neoforge {
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
//?} else {
/*import org.spongepowered.asm.mixin.injection.Redirect;*/
//?}
import org.slf4j.Logger;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Caps duplicate-codepoint warnings emitted per bitmap font provider during {@code load}, logging
 * the first 16 duplicates and emitting one summary warning if more are suppressed.
 */
@Mixin(targets = "net.minecraft.client.gui.font.providers.BitmapProvider$Definition")
public abstract class BitmapProviderM {

    @Unique private static final int LOMKA_MAX_DUPLICATE_WARNINGS = 16;
    @Unique private static final ThreadLocal<Object[]> LOMKA_DUP_STATE = new ThreadLocal<>();

    @Unique
    private static boolean lomka$shouldLogDuplicateWarning(Logger logger, Object texture) {
        Object[] state = LOMKA_DUP_STATE.get();
        int[] counts;
        if (state == null) {
            counts = new int[2];
            state = new Object[] { counts, logger, texture };
            LOMKA_DUP_STATE.set(state);
        } else {
            counts = (int[]) state[0];
        }
        if (counts[0] < LOMKA_MAX_DUPLICATE_WARNINGS) {
            counts[0]++;
            return true;
        }
        counts[1]++;
        return false;
    }

    //? if fabric || neoforge {
    @WrapOperation(
        method = "load",
        at = @At(value = "INVOKE", target = "Lorg/slf4j/Logger;warn(Ljava/lang/String;Ljava/lang/Object;Ljava/lang/Object;)V")
    )
    private void lomka$capDuplicateCodepointWarning(
        Logger logger,
        String format,
        Object codepointHex,
        Object texture,
        Operation<Void> original
    ) {
        if (lomka$shouldLogDuplicateWarning(logger, texture)) {
            original.call(logger, format, codepointHex, texture);
        }
    }
    //?} else {
    /*@Redirect(
        method = "load",
        at = @At(value = "INVOKE", target = "Lorg/slf4j/Logger;warn(Ljava/lang/String;Ljava/lang/Object;Ljava/lang/Object;)V")
    )
    private void lomka$capDuplicateCodepointWarning(
        Logger logger,
        String format,
        Object codepointHex,
        Object texture
    ) {
        if (lomka$shouldLogDuplicateWarning(logger, texture)) {
            logger.warn(format, codepointHex, texture);
        }
    }*/
    //?}

    // Clear any stale state left behind if a previous load() threw before RETURN.
    @Inject(method = "load", at = @At("HEAD"))
    private void lomka$resetDuplicateState(CallbackInfoReturnable<?> cir) {
        LOMKA_DUP_STATE.remove();
    }

    @Inject(method = "load", at = @At("RETURN"))
    private void lomka$flushDuplicateSummary(CallbackInfoReturnable<?> cir) {
        Object[] state = LOMKA_DUP_STATE.get();
        if (state == null) {
            return;
        }
        LOMKA_DUP_STATE.remove();
        int[] counts = (int[]) state[0];
        if (counts[1] > 0) {
            ((Logger) state[1]).warn(
                "Suppressed {} additional duplicate codepoint warnings in {} (logged first {}).",
                counts[1],
                state[2],
                counts[0]
            );
        }
    }
}
