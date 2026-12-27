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
//? if >=1.21.11 {
import net.minecraft.util.Util;
//?} else {
/*import net.minecraft.Util;
*///?}
//? if <26.2 {
import org.objectweb.asm.Opcodes;
//?}
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Restores {@code System::nanoTime} after backend initialization so {@code Util.getNanos()} and
 * {@code Util.getMillis()} avoid GLFW/SDL JNI calls. Adapted from Very Many Players (VMP) by
 * ishland (MIT License, Copyright (c) 2021-2025 ishland).
 */
@Mixin(Minecraft.class)
public abstract class MinecraftM {

    // Inject after backend assignment so GLFW/SDL still initializes and other redirects stay intact.
    //? if >=26.2 {
    /*@Inject(
        method = "<init>",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/util/Util;setTimeSource(Lnet/minecraft/util/TimeSource$NanoTimeSource;)V",
            shift = At.Shift.AFTER
        )
    )
    private void lomka$useSystemNanoTime(CallbackInfo ci) {
        Util.setTimeSource(System::nanoTime);
    }
    *///?} else if >=1.21.11 {
    @Inject(
        method = "<init>",
        at = @At(
            value = "FIELD",
            target = "Lnet/minecraft/util/Util;timeSource:Lnet/minecraft/util/TimeSource$NanoTimeSource;",
            opcode = Opcodes.PUTSTATIC,
            shift = At.Shift.AFTER
        )
    )
    private void lomka$useSystemNanoTime(CallbackInfo ci) {
        Util.timeSource = System::nanoTime;
    }
    //?} else if >=1.19 {
    /*@Inject(
        method = "<init>",
        at = @At(
            value = "FIELD",
            target = "Lnet/minecraft/Util;timeSource:Lnet/minecraft/util/TimeSource$NanoTimeSource;",
            opcode = Opcodes.PUTSTATIC,
            shift = At.Shift.AFTER
        )
    )
    private void lomka$useSystemNanoTime(CallbackInfo ci) {
        Util.timeSource = System::nanoTime;
    }
    *///?} else {
    /*@Inject(
        method = "<init>",
        at = @At(
            value = "FIELD",
            target = "Lnet/minecraft/Util;timeSource:Ljava/util/function/LongSupplier;",
            opcode = Opcodes.PUTSTATIC,
            shift = At.Shift.AFTER
        )
    )
    private void lomka$useSystemNanoTime(CallbackInfo ci) {
        Util.timeSource = System::nanoTime;
    }
    *///?}
}
