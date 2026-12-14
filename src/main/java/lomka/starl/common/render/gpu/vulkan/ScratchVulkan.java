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

//? if >=26.2 {
/*package lomka.starl.common.render.gpu.vulkan;

import org.lwjgl.system.MemoryUtil;
import org.lwjgl.vulkan.KHRDynamicRendering;
import org.lwjgl.vulkan.KHRSynchronization2;
import org.lwjgl.vulkan.VK10;
import org.lwjgl.vulkan.VkDependencyInfo;
import org.lwjgl.vulkan.VkMemoryBarrier2;
import org.lwjgl.vulkan.VkRect2D;
import org.lwjgl.vulkan.VkRenderingAttachmentInfo;
import org.lwjgl.vulkan.VkRenderingInfo;
import org.lwjgl.vulkan.VkWriteDescriptorSet;

public final class ScratchVulkan {

    private ScratchVulkan() {}

    public static long allocStaticBarrier() {
        long block = MemoryUtil.nmemCalloc(1L, VkMemoryBarrier2.SIZEOF + VkDependencyInfo.SIZEOF);
        VkMemoryBarrier2.nsType(block, KHRSynchronization2.VK_STRUCTURE_TYPE_MEMORY_BARRIER_2_KHR);
        VkMemoryBarrier2.nsrcStageMask(block, 65536L);
        VkMemoryBarrier2.nsrcAccessMask(block, 98304L);
        VkMemoryBarrier2.ndstStageMask(block, 65536L);
        VkMemoryBarrier2.ndstAccessMask(block, 98304L);

        long dep = block + VkMemoryBarrier2.SIZEOF;
        VkDependencyInfo.nsType(dep, KHRSynchronization2.VK_STRUCTURE_TYPE_DEPENDENCY_INFO_KHR);
        MemoryUtil.memPutInt(dep + VkDependencyInfo.MEMORYBARRIERCOUNT, 1);
        MemoryUtil.memPutAddress(dep + VkDependencyInfo.PMEMORYBARRIERS, block);
        return block;
    }

    public static long allocPassScratch(int maxColorAttachments) {
        int totalBytes = VkRenderingInfo.SIZEOF + (maxColorAttachments + 2) * VkRenderingAttachmentInfo.SIZEOF;
        long addr = MemoryUtil.nmemCalloc(1L, totalBytes);
        VkRenderingInfo.nsType(addr, KHRDynamicRendering.VK_STRUCTURE_TYPE_RENDERING_INFO_KHR);
        VkRenderingInfo.nlayerCount(addr, 1);
        VkRenderingInfo.nviewMask(addr, 0);

        long attBase = addr + VkRenderingInfo.SIZEOF;
        for (int i = 0; i <= maxColorAttachments + 1; ++i) {
            VkRenderingAttachmentInfo.nsType(
                attBase + (long) i * VkRenderingAttachmentInfo.SIZEOF,
                KHRDynamicRendering.VK_STRUCTURE_TYPE_RENDERING_ATTACHMENT_INFO_KHR
            );
        }
        long stencilAddr = attBase + (long) (maxColorAttachments + 1) * VkRenderingAttachmentInfo.SIZEOF;
        VkRenderingAttachmentInfo.nimageLayout(stencilAddr, 1);
        VkRenderingAttachmentInfo.nloadOp(stencilAddr, 0);
        VkRenderingAttachmentInfo.nstoreOp(stencilAddr, 0);
        return addr;
    }

    public static long allocPushScratch(int maxUniforms, int writeStride, int infoStride) {
        long base = MemoryUtil.nmemCalloc(1L, (long) maxUniforms * (writeStride + infoStride));
        for (int i = 0; i < maxUniforms; ++i) {
            long w = base + (long) i * writeStride;
            VkWriteDescriptorSet.nsType(w, VK10.VK_STRUCTURE_TYPE_WRITE_DESCRIPTOR_SET);
            VkWriteDescriptorSet.ndstBinding(w, i);
            VkWriteDescriptorSet.ndstArrayElement(w, 0);
            VkWriteDescriptorSet.ndescriptorCount(w, 1);
        }
        return base;
    }

    public static long allocVertexBindScratch() {
        return MemoryUtil.nmemCalloc(1L, 16L);
    }

    public static long allocScissorScratch() {
        return MemoryUtil.nmemCalloc(1L, VkRect2D.SIZEOF);
    }

    public static long allocPointerScratch() {
        return MemoryUtil.nmemCalloc(1L, 8L);
    }
}*/
//? }