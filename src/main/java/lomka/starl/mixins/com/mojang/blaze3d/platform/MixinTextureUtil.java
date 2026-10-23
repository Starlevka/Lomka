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

package lomka.starl.mixins.com.mojang.blaze3d.platform;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.platform.TextureUtil;
import it.unimi.dsi.fastutil.ints.IntArrayFIFOQueue;
import net.minecraft.util.ARGB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Uses the propagated source color as the visited marker in the multi-source breadth-first
 * traversal. Every source has nonzero alpha, so zero denotes an unvisited pixel. First
 * discovery gives the shortest distance; retaining source and neighbor order preserves ties.
 */
@Mixin(TextureUtil.class)
public abstract class MixinTextureUtil {

    /* Keeps vanilla pixel access and traversal order while removing the distance array. */
    @Inject(method = "solidify", at = @At("HEAD"), cancellable = true)
    private static void lomka$solidify(NativeImage image, CallbackInfo ci) {
        if (image == null) {
            return;
        }

        int   width  = image.getWidth();
        int   height = image.getHeight();
        int[] colors = new int[width * height];
        IntArrayFIFOQueue queue = new IntArrayFIFOQueue();

        for (int x = 0; x < width; x++) {
            for (int y = 0; y < height; y++) {
                int color = image.getPixel(x, y);
                if (ARGB.alpha(color) != 0) {
                    int index = x + y * width;
                    colors[index] = color;
                    queue.enqueue(index);
                }
            }
        }

        while (!queue.isEmpty()) {
            int index = queue.dequeueInt();
            int x     = index % width;
            int y     = index / width;
            int color = colors[index];

            if (x + 1 < width && colors[index + 1] == 0) {
                colors[index + 1] = color;
                queue.enqueue(index + 1);
            }
            if (x > 0 && colors[index - 1] == 0) {
                colors[index - 1] = color;
                queue.enqueue(index - 1);
            }
            if (y + 1 < height && colors[index + width] == 0) {
                colors[index + width] = color;
                queue.enqueue(index + width);
            }
            if (y > 0 && colors[index - width] == 0) {
                colors[index - width] = color;
                queue.enqueue(index - width);
            }
        }

        for (int x = 0; x < width; x++) {
            for (int y = 0; y < height; y++) {
                int color = image.getPixel(x, y);
                image.setPixel(x, y, ARGB.alpha(color) == 0 ? ARGB.color(0, colors[x + y * width]) : color);
            }
        }

        ci.cancel();
    }
}
