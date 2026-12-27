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

package lomka.starl.mixins.bugfix.target_leak;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.HitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Clears {@link Minecraft#crosshairPickEntity} and {@link Minecraft#hitResult} whenever the client
 * level changes or disconnects, preventing a stale target entity (and {@code EntityHitResult}) from
 * pinning the unloaded {@link ClientLevel} graph in memory until the next world pick runs.
 */
@Mixin(Minecraft.class)
public abstract class MinecraftM {

    @Shadow public Entity crosshairPickEntity;
    @Shadow public HitResult hitResult;

    //? if >=1.21.11 {
    @Inject(
        method = "updateLevelInEngines(Lnet/minecraft/client/multiplayer/ClientLevel;Z)V",
        at = @At("HEAD")
    )
    private void lomka$clearCrosshairTarget(ClientLevel level, boolean stopSound, CallbackInfo ci) {
        this.crosshairPickEntity = null;
        this.hitResult = null;
    }
    //?} else {
    /*@Inject(
        method = "updateLevelInEngines(Lnet/minecraft/client/multiplayer/ClientLevel;)V",
        at = @At("HEAD")
    )
    private void lomka$clearCrosshairTarget(ClientLevel level, CallbackInfo ci) {
        this.crosshairPickEntity = null;
        this.hitResult = null;
    }
    *///?}
}
