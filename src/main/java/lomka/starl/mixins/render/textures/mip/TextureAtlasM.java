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

import lomka.starl.common.render.textures.ISpriteContents;
import net.minecraft.client.renderer.texture.SpriteContents;
import net.minecraft.client.renderer.texture.SpriteLoader;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Map;

@Mixin(TextureAtlas.class)
public abstract class TextureAtlasM {

    @Shadow private Map<Identifier, TextureAtlasSprite> texturesByName;

    // Releases the generated mip levels of every non-animated sprite, once the atlas has finished uploading.
    @Inject(method = "upload", at = @At("RETURN"))
    private void lomka$releaseUnusedMipLevels(SpriteLoader.Preparations preparations, CallbackInfo ci) {
        for (TextureAtlasSprite sprite : this.texturesByName.values()) {
            SpriteContents contents = sprite.contents();
            if (contents != null) {
                ((ISpriteContents) (Object) contents).lomka$releaseUnusedMipLevels();
            }
        }
    }
}