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

package lomka.starl.mixins.render.gpu.vulkan;

//? if >=26.3 {
import com.mojang.renderpearl.backend.vulkan.VulkanCommandEncoder;
//? } else {
/*import com.mojang.blaze3d.vulkan.VulkanCommandEncoder;*/
//?}
import lomka.starl.common.render.gpu.vulkan.ScratchVulkan;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.vulkan.KHRSynchronization2;
import org.lwjgl.vulkan.VkCommandBuffer;
import org.lwjgl.vulkan.VkMemoryBarrier2;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Unique;

@Mixin(VulkanCommandEncoder.class)
public abstract class VulkanCommandEncoderM {

    @Unique private static final long LOMKA$BARRIER_BLOCK = ScratchVulkan.allocStaticBarrier();
    @Unique private static final long LOMKA$DEP_INFO_ADDR = LOMKA$BARRIER_BLOCK + VkMemoryBarrier2.SIZEOF;

    /**
     * @author Starlev
     * @reason Vanilla allocates and zeroes VkMemoryBarrier2 + VkDependencyInfo on the MemoryStack on every barrier call, even though the fields are constant.
     */
    @Overwrite
    public static void memoryBarrier(final VkCommandBuffer commandBuffer, final MemoryStack stack) {
        KHRSynchronization2.nvkCmdPipelineBarrier2KHR(commandBuffer, LOMKA$DEP_INFO_ADDR);
    }
}
