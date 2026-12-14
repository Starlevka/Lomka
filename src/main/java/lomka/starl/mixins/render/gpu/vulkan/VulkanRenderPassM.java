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
/*import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import com.mojang.renderpearl.api.pipeline.BindGroupLayout;
import com.mojang.renderpearl.api.pipeline.UniformType;
import com.mojang.renderpearl.backend.vulkan.VulkanGpuBuffer;
import com.mojang.renderpearl.backend.vulkan.VulkanGpuSampler;
import com.mojang.renderpearl.backend.vulkan.VulkanGpuTextureView;
import com.mojang.renderpearl.backend.vulkan.VulkanRenderPass;
import com.mojang.renderpearl.backend.vulkan.VulkanRenderPipeline;
import com.mojang.renderpearl.util.TextureViewAndSampler;
import it.unimi.dsi.fastutil.objects.ReferenceList;*/
//?} else {
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.vulkan.VulkanBindGroupLayout;
import com.mojang.blaze3d.vulkan.VulkanGpuBuffer;
import com.mojang.blaze3d.vulkan.VulkanRenderPass;
import com.mojang.blaze3d.vulkan.VulkanRenderPipeline;
import java.util.HashMap;
//?}
import java.util.List;
import lomka.starl.common.render.gpu.vulkan.ScratchVulkan;
import org.jspecify.annotations.Nullable;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;
import org.lwjgl.vulkan.KHRPushDescriptor;
import org.lwjgl.vulkan.VK10;
import org.lwjgl.vulkan.VkCommandBuffer;
import org.lwjgl.vulkan.VkDescriptorBufferInfo;
import org.lwjgl.vulkan.VkDescriptorImageInfo;
import org.lwjgl.vulkan.VkExtent2D;
import org.lwjgl.vulkan.VkOffset2D;
import org.lwjgl.vulkan.VkRect2D;
import org.lwjgl.vulkan.VkWriteDescriptorSet;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(VulkanRenderPass.class)
public abstract class VulkanRenderPassM {

    @Unique private static final int LOMKA$MAX_FAST_UNIFORMS = 16;
    @Unique private static final int LOMKA$WRITE_STRIDE = VkWriteDescriptorSet.SIZEOF;
    @Unique private static final int LOMKA$INFO_STRIDE = Math.max(VkDescriptorBufferInfo.SIZEOF, VkDescriptorImageInfo.SIZEOF);
    @Unique private static final long LOMKA$PUSH_SCRATCH = ScratchVulkan.allocPushScratch(
        LOMKA$MAX_FAST_UNIFORMS, LOMKA$WRITE_STRIDE, LOMKA$INFO_STRIDE);
    @Unique private static final long LOMKA$VERTEX_BIND_SCRATCH = ScratchVulkan.allocVertexBindScratch();
    @Unique private static final long LOMKA$SCISSOR_SCRATCH = ScratchVulkan.allocScissorScratch();

    @Shadow protected @Nullable VulkanRenderPipeline pipeline;
    @Shadow private boolean anyDescriptorDirty;
    //? if >=26.3 {
    /*@Shadow @Final protected ReferenceList<@Nullable Object> uniforms;*/
    //?} else {
    @Shadow @Final public static boolean VALIDATION;
    @Shadow @Final protected HashMap<String, GpuBufferSlice> uniforms;
    @Shadow @Final protected HashMap<String, VulkanRenderPass.TextureViewAndSampler> textures;
    //?}

    @Shadow protected abstract VkCommandBuffer commandBuffer();

    @Unique
    private static void lomka$cmdSetScissor(VkCommandBuffer commandBuffer, int x, int y, int width, int height) {
        long addr = LOMKA$SCISSOR_SCRATCH;
        MemoryUtil.memPutInt(addr + VkRect2D.OFFSET + VkOffset2D.X, x);
        MemoryUtil.memPutInt(addr + VkRect2D.OFFSET + VkOffset2D.Y, y);
        MemoryUtil.memPutInt(addr + VkRect2D.EXTENT + VkExtent2D.WIDTH, width);
        MemoryUtil.memPutInt(addr + VkRect2D.EXTENT + VkExtent2D.HEIGHT, height);
        VK10.nvkCmdSetScissor(commandBuffer, 0, 1, addr);
    }

    @Inject(method = "enableScissor", at = @At("HEAD"), cancellable = true)
    private void lomka$fastEnableScissor(int x, int y, int width, int height, CallbackInfo ci) {
        lomka$cmdSetScissor(this.commandBuffer(), x, y, width, height);
        ci.cancel();
    }

    @Inject(method = "setScissor", at = @At("HEAD"), cancellable = true)
    private static void lomka$fastSetScissor(MemoryStack stack, VkCommandBuffer commandBuffer, int x, int y, int width, int height, CallbackInfo ci) {
        lomka$cmdSetScissor(commandBuffer, x, y, width, height);
        ci.cancel();
    }

    @Inject(method = "setVertexBuffer", at = @At("HEAD"), cancellable = true)
    private void lomka$fastSetVertexBuffer(int slot, @Nullable GpuBufferSlice slice, CallbackInfo ci) {
        //? if >=26.3 {
        /*if (slice == null) {
            ci.cancel();
            return;
        }
        long vkBuffer = ((VulkanGpuBuffer) slice.buffer()).vkBuffer();
        long offset = slice.offset();*/
        //?} else {
        long vkBuffer = slice != null ? ((VulkanGpuBuffer) slice.buffer()).vkBuffer() : 0L;
        long offset = slice != null ? slice.offset() : 0L;
        //?}
        MemoryUtil.memPutLong(LOMKA$VERTEX_BIND_SCRATCH, vkBuffer);
        MemoryUtil.memPutLong(LOMKA$VERTEX_BIND_SCRATCH + 8L, offset);
        VK10.nvkCmdBindVertexBuffers(this.commandBuffer(), slot, 1, LOMKA$VERTEX_BIND_SCRATCH, LOMKA$VERTEX_BIND_SCRATCH + 8L);
        ci.cancel();
    }

    @Inject(method = "pushDescriptors", at = @At("HEAD"), cancellable = true)
    private void lomka$fastPushDescriptors(final CallbackInfo ci) {
        if (!this.anyDescriptorDirty) {
            ci.cancel();
            return;
        }

        //? if >=26.3 {
        /*VulkanRenderPipeline currentPipeline = this.pipeline;
        if (currentPipeline == null) {
            return;
        }

        List<BindGroupLayout.UniformDescription> descriptions = currentPipeline.uniforms();
        int count = descriptions.size();
        if (count == 0 || count > LOMKA$MAX_FAST_UNIFORMS) {
            return;
        }

        for (int i = 0; i < count; ++i) {
            if (descriptions.get(i).type() == UniformType.TEXEL_BUFFER) {
                return;
            }
        }

        long writesBase = LOMKA$PUSH_SCRATCH;
        long infosBase = writesBase + (long) LOMKA$MAX_FAST_UNIFORMS * LOMKA$WRITE_STRIDE;
        ReferenceList<@Nullable Object> boundUniforms = this.uniforms;

        for (int i = 0; i < count; ++i) {
            BindGroupLayout.UniformDescription uniform = descriptions.get(i);
            UniformType type = uniform.type();
            long w = writesBase + (long) i * LOMKA$WRITE_STRIDE;
            long info = infosBase + (long) i * LOMKA$INFO_STRIDE;

            if (type == UniformType.UNIFORM_BUFFER) {
                GpuBufferSlice value = (GpuBufferSlice) boundUniforms.get(i);
                if (value == null) {
                    throw new IllegalStateException("Missing uniform " + uniform.name() + " (should be " + type + ")");
                }
                VkDescriptorBufferInfo.nbuffer(info, ((VulkanGpuBuffer) value.buffer()).vkBuffer());
                VkDescriptorBufferInfo.noffset(info, value.offset());
                VkDescriptorBufferInfo.nrange(info, value.length());
                VkWriteDescriptorSet.ndescriptorType(w, 6);
                MemoryUtil.memPutAddress(w + VkWriteDescriptorSet.PIMAGEINFO, 0L);
                MemoryUtil.memPutAddress(w + VkWriteDescriptorSet.PBUFFERINFO, info);
                MemoryUtil.memPutAddress(w + VkWriteDescriptorSet.PTEXELBUFFERVIEW, 0L);
            } else if (type == UniformType.COMBINED_IMAGE_SAMPLER) {
                TextureViewAndSampler value = (TextureViewAndSampler) boundUniforms.get(i);
                if (value == null) {
                    throw new IllegalStateException("Missing sampler " + uniform.name());
                }
                VkDescriptorImageInfo.nsampler(info, ((VulkanGpuSampler) value.sampler()).vkSampler());
                VkDescriptorImageInfo.nimageView(info, ((VulkanGpuTextureView) value.view()).vkImageView());
                VkDescriptorImageInfo.nimageLayout(info, 1);
                VkWriteDescriptorSet.ndescriptorType(w, 1);
                MemoryUtil.memPutAddress(w + VkWriteDescriptorSet.PIMAGEINFO, info);
                MemoryUtil.memPutAddress(w + VkWriteDescriptorSet.PBUFFERINFO, 0L);
                MemoryUtil.memPutAddress(w + VkWriteDescriptorSet.PTEXELBUFFERVIEW, 0L);
            }
        }

        KHRPushDescriptor.nvkCmdPushDescriptorSetKHR(this.commandBuffer(), 0, currentPipeline.pipelineLayout(), 0, count, writesBase);
        this.anyDescriptorDirty = false;
        ci.cancel();*/
        //?} else {
        if (VALIDATION) {
            return;
        }
        VulkanRenderPipeline currentPipeline = this.pipeline;
        if (currentPipeline == null) {
            return;
        }

        List<VulkanBindGroupLayout.Entry> entries = currentPipeline.layout().entries();
        int count = entries.size();
        if (count == 0 || count > LOMKA$MAX_FAST_UNIFORMS) {
            return;
        }

        for (int i = 0; i < count; ++i) {
            VulkanBindGroupLayout.VulkanBindGroupEntryType entryType = entries.get(i).type();
            if (entryType != VulkanBindGroupLayout.VulkanBindGroupEntryType.UNIFORM_BUFFER
                && entryType != VulkanBindGroupLayout.VulkanBindGroupEntryType.SAMPLED_IMAGE) {
                return;
            }
        }

        long writesBase = LOMKA$PUSH_SCRATCH;
        long infosBase = writesBase + (long) LOMKA$MAX_FAST_UNIFORMS * LOMKA$WRITE_STRIDE;

        for (int i = 0; i < count; ++i) {
            VulkanBindGroupLayout.Entry entry = entries.get(i);
            VulkanBindGroupLayout.VulkanBindGroupEntryType entryType = entry.type();
            long w = writesBase + (long) i * LOMKA$WRITE_STRIDE;
            long info = infosBase + (long) i * LOMKA$INFO_STRIDE;

            if (entryType == VulkanBindGroupLayout.VulkanBindGroupEntryType.UNIFORM_BUFFER) {
                GpuBufferSlice value = this.uniforms.get(entry.name());
                if (value == null) {
                    throw new IllegalStateException("Missing uniform " + entry.name() + " (should be " + entryType + ")");
                }
                VkDescriptorBufferInfo.nbuffer(info, ((VulkanGpuBuffer) value.buffer()).vkBuffer());
                VkDescriptorBufferInfo.noffset(info, value.offset());
                VkDescriptorBufferInfo.nrange(info, value.length());
                VkWriteDescriptorSet.ndescriptorType(w, 6);
                MemoryUtil.memPutAddress(w + VkWriteDescriptorSet.PIMAGEINFO, 0L);
                MemoryUtil.memPutAddress(w + VkWriteDescriptorSet.PBUFFERINFO, info);
                MemoryUtil.memPutAddress(w + VkWriteDescriptorSet.PTEXELBUFFERVIEW, 0L);
            } else {
                VulkanRenderPass.TextureViewAndSampler value = this.textures.get(entry.name());
                if (value == null) {
                    throw new IllegalStateException("Missing texture " + entry.name());
                }
                VkDescriptorImageInfo.nsampler(info, value.sampler().vkSampler());
                VkDescriptorImageInfo.nimageView(info, value.view().vkImageView());
                VkDescriptorImageInfo.nimageLayout(info, 1);
                VkWriteDescriptorSet.ndescriptorType(w, 1);
                MemoryUtil.memPutAddress(w + VkWriteDescriptorSet.PIMAGEINFO, info);
                MemoryUtil.memPutAddress(w + VkWriteDescriptorSet.PBUFFERINFO, 0L);
                MemoryUtil.memPutAddress(w + VkWriteDescriptorSet.PTEXELBUFFERVIEW, 0L);
            }
        }

        KHRPushDescriptor.nvkCmdPushDescriptorSetKHR(this.commandBuffer(), 0, currentPipeline.pipelineLayout(), 0, count, writesBase);
        this.anyDescriptorDirty = false;
        ci.cancel();
        //?}
    }
}
