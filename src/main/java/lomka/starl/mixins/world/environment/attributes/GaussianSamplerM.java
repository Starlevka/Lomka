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

package lomka.starl.mixins.world.environment.attributes;

import net.minecraft.util.Mth;
import net.minecraft.world.attribute.GaussianSampler;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(GaussianSampler.class)
public final class GaussianSamplerM {

    @Shadow @Final private static double[] GAUSSIAN_SAMPLE_KERNEL;

    /**
     * @author Starlev
     * @reason Precomputes per-axis kernel weights outside the 6x6x6 loop, unrolls the inner Y pass, and skips zero-weight edge.
     */
    @Overwrite
    //? if >=26.4 {
    /*public static void sample(
            Vec3 position,
            GaussianSampler.Accumulator accumulator
    ) {*/
    //?} else {
    public static <V> void sample(
            Vec3 position,
            GaussianSampler.Sampler<V> sampler,
            GaussianSampler.Accumulator<V> accumulator
    ) {
    //?}
        double px = position.x() - 0.5D;
        double py = position.y() - 0.5D;
        double pz = position.z() - 0.5D;
        int originX = Mth.floor(px);
        int originY = Mth.floor(py);
        int originZ = Mth.floor(pz);
        double fx = px - (double) originX;
        double fy = py - (double) originY;
        double fz = pz - (double) originZ;

        double[] kernel = GAUSSIAN_SAMPLE_KERNEL;
        double wx0 = Mth.lerp(fx, kernel[1], kernel[0]);
        double wx1 = Mth.lerp(fx, kernel[2], kernel[1]);
        double wx2 = Mth.lerp(fx, kernel[3], kernel[2]);
        double wx3 = Mth.lerp(fx, kernel[4], kernel[3]);
        double wx4 = Mth.lerp(fx, kernel[5], kernel[4]);
        double wx5 = Mth.lerp(fx, kernel[6], kernel[5]);

        double wy0 = Mth.lerp(fy, kernel[1], kernel[0]);
        double wy1 = Mth.lerp(fy, kernel[2], kernel[1]);
        double wy2 = Mth.lerp(fy, kernel[3], kernel[2]);
        double wy3 = Mth.lerp(fy, kernel[4], kernel[3]);
        double wy4 = Mth.lerp(fy, kernel[5], kernel[4]);
        double wy5 = Mth.lerp(fy, kernel[6], kernel[5]);

        int baseX = originX - 2;
        int baseY = originY - 2;
        int baseZ = originZ - 2;

        for (int iz = 0; iz < 6; iz++) {
            double wz = Mth.lerp(fz, kernel[iz + 1], kernel[iz]);
            if (wz == 0.0D) {
                continue;
            }
            int sampleZ = baseZ + iz;
            for (int ix = 0; ix < 6; ix++) {
                double wx = switch (ix) {
                    case 0 -> wx0;
                    case 1 -> wx1;
                    case 2 -> wx2;
                    case 3 -> wx3;
                    case 4 -> wx4;
                    default -> wx5;
                };
                if (wx == 0.0D) {
                    continue;
                }
                double wxz = wx * wz;
                int sampleX = baseX + ix;
                //? if >=26.4 {
                /*if (wy0 != 0.0D) accumulator.accumulate(sampleX, baseY, sampleZ, wxz * wy0);
                if (wy1 != 0.0D) accumulator.accumulate(sampleX, baseY + 1, sampleZ, wxz * wy1);
                if (wy2 != 0.0D) accumulator.accumulate(sampleX, baseY + 2, sampleZ, wxz * wy2);
                if (wy3 != 0.0D) accumulator.accumulate(sampleX, baseY + 3, sampleZ, wxz * wy3);
                if (wy4 != 0.0D) accumulator.accumulate(sampleX, baseY + 4, sampleZ, wxz * wy4);
                if (wy5 != 0.0D) accumulator.accumulate(sampleX, baseY + 5, sampleZ, wxz * wy5);*/
                //?} else {
                if (wy0 != 0.0D) accumulator.accumulate(wxz * wy0, sampler.get(sampleX, baseY, sampleZ));
                if (wy1 != 0.0D) accumulator.accumulate(wxz * wy1, sampler.get(sampleX, baseY + 1, sampleZ));
                if (wy2 != 0.0D) accumulator.accumulate(wxz * wy2, sampler.get(sampleX, baseY + 2, sampleZ));
                if (wy3 != 0.0D) accumulator.accumulate(wxz * wy3, sampler.get(sampleX, baseY + 3, sampleZ));
                if (wy4 != 0.0D) accumulator.accumulate(wxz * wy4, sampler.get(sampleX, baseY + 4, sampleZ));
                if (wy5 != 0.0D) accumulator.accumulate(wxz * wy5, sampler.get(sampleX, baseY + 5, sampleZ));
                //?}
            }
        }
    }
}
