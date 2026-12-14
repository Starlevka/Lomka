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

//? if >=26.3 {
/*import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.backend.vulkan.VulkanDevice;
import com.mojang.renderpearl.backend.vulkan.VulkanGpuBuffer;*/
//?} else {
import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.vulkan.VulkanDevice;
import com.mojang.blaze3d.vulkan.VulkanGpuBuffer;
//?}
import java.nio.ByteBuffer;
import lomka.starl.common.render.gpu.IPersistentGlBuffer;
import lomka.starl.common.render.gpu.vulkan.ScratchVulkan;
import org.lwjgl.system.MemoryUtil;
import org.lwjgl.util.vma.Vma;
import org.lwjgl.vulkan.VK10;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Lazily holds a single persistent VMA mapping for host-writable {@link VulkanGpuBuffer.Direct}
 * buffers without altering VMA allocation flags or {@code mappingRefCount}, and unmaps it right
 * before {@code vmaDestroyBuffer} in {@link #destroy()}.
 */
@Mixin(VulkanGpuBuffer.Direct.class)
public abstract class VulkanGpuBufferM extends VulkanGpuBuffer implements IPersistentGlBuffer {

    @Unique private static final long LOMKA$MAP_PTR_SCRATCH = ScratchVulkan.allocPointerScratch();

    @Shadow private boolean closed;
    @Shadow @Final protected VulkanDevice device;
    @Shadow @Final private long vmaAllocation;

    @Unique private volatile long lomka$mappedPtr;
    @Unique private ByteBuffer lomka$mappedBuffer;

    protected VulkanGpuBufferM(long vkBuffer, int usage, long size) {
        super(vkBuffer, usage, size);
    }

    @Override
    @Unique
    public ByteBuffer lomka$persistentBuffer() {
        if (this.closed) {
            return null;
        }
        ByteBuffer buf = this.lomka$mappedBuffer;
        if (buf != null) {
            return buf;
        }
        if ((this.usage() & GpuBuffer.USAGE_MAP_WRITE) == 0) {
            return null;
        }
        long size = this.size();
        if (size <= 0L || size > Integer.MAX_VALUE) {
            return null;
        }
        if (Vma.nvmaMapMemory(this.device.vma(), this.vmaAllocation, LOMKA$MAP_PTR_SCRATCH) != VK10.VK_SUCCESS) {
            return null;
        }
        long ptr = MemoryUtil.memGetAddress(LOMKA$MAP_PTR_SCRATCH);
        if (ptr == 0L) {
            Vma.nvmaUnmapMemory(this.device.vma(), this.vmaAllocation);
            return null;
        }
        buf = MemoryUtil.memByteBuffer(ptr, (int) size);
        this.lomka$mappedPtr = ptr;
        this.lomka$mappedBuffer = buf;
        return buf;
    }

    @Override
    @Unique
    public void lomka$flushRange(int offset, int length) {
        // Mappable VulkanGpuBuffer.Direct allocations always require VK_MEMORY_PROPERTY_HOST_COHERENT_BIT.
    }

    @Inject(method = "close", at = @At("HEAD"))
    private void lomka$clearPersistentOnClose(CallbackInfo ci) {
        this.lomka$mappedBuffer = null;
    }

    @Inject(method = "destroy", at = @At("HEAD"))
    private void lomka$unmapBeforeDestroy(CallbackInfo ci) {
        long ptr = this.lomka$mappedPtr;
        if (ptr != 0L) {
            this.lomka$mappedPtr = 0L;
            this.lomka$mappedBuffer = null;
            Vma.nvmaUnmapMemory(this.device.vma(), this.vmaAllocation);
        }
    }
}
