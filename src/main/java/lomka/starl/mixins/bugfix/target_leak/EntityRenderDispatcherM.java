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

import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.world.entity.Entity;
//? if <1.21.9 {
/*import net.minecraft.world.level.Level;*/
//?}
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Clears {@link EntityRenderDispatcher#crosshairPickEntity} when resetting camera or unloading the level. */
@Mixin(EntityRenderDispatcher.class)
public abstract class EntityRenderDispatcherM {

    @Shadow public Entity crosshairPickEntity;

    //? if >=1.21.9 {
    @Inject(method = "resetCamera", at = @At("HEAD"))
    private void lomka$clearCrosshairPick(CallbackInfo ci) {
        this.crosshairPickEntity = null;
    }
    //?} else {
    /*@Inject(method = "setLevel", at = @At("HEAD"))
    private void lomka$clearCrosshairPick(Level level, CallbackInfo ci) {
        if (level == null) {
            this.crosshairPickEntity = null;
        }
    }
    *///?}
}
