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

import net.minecraft.client.render.entity.EntityRenderDispatcher;
import net.minecraft.entity.Entity;
//$ if <1.8
import net.minecraft.entity.living.LivingEntity;
//$ end
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Clears stale entity references in {@link EntityRenderDispatcher} when the world is unloaded. */
@Mixin(EntityRenderDispatcher.class)
public abstract class EntityRenderDispatcherM {

    @Shadow public Entity targetEntity;
    //$ if >=1.8
    @Shadow public Entity camera;
    //$ else
    @Shadow public LivingEntity camera;
    //$ end

    @Inject(method = "setWorld(Lnet/minecraft/world/World;)V", at = @At("HEAD"))
    private void lomka$clearTargetOnUnload(World world, CallbackInfo ci) {
        if (world == null) {
            this.targetEntity = null;
            this.camera = null;
        }
    }
}
