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

package lomka.starl.mixins.alloc.render.gui_state;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
//? if >=26.3 {
/*import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuSampler;
import com.mojang.renderpearl.api.textures.GpuTextureView;*/
//?} else if >=1.21.11 {
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.textures.GpuSampler;
import com.mojang.blaze3d.textures.GpuTextureView;
//?} else {
/*import com.mojang.blaze3d.textures.GpuTextureView;*/
//?}
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.render.TextureSetup;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

/**
 * Reuses {@link TextureSetup} instances via unrolled 4-slot MRU caches for {@code singleTexture}
 * and {@code singleTextureWithLightmap}, and caches {@link TextureSetup#hashCode()} for fast GUI
 * batching and sorting without hash collisions or {@code System.identityHashCode} overhead.
 */
@Mixin(TextureSetup.class)
public abstract class TextureSetupM {

    @Unique private static TextureSetup lomka$s0, lomka$s1, lomka$s2, lomka$s3;
    @Unique private static TextureSetup lomka$lm0, lomka$lm1, lomka$lm2, lomka$lm3;

    @Unique private int lomka$hash;
    @Unique private boolean lomka$hashInit;

    @WrapMethod(method = "hashCode")
    private int lomka$cacheHashCode(Operation<Integer> original) {
        if (this.lomka$hashInit) {
            return this.lomka$hash;
        }
        int h = original.call();
        this.lomka$hash = h;
        this.lomka$hashInit = true;
        return h;
    }

    //? if >=1.21.11 {
    @WrapMethod(method = "singleTexture")
    private static TextureSetup lomka$cacheSingleTexture(
            GpuTextureView texture, GpuSampler sampler, Operation<TextureSetup> original) {
        TextureSetup c = lomka$s0;
        if (c != null && c.texure0() == texture && c.sampler0() == sampler) {
            return c;
        }
        c = lomka$s1;
        if (c != null && c.texure0() == texture && c.sampler0() == sampler) {
            lomka$s1 = lomka$s0;
            lomka$s0 = c;
            return c;
        }
        c = lomka$s2;
        if (c != null && c.texure0() == texture && c.sampler0() == sampler) {
            lomka$s2 = lomka$s1;
            lomka$s1 = lomka$s0;
            lomka$s0 = c;
            return c;
        }
        c = lomka$s3;
        if (c != null && c.texure0() == texture && c.sampler0() == sampler) {
            lomka$s3 = lomka$s2;
            lomka$s2 = lomka$s1;
            lomka$s1 = lomka$s0;
            lomka$s0 = c;
            return c;
        }
        TextureSetup created = original.call(texture, sampler);
        lomka$s3 = lomka$s2;
        lomka$s2 = lomka$s1;
        lomka$s1 = lomka$s0;
        lomka$s0 = created;
        return created;
    }

    @WrapMethod(method = "singleTextureWithLightmap")
    private static TextureSetup lomka$cacheSingleTextureWithLightmap(
            GpuTextureView texture, GpuSampler sampler, Operation<TextureSetup> original) {
        //? if >=26.1 {
        /*GpuTextureView lightmap = Minecraft.getInstance().gameRenderer.lightmap();*/
        //?} else {
        GpuTextureView lightmap = Minecraft.getInstance().gameRenderer.lightTexture().getTextureView();
        //?}
        GpuSampler lightmapSampler = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR);

        TextureSetup c = lomka$lm0;
        if (c != null && c.texure0() == texture && c.sampler0() == sampler && c.texure2() == lightmap && c.sampler2() == lightmapSampler) {
            return c;
        }
        c = lomka$lm1;
        if (c != null && c.texure0() == texture && c.sampler0() == sampler && c.texure2() == lightmap && c.sampler2() == lightmapSampler) {
            lomka$lm1 = lomka$lm0;
            lomka$lm0 = c;
            return c;
        }
        c = lomka$lm2;
        if (c != null && c.texure0() == texture && c.sampler0() == sampler && c.texure2() == lightmap && c.sampler2() == lightmapSampler) {
            lomka$lm2 = lomka$lm1;
            lomka$lm1 = lomka$lm0;
            lomka$lm0 = c;
            return c;
        }
        c = lomka$lm3;
        if (c != null && c.texure0() == texture && c.sampler0() == sampler && c.texure2() == lightmap && c.sampler2() == lightmapSampler) {
            lomka$lm3 = lomka$lm2;
            lomka$lm2 = lomka$lm1;
            lomka$lm1 = lomka$lm0;
            lomka$lm0 = c;
            return c;
        }
        TextureSetup created = original.call(texture, sampler);
        lomka$lm3 = lomka$lm2;
        lomka$lm2 = lomka$lm1;
        lomka$lm1 = lomka$lm0;
        lomka$lm0 = created;
        return created;
    }
    //?} else {
    /*@WrapMethod(method = "singleTexture")
    private static TextureSetup lomka$cacheSingleTexture(
            GpuTextureView texture, Operation<TextureSetup> original) {
        TextureSetup c = lomka$s0;
        if (c != null && c.texure0() == texture) {
            return c;
        }
        c = lomka$s1;
        if (c != null && c.texure0() == texture) {
            lomka$s1 = lomka$s0;
            lomka$s0 = c;
            return c;
        }
        c = lomka$s2;
        if (c != null && c.texure0() == texture) {
            lomka$s2 = lomka$s1;
            lomka$s1 = lomka$s0;
            lomka$s0 = c;
            return c;
        }
        c = lomka$s3;
        if (c != null && c.texure0() == texture) {
            lomka$s3 = lomka$s2;
            lomka$s2 = lomka$s1;
            lomka$s1 = lomka$s0;
            lomka$s0 = c;
            return c;
        }
        TextureSetup created = original.call(texture);
        lomka$s3 = lomka$s2;
        lomka$s2 = lomka$s1;
        lomka$s1 = lomka$s0;
        lomka$s0 = created;
        return created;
    }

    @WrapMethod(method = "singleTextureWithLightmap")
    private static TextureSetup lomka$cacheSingleTextureWithLightmap(
            GpuTextureView texture, Operation<TextureSetup> original) {
        GpuTextureView lightmap = Minecraft.getInstance().gameRenderer.lightTexture().getTextureView();
        TextureSetup c = lomka$lm0;
        if (c != null && c.texure0() == texture && c.texure2() == lightmap) {
            return c;
        }
        c = lomka$lm1;
        if (c != null && c.texure0() == texture && c.texure2() == lightmap) {
            lomka$lm1 = lomka$lm0;
            lomka$lm0 = c;
            return c;
        }
        c = lomka$lm2;
        if (c != null && c.texure0() == texture && c.texure2() == lightmap) {
            lomka$lm2 = lomka$lm1;
            lomka$lm1 = lomka$lm0;
            lomka$lm0 = c;
            return c;
        }
        c = lomka$lm3;
        if (c != null && c.texure0() == texture && c.texure2() == lightmap) {
            lomka$lm3 = lomka$lm2;
            lomka$lm2 = lomka$lm1;
            lomka$lm1 = lomka$lm0;
            lomka$lm0 = c;
            return c;
        }
        TextureSetup created = original.call(texture);
        lomka$lm3 = lomka$lm2;
        lomka$lm2 = lomka$lm1;
        lomka$lm1 = lomka$lm0;
        lomka$lm0 = created;
        return created;
    }*/
    //?}
}
