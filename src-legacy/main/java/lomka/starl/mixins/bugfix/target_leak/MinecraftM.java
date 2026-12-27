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
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.client.renderer.EntityRenderer;
import net.minecraft.entity.Entity;
//$ if >=1.12
import net.minecraft.util.math.RayTraceResult;
//$ else
import net.minecraft.util.MovingObjectPosition;
//$ end
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Clears {@link Minecraft#pointedEntity} and {@link Minecraft#objectMouseOver} when switching or unloading worlds. */
@Mixin(Minecraft.class)
public abstract class MinecraftM {

    @Shadow public Entity pointedEntity;
    @Shadow public EntityRenderer entityRenderer;
    //$ if >=1.12
    @Shadow public RayTraceResult objectMouseOver;
    //$ else
    @Shadow public MovingObjectPosition objectMouseOver;
    //$ end

    @Inject(method = "loadWorld(Lnet/minecraft/client/multiplayer/WorldClient;Ljava/lang/String;)V", at = @At("HEAD"))
    private void lomka$clearTargetOnWorldChange(WorldClient world, String message, CallbackInfo ci) {
        this.pointedEntity = null;
        this.objectMouseOver = null;
        if (this.entityRenderer != null) {
            ((EntityRendererA) this.entityRenderer).lomka$setPointedEntity(null);
        }
    }
}
