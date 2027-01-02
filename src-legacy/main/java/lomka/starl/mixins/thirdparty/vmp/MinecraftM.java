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

package lomka.starl.mixins.thirdparty.vmp;

import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Replaces LWJGL2 {@code Sys.getTime() * 1000L / Sys.getTimerResolution()} JNI calls in
 * {@code Minecraft.getSystemTime()} with {@code System.nanoTime() / 1_000_000L}.
 */
@Mixin(Minecraft.class)
public abstract class MinecraftM {

    @Inject(method = "getSystemTime", at = @At("HEAD"), cancellable = true)
    private static void lomka$fastSystemTime(CallbackInfoReturnable<Long> cir) {
        cir.setReturnValue(System.nanoTime() / 1000000L);
    }
}
