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

package lomka.starl.mixins.render.textures.mip;

import com.mojang.blaze3d.platform.NativeImage;
import lomka.starl.common.render.textures.ISpriteContents;
import net.minecraft.client.renderer.texture.SpriteContents;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

/** Drops the mip levels a sprite will never be re-uploaded from, keeping level 0. */
@Mixin(SpriteContents.class)
public abstract class SpriteContentsM implements ISpriteContents {

    @Shadow private NativeImage[] byMipLevel;

    /** Frees every mip level above 0 and truncates the chain so the next {@code close()} does not free them twice. */
    @Override
    @Unique
    public void lomka$releaseUnusedMipLevels() {
        NativeImage[] mips = this.byMipLevel;
        if (mips == null || mips.length <= 1) {
            return;
        }

        // An animated sprite re-reads the chain from its ticker every frame, so it keeps all of it.
        // Above 1.21.9 that is asked directly; below it the question is answered through
        // getUniqueFrames(), which returns a single-element stream for a static sprite and two or
        // more entries for an animated one - SpriteContents#createAnimatedTexture returns null
        // whenever the frame list holds one entry or fewer, so the two cases cannot overlap.
        //? if >=1.21.9 {
        if (((SpriteContents) (Object) this).isAnimated()) {
            return;
        }
        //? } else {
        /*if (((SpriteContents) (Object) this).getUniqueFrames().count() > 1L) {
            return;
        }
        *///? }

        for (int i = 1; i < mips.length; i++) {
            mips[i].close();
        }

        this.byMipLevel = new NativeImage[]{mips[0]};
    }
}