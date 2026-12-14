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

package lomka.starl.common.render.lighting;

//? if >=1.19 {
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.world.effect.MobEffects;
import org.joml.Vector3f;
//?}

/** Shared color unpacking and lightmap factor helpers across LightTexture and LightmapRenderStateExtractor. */
public final class LightmapMath {
    private LightmapMath() {}

    //? if >=1.19 {
    /** Unpacks a 24-bit RGB color into normalized [0, 1] components in {@code target}. */
    public static void setRgb24(Vector3f target, int rgb24) {
        target.set(
                (float) (rgb24 >> 16 & 255) / 255.0F,
                (float) (rgb24 >> 8 & 255) / 255.0F,
                (float) (rgb24 & 255) / 255.0F
        );
    }

    /** Computes the night-vision / conduit-power lightmap boost for {@code player}. */
    public static float nightVisionIntensity(LocalPlayer player, float partialTicks) {
        if (player.hasEffect(MobEffects.NIGHT_VISION)) {
            //? if >=26.2 {
            /*return GameRenderer.nightVisionScale(player, partialTicks);
            *///?} else {
            return GameRenderer.getNightVisionScale(player, partialTicks);
            //?}
        }
        float waterVision = player.getWaterVision();
        if (waterVision > 0.0F && player.hasEffect(MobEffects.CONDUIT_POWER)) {
            return waterVision;
        }
        return 0.0F;
    }

    /** Applies the End flash intensity boost to {@code baseSkyFactor}. */
    public static float applyEndFlash(float baseSkyFactor, float intensity, boolean createWorldFog) {
        return baseSkyFactor + (createWorldFog ? intensity / 3.0F : intensity);
    }
    //?}
}
