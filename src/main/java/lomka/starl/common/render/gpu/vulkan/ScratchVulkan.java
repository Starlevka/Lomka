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
import org.lwjgl.vulkan.KHRSynchronization2;
import org.lwjgl.vulkan.VkDependencyInfo;
import org.lwjgl.vulkan.VkMemoryBarrier2;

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

    public static long allocPointerScratch() {
        return MemoryUtil.nmemCalloc(1L, 8L);
    }
}*/
//? }