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

package lomka.starl.mixins.render.gpu.opengl;

//? if >=26.3 {
/*import com.mojang.renderpearl.backend.opengl.GlTexture;
*///? } else {
import com.mojang.blaze3d.opengl.GlTexture;
//?}
import lomka.starl.common.render.gpu.IGlTexture;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

/** Caches the last GL_TEXTURE_BASE_LEVEL and GL_TEXTURE_MAX_LEVEL applied to this texture object. */
@Mixin(GlTexture.class)
public abstract class GlTextureM implements IGlTexture {

    // Stored as (level + 1) so the default 0 represents uncached (-1) without an inline initializer.
    @Unique private int lomka$cachedBaseMipLevelPlusOne;
    @Unique private int lomka$cachedMaxMipLevelPlusOne;

    @Override
    @Unique
    public int lomka$getCachedBaseMipLevel() {
        return this.lomka$cachedBaseMipLevelPlusOne - 1;
    }

    @Override
    @Unique
    public void lomka$setCachedBaseMipLevel(final int level) {
        this.lomka$cachedBaseMipLevelPlusOne = level + 1;
    }

    @Override
    @Unique
    public int lomka$getCachedMaxMipLevel() {
        return this.lomka$cachedMaxMipLevelPlusOne - 1;
    }

    @Override
    @Unique
    public void lomka$setCachedMaxMipLevel(final int level) {
        this.lomka$cachedMaxMipLevelPlusOne = level + 1;
    }
}
