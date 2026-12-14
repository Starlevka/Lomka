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

package lomka.starl.mixins.render.gpu.dynamic_uniforms;

//? if >=26.4 {
/*import com.mojang.renderpearl.backend.opengl.DirectStateAccess;
import com.mojang.renderpearl.backend.opengl.GlBuffer;
import com.mojang.renderpearl.backend.opengl.GlDevice;*/
//?} else if >=26.3 {
/*import com.mojang.renderpearl.backend.opengl.DirectStateAccess;
import com.mojang.renderpearl.backend.opengl.GlBuffer;*/
//?} else if >=26.2 {
/*import com.mojang.blaze3d.opengl.DirectStateAccess;
import com.mojang.blaze3d.opengl.GlBuffer;*/
//?} else if >=1.21.9 {
import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.opengl.DirectStateAccess;
import com.mojang.blaze3d.opengl.GlBuffer;
//?} else {
/*import com.mojang.blaze3d.opengl.DirectStateAccess;
import com.mojang.blaze3d.opengl.GlBuffer;*/
//?}
import java.nio.ByteBuffer;
import lomka.starl.common.render.gpu.IPersistentGlBuffer;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

/**
 * Exposes {@link GlBuffer}'s existing persistent mapping and explicit range flush to
 * dynamic uniform storage mixins so writes avoid per-call {@code MappedView}, lambda,
 * and {@code memSlice} allocations.
 */
//? if >=26.3 {
/*@Mixin(GlBuffer.Direct.class)
public abstract class GlBufferM extends GlBuffer implements IPersistentGlBuffer {

    @Shadow private boolean closed;
    @Shadow @Final private DirectStateAccess dsa;
    @Shadow @Final protected int mappingFlags;
    @Shadow protected ByteBuffer mappedBuffer;

    //? if >=26.4 {
    protected GlBufferM(GlDevice device, int usage, long size, int handle, boolean canPersistentMap) {
        super(device, usage, size, handle, canPersistentMap);
    }
    //?} else {
    protected GlBufferM(int usage, long size, int handle, boolean canPersistentMap) {
        super(usage, size, handle, canPersistentMap);
    }
    //?}

    @Override
    @Unique
    public ByteBuffer lomka$persistentBuffer() {
        return (!this.closed && this.canPersistentMap) ? this.mappedBuffer : null;
    }

    @Override
    @Unique
    public void lomka$flushRange(int offset, int length) {
        if ((this.mappingFlags & 16) != 0) {
            this.dsa.flushMappedBufferRange(this.handle(), (long) offset, (long) length, this.usage());
        }
    }
}*/
//?} else if >=26.2 {
/*@Mixin(GlBuffer.Direct.class)
public abstract class GlBufferM extends GlBuffer implements IPersistentGlBuffer {

    @Shadow private boolean closed;
    @Shadow @Final private DirectStateAccess dsa;
    @Shadow protected ByteBuffer mappedBuffer;

    //? if >=26.4 {
    protected GlBufferM(GlDevice device, int usage, long size, int handle, boolean canPersistentMap) {
        super(device, usage, size, handle, canPersistentMap);
    }
    //?} else {
    protected GlBufferM(int usage, long size, int handle, boolean canPersistentMap) {
        super(usage, size, handle, canPersistentMap);
    }
    //?}

    @Override
    @Unique
    public ByteBuffer lomka$persistentBuffer() {
        return (!this.closed && this.canPersistentMap) ? this.mappedBuffer : null;
    }

    @Override
    @Unique
    public void lomka$flushRange(int offset, int length) {
        this.dsa.flushMappedBufferRange(this.handle(), (long) offset, (long) length, this.usage());
    }
}*/
//?} else {
@Mixin(GlBuffer.class)
public abstract class GlBufferM implements IPersistentGlBuffer {

    @Shadow protected boolean closed;
    @Shadow @Final private DirectStateAccess dsa;
    @Shadow @Final protected int handle;
    @Shadow protected ByteBuffer persistentBuffer;

    @Override
    @Unique
    public ByteBuffer lomka$persistentBuffer() {
        return this.closed ? null : this.persistentBuffer;
    }

    @Override
    @Unique
    public void lomka$flushRange(int offset, int length) {
        //? if >=1.21.11 {
        this.dsa.flushMappedBufferRange(this.handle, (long) offset, (long) length, ((GpuBuffer) (Object) this).usage());
        //?} else if >=1.21.9 {
        /*this.dsa.flushMappedBufferRange(this.handle, offset, length, ((GpuBuffer) (Object) this).usage());*/
        //?} else {
        /*this.dsa.flushMappedBufferRange(this.handle, offset, length);*/
        //?}
    }
}
//?}
