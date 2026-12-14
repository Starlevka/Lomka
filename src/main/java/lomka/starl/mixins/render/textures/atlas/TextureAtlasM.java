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

package lomka.starl.mixins.render.textures.atlas;

import com.mojang.blaze3d.systems.CommandEncoder;
import com.mojang.blaze3d.systems.GpuDevice;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
//? if <1.21.11 {
/*import com.mojang.blaze3d.textures.GpuTexture;
*///?}
import com.mojang.blaze3d.textures.GpuTextureView;
import net.minecraft.client.renderer.texture.SpriteContents;
//? if <1.21.11 {
/*import net.minecraft.resources.Identifier;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
*///?} else {
import net.minecraft.resources.Identifier;
//?}
import net.minecraft.client.renderer.texture.TextureAtlas;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;
import java.util.OptionalInt;
import java.util.function.Supplier;

@Mixin(value = TextureAtlas.class, priority = 500) // Sodium compatibility
public abstract class TextureAtlasM {

    /**
     * @author Starlev
     * @reason Ticks animation frames with a plain indexed loop, avoiding the vanilla iterator allocation on the per-frame atlas animation path.
     */
    //? if <1.21.11 {
    /*@Shadow private List<TextureAtlasSprite.Ticker> animatedTextures;

    @Overwrite
    public void cycleAnimationFrames() {
        GpuTexture tex = ((AbstractTextureA) (Object) this).lomka$texture();
        if (tex != null) {
            List<TextureAtlasSprite.Ticker> list = this.animatedTextures;
            for (int i = 0, n = list.size(); i < n; i++) {
                list.get(i).tickAndUpload(tex);
            }
        }
    }
    *///?} else {
    @Shadow private List<SpriteContents.AnimationState> animatedTexturesStates;
    @Shadow private GpuTextureView[] mipViews;
    @Shadow private int maxMipLevel;
    @Shadow private Identifier location;

    @Unique private GpuDevice lomka$device;
    @Unique private @Nullable Supplier<String> lomka$animateLabelSupplier;
    @Unique private int[] lomka$dirty;
    @Unique private int lomka$dirtyCount;

    /**
     * Captures the GPU device once at construction so animation uploads avoid the
     * RenderSystem.getDevice() lookup on every frame.
     */
    @Inject(method = "<init>", at = @At("RETURN"))
    private void lomka$initDevice(Identifier location, CallbackInfo ci) {
        this.lomka$device = RenderSystem.getDevice();
    }

    /**
     * @author Starlev
     * @reason Ticks every animation state once while collecting the states that need drawing, so the scan and the per-mip draw loops share one index list.
     */
    @Overwrite
    public void cycleAnimationFrames() {
        if (((AbstractTextureA) (Object) this).lomka$texture() == null) {
            return;
        }
        List<SpriteContents.AnimationState> states = this.animatedTexturesStates;
        int count = states.size();
        int[] dirty = this.lomka$dirty;
        if (dirty == null || dirty.length < count) {
            dirty = new int[count];
            this.lomka$dirty = dirty;
        }
        int n = 0;
        for (int i = 0; i < count; i++) {
            SpriteContents.AnimationState state = states.get(i);
            state.tick();
            if (state.needsToDraw()) {
                dirty[n++] = i;
            }
        }
        this.lomka$dirtyCount = n;
        if (n != 0) {
            this.lomka$drawDirty();
        }
    }

    /**
     * @author Starlev
     * @reason Collects drawable states without ticking and batches the initial atlas upload.
     */
    @Overwrite
    private void uploadAnimationFrames() {
        List<SpriteContents.AnimationState> states = this.animatedTexturesStates;
        int count = states.size();
        int[] dirty = this.lomka$dirty;
        if (dirty == null || dirty.length < count) {
            dirty = new int[count];
            this.lomka$dirty = dirty;
        }
        int n = 0;
        for (int i = 0; i < count; i++) {
            if (states.get(i).needsToDraw()) {
                dirty[n++] = i;
            }
        }
        this.lomka$dirtyCount = n;
        if (n != 0) {
            this.lomka$drawDirty();
        }
    }

    // Draws the indices collected above; needsToDraw stays constant between the scan and
    // the draws because drawToAtlas never mutates the animation state.
    @Unique
    private void lomka$drawDirty() {
        List<SpriteContents.AnimationState> states = this.animatedTexturesStates;
        int[] dirty = this.lomka$dirty;
        int n = this.lomka$dirtyCount;

        Supplier<String> labelSupplier = this.lomka$animateLabelSupplier;
        if (labelSupplier == null) {
            String passLabel = "Animate " + this.location;
            labelSupplier = () -> passLabel;
            this.lomka$animateLabelSupplier = labelSupplier;
        }

        CommandEncoder encoder = this.lomka$device.createCommandEncoder();

        for (int mip = 0; mip <= this.maxMipLevel; mip++) {
            //? if >=26.2 {
            /*RenderPass renderpass = encoder.createRenderPass(labelSupplier, this.mipViews[mip], java.util.Optional.empty());*/
            //?} else {
            RenderPass renderpass = encoder.createRenderPass(labelSupplier, this.mipViews[mip], OptionalInt.empty());
            //?}

            try {
                //? if >=26.2 {
                /*RenderSystem.bindDefaultUniforms(renderpass);
                *///?}
                for (int k = 0; k < n; k++) {
                    SpriteContents.AnimationState state = states.get(dirty[k]);
                    state.drawToAtlas(renderpass, state.getDrawUbo(mip));
                }
            } catch (Throwable t) {
                try { renderpass.close(); } catch (Throwable t2) { t.addSuppressed(t2); }
                throw t;
            }
            renderpass.close();
        }
    }

    //?}
}
