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

import net.minecraft.client.renderer.tileentity.TileEntityRendererDispatcher;
//$ if >=1.12
import net.minecraft.util.math.RayTraceResult;
//$ else
//$ if >=1.8
import net.minecraft.entity.Entity;
//$ else
import net.minecraft.entity.EntityLivingBase;
//$ end
//$ end
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Clears stale camera hit and entity references in {@link TileEntityRendererDispatcher} on world unload. */
@Mixin(TileEntityRendererDispatcher.class)
public abstract class TileEntityRendererDispatcherM {

    //$ if >=1.12
    @Shadow public RayTraceResult cameraHitResult;

    @Inject(method = "setWorld(Lnet/minecraft/world/World;)V", at = @At("HEAD"))
    private void lomka$clearHitOnUnload(World world, CallbackInfo ci) {
        if (world == null) {
            this.cameraHitResult = null;
        }
    }
    //$ else
    //$ if >=1.8
    @Shadow public Entity entity;

    @Inject(method = "setWorld(Lnet/minecraft/world/World;)V", at = @At("HEAD"))
    private void lomka$clearEntityOnUnload(World world, CallbackInfo ci) {
        if (world == null) {
            this.entity = null;
        }
    }
    //$ else
    @Shadow public EntityLivingBase field_147551_g;

    @Inject(method = "func_147543_a(Lnet/minecraft/world/World;)V", at = @At("HEAD"))
    private void lomka$clearEntityOnUnload(World world, CallbackInfo ci) {
        if (world == null) {
            this.field_147551_g = null;
        }
    }
    //$ end
    //$ end
}
