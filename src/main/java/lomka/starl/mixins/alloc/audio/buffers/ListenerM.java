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

package lomka.starl.mixins.alloc.audio.buffers;

import com.mojang.blaze3d.audio.Listener;
//? if >=1.21 {
import com.mojang.blaze3d.audio.ListenerTransform;
import net.minecraft.world.phys.Vec3;
//?}
import org.lwjgl.openal.AL10;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
//? if >=1.21 {
import org.spongepowered.asm.mixin.Shadow;
//?}
import org.spongepowered.asm.mixin.Unique;

@Mixin(Listener.class)
public abstract class ListenerM {

    //? if >=1.21 {
    @Shadow private ListenerTransform transform;
    //?}

    @Unique private float[] lomka$orientationCache;

    @Unique
    private float[] lomka$orientationBuf() {
        float[] buf = this.lomka$orientationCache;
        if (buf == null) {
            this.lomka$orientationCache = buf = new float[6];
        }
        return buf;
    }

    //? if >=1.21 {
    /**
     * @author Starlev
     * @reason Avoids allocating a fresh orientation array each frame and reuses a cached buffer so listener updates stay.
     */
    @Overwrite
    public void setTransform(ListenerTransform listenertransform) {
        this.transform = listenertransform;

        Vec3 pos = listenertransform.position();
        Vec3 forward = listenertransform.forward();
        Vec3 up = listenertransform.up();

        AL10.alListener3f(4100, (float) pos.x, (float) pos.y, (float) pos.z);

        float[] cache = this.lomka$orientationBuf();
        cache[0] = (float) forward.x;
        cache[1] = (float) forward.y;
        cache[2] = (float) forward.z;
        cache[3] = (float) up.x;
        cache[4] = (float) up.y;
        cache[5] = (float) up.z;

        AL10.alListenerfv(4111, cache);
    }
    //?} else if >=1.19.3 {
    /*@Overwrite
    public void setListenerOrientation(org.joml.Vector3f vector3f, org.joml.Vector3f vector3f1) {
        float[] cache = this.lomka$orientationBuf();
        cache[0] = vector3f.x();
        cache[1] = vector3f.y();
        cache[2] = vector3f.z();
        cache[3] = vector3f1.x();
        cache[4] = vector3f1.y();
        cache[5] = vector3f1.z();

        AL10.alListenerfv(4111, cache);
    }
    *///?} else {
    /*@Overwrite
    public void setListenerOrientation(com.mojang.math.Vector3f vector3f, com.mojang.math.Vector3f vector3f1) {
        float[] cache = this.lomka$orientationBuf();
        cache[0] = vector3f.x();
        cache[1] = vector3f.y();
        cache[2] = vector3f.z();
        cache[3] = vector3f1.x();
        cache[4] = vector3f1.y();
        cache[5] = vector3f1.z();

        AL10.alListenerfv(4111, cache);
    }
    *///?}
}
