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
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.commands.RenderPassDescriptor;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import com.mojang.renderpearl.backend.api.RenderPassBackend;
import com.mojang.renderpearl.backend.vulkan.VulkanCommandEncoder;
import com.mojang.renderpearl.backend.vulkan.VulkanDevice;
import com.mojang.renderpearl.backend.vulkan.VulkanGpuTextureView;
import com.mojang.renderpearl.backend.vulkan.VulkanRenderPass;
import com.mojang.renderpearl.backend.vulkan.checkpoints.CheckpointExtension;
//? } else {
/*import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderPassBackend;
import com.mojang.blaze3d.systems.RenderPassDescriptor;
import com.mojang.blaze3d.textures.GpuTextureView;
import com.mojang.blaze3d.vulkan.VulkanCommandEncoder;
import com.mojang.blaze3d.vulkan.VulkanDevice;
import com.mojang.blaze3d.vulkan.VulkanGpuTextureView;
import com.mojang.blaze3d.vulkan.VulkanRenderPass;
import com.mojang.blaze3d.vulkan.checkpoints.CheckpointExtension;
*///?}
import java.util.List;
import java.util.Optional;
import java.util.OptionalDouble;
import lomka.starl.common.render.gpu.vulkan.ScratchVulkan;
import org.joml.Vector4fc;
import org.jspecify.annotations.Nullable;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;
import org.lwjgl.vulkan.KHRDynamicRendering;
import org.lwjgl.vulkan.KHRSynchronization2;
import org.lwjgl.vulkan.VkCommandBuffer;
import org.lwjgl.vulkan.VkDependencyInfo;
import org.lwjgl.vulkan.VkMemoryBarrier2;
import org.lwjgl.vulkan.VkRect2D;
import org.lwjgl.vulkan.VkRenderingAttachmentInfo;
import org.lwjgl.vulkan.VkRenderingInfo;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(VulkanCommandEncoder.class)
public abstract class VulkanCommandEncoderM {

    @Unique private static final int LOMKA$MAX_CACHED_COLOR_ATTACHMENTS = 8;
    @Unique private static final long LOMKA$BARRIER_BLOCK = ScratchVulkan.allocStaticBarrier();
    @Unique private static final long LOMKA$DEP_INFO_ADDR = LOMKA$BARRIER_BLOCK + VkMemoryBarrier2.SIZEOF;

    @Shadow @Final private VulkanDevice device;
    @Shadow @Final private CheckpointExtension.CheckpointStorage checkpointStorage;
    @Shadow private @Nullable VulkanRenderPass currentRenderPass;

    @Shadow protected abstract VkCommandBuffer commandBuffer();

    @Unique private long lomka$passScratch;

    @Unique
    private long lomka$getPassScratch() {
        long addr = this.lomka$passScratch;
        if (addr == 0L) {
            addr = ScratchVulkan.allocPassScratch(LOMKA$MAX_CACHED_COLOR_ATTACHMENTS);
            this.lomka$passScratch = addr;
        }
        return addr;
    }

    @Inject(method = "destroy", at = @At("TAIL"))
    private void lomka$freePassScratch(final CallbackInfo ci) {
        if (this.lomka$passScratch != 0L) {
            MemoryUtil.nmemFree(this.lomka$passScratch);
            this.lomka$passScratch = 0L;
        }
    }

    /**
     * @author Starlev
     * @reason Vanilla allocates and zeroes VkMemoryBarrier2 + VkDependencyInfo on the MemoryStack on every barrier call, even.
     */
    @Overwrite
    public static void memoryBarrier(final VkCommandBuffer commandBuffer, final MemoryStack stack) {
        KHRSynchronization2.nvkCmdPipelineBarrier2KHR(commandBuffer, LOMKA$DEP_INFO_ADDR);
    }

    @Inject(method = "createRenderPass", at = @At("HEAD"), cancellable = true)
    private void lomka$fastCreateRenderPass(final RenderPassDescriptor descriptor, final CallbackInfoReturnable<RenderPassBackend> cir) {
        List<RenderPassDescriptor.Attachment<Optional<Vector4fc>>> colorAttachments = descriptor.colorAttachments();
        int colorCount = colorAttachments.size();
        if (colorCount > LOMKA$MAX_CACHED_COLOR_ATTACHMENTS) {
            return;
        }

        RenderPassDescriptor.Attachment<OptionalDouble> depthAttachment = descriptor.depthAttachment();
        VkCommandBuffer cmdBuf = this.commandBuffer();
        this.device.instance().debug().beginDebugGroup(cmdBuf, descriptor.label());
        this.checkpointStorage.recordCheckpoint(cmdBuf, CheckpointExtension.CheckpointType.BEGIN_RENDER_PASS, descriptor.label());

        int width = 0;
        int height = 0;
        if (colorCount > 0) {
            for (int i = 0; i < colorCount; ++i) {
                RenderPassDescriptor.Attachment<Optional<Vector4fc>> colorAttachment = colorAttachments.get(i);
                if (colorAttachment != null) {
                    GpuTextureView colorTexture = colorAttachment.textureView();
                    width = colorTexture.getWidth(0);
                    height = colorTexture.getHeight(0);
                }
            }
        } else if (depthAttachment != null) {
            width = depthAttachment.textureView().getWidth(0);
            height = depthAttachment.textureView().getHeight(0);
        }

        //? if >=26.3 {
        RenderPass.RenderArea renderArea = descriptor.renderArea();
        //? } else {
        /*RenderPass.RenderArea renderArea = descriptor.renderArea;
        assert renderArea != null;*/
        //?}

        long rInfo = this.lomka$getPassScratch();
        long area = rInfo + VkRenderingInfo.RENDERAREA;
        MemoryUtil.memPutInt(area + VkRect2D.OFFSET, renderArea.x());
        MemoryUtil.memPutInt(area + VkRect2D.OFFSET + 4L, renderArea.y());
        MemoryUtil.memPutInt(area + VkRect2D.EXTENT, renderArea.width());
        MemoryUtil.memPutInt(area + VkRect2D.EXTENT + 4L, renderArea.height());

        long colorBase = rInfo + VkRenderingInfo.SIZEOF;
        for (int i = 0; i < colorCount; ++i) {
            long attAddr = colorBase + (long) i * VkRenderingAttachmentInfo.SIZEOF;
            RenderPassDescriptor.Attachment<Optional<Vector4fc>> attachment = colorAttachments.get(i);
            if (attachment != null) {
                VulkanGpuTextureView colorTexture = (VulkanGpuTextureView) attachment.textureView();
                VkRenderingAttachmentInfo.nimageView(attAddr, colorTexture.vkImageView());
                VkRenderingAttachmentInfo.nimageLayout(attAddr, 1);
                VkRenderingAttachmentInfo.nstoreOp(attAddr, 0);
                Optional<Vector4fc> clearValue = attachment.clearValue();
                if (clearValue.isPresent()) {
                    Vector4fc color = clearValue.get();
                    VkRenderingAttachmentInfo.nloadOp(attAddr, 1);
                    long clearAddr = attAddr + VkRenderingAttachmentInfo.CLEARVALUE;
                    MemoryUtil.memPutFloat(clearAddr, color.x());
                    MemoryUtil.memPutFloat(clearAddr + 4L, color.y());
                    MemoryUtil.memPutFloat(clearAddr + 8L, color.z());
                    MemoryUtil.memPutFloat(clearAddr + 12L, color.w());
                } else {
                    VkRenderingAttachmentInfo.nloadOp(attAddr, 0);
                }
            } else {
                VkRenderingAttachmentInfo.nimageView(attAddr, 0L);
                VkRenderingAttachmentInfo.nimageLayout(attAddr, 0);
                VkRenderingAttachmentInfo.nstoreOp(attAddr, 1);
                VkRenderingAttachmentInfo.nloadOp(attAddr, 2);
            }
        }

        MemoryUtil.memPutInt(rInfo + VkRenderingInfo.COLORATTACHMENTCOUNT, colorCount);
        MemoryUtil.memPutAddress(rInfo + VkRenderingInfo.PCOLORATTACHMENTS, colorCount > 0 ? colorBase : 0L);

        //? if neoforge {
        /*boolean hasStencil = false;*/
        //?}
        if (depthAttachment != null) {
            long depthAddr = colorBase + (long) LOMKA$MAX_CACHED_COLOR_ATTACHMENTS * VkRenderingAttachmentInfo.SIZEOF;
            VulkanGpuTextureView vulkanDepthAttachment = (VulkanGpuTextureView) depthAttachment.textureView();
            VkRenderingAttachmentInfo.nimageView(depthAddr, vulkanDepthAttachment.vkImageView());
            VkRenderingAttachmentInfo.nimageLayout(depthAddr, 1);
            VkRenderingAttachmentInfo.nstoreOp(depthAddr, 0);
            OptionalDouble clearValue = depthAttachment.clearValue();
            if (clearValue.isPresent()) {
                VkRenderingAttachmentInfo.nloadOp(depthAddr, 1);
                long clearAddr = depthAddr + VkRenderingAttachmentInfo.CLEARVALUE;
                MemoryUtil.memPutFloat(clearAddr, (float) clearValue.getAsDouble());
                MemoryUtil.memPutInt(clearAddr + 4L, 0);
            } else {
                VkRenderingAttachmentInfo.nloadOp(depthAddr, 0);
            }
            MemoryUtil.memPutAddress(rInfo + VkRenderingInfo.PDEPTHATTACHMENT, depthAddr);
            //? if neoforge {
            /*if (vulkanDepthAttachment.texture().getFormat().hasStencilAspect()) {
                hasStencil = true;
                long stencilAddr = colorBase + (long) (LOMKA$MAX_CACHED_COLOR_ATTACHMENTS + 1) * VkRenderingAttachmentInfo.SIZEOF;
                VkRenderingAttachmentInfo.nimageView(stencilAddr, vulkanDepthAttachment.vkImageView());
                MemoryUtil.memPutAddress(rInfo + VkRenderingInfo.PSTENCILATTACHMENT, stencilAddr);
            } else {
                MemoryUtil.memPutAddress(rInfo + VkRenderingInfo.PSTENCILATTACHMENT, 0L);
            }*/
            //?}
        } else {
            MemoryUtil.memPutAddress(rInfo + VkRenderingInfo.PDEPTHATTACHMENT, 0L);
            //? if neoforge {
            /*MemoryUtil.memPutAddress(rInfo + VkRenderingInfo.PSTENCILATTACHMENT, 0L);*/
            //?}
        }

        KHRDynamicRendering.nvkCmdBeginRenderingKHR(cmdBuf, rInfo);
        VulkanRenderPass pass = new VulkanRenderPass(
            this.device,
            (VulkanCommandEncoder) (Object) this,
            cmdBuf,
            this.checkpointStorage,
            renderArea,
            width,
            height,
            depthAttachment != null,
            //? if neoforge {
            /*hasStencil,*/
            //?}
            descriptor.label()
        );
        this.currentRenderPass = pass;
        cir.setReturnValue(pass);
    }
}
