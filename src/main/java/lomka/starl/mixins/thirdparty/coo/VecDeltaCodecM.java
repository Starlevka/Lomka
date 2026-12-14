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

package lomka.starl.mixins.thirdparty.coo;

import net.minecraft.network.protocol.game.VecDeltaCodec;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;

/** Origin: zero-delta fast path ported from Collections Of Optimizations by Misanthropy (LGPLv3). */
@Mixin(value = VecDeltaCodec.class, priority = 999)
public abstract class VecDeltaCodecM {

    @Shadow private Vec3 base;

    /**
     * @author Misanthropy (original idea, Collections Of Optimizations), Starlev (Lomka port)
     * @reason Skips the subtract and Vec3 allocation when the delta is zero, returning Vec3.ZERO directly.
     */
    @Overwrite
    public Vec3 delta(Vec3 vec3) {
        Vec3 base = this.base;
        return vec3.x == base.x
            && vec3.y == base.y
            && vec3.z == base.z
             ? Vec3.ZERO
             : vec3.subtract(base);
    }
}
