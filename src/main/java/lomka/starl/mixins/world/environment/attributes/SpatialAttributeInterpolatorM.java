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

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import it.unimi.dsi.fastutil.objects.Reference2DoubleArrayMap;
import java.util.Arrays;
import java.util.Objects;
import net.minecraft.world.attribute.EnvironmentAttribute;
import net.minecraft.world.attribute.EnvironmentAttributeMap;
import net.minecraft.world.attribute.LerpFunction;
import net.minecraft.world.attribute.SpatialAttributeInterpolator;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(SpatialAttributeInterpolator.class)
public class SpatialAttributeInterpolatorM {

    @Unique private EnvironmentAttributeMap[] lomka$sources;
    @Unique private double[] lomka$weights;
    @Unique private int lomka$count;
    @Unique private EnvironmentAttributeMap lomka$lastSource;
    @Unique private int lomka$lastIdx;

    @WrapOperation(
            method = "<init>",
            at = @At(
                    value = "NEW",
                    target = "()Lit/unimi/dsi/fastutil/objects/Reference2DoubleArrayMap;"
            )
    )
    private Reference2DoubleArrayMap<EnvironmentAttributeMap> lomka$skipUnusedMap(
            Operation<Reference2DoubleArrayMap<EnvironmentAttributeMap>> original
    ) {
        return null;
    }

    @Unique
    private void lomka$init() {
        this.lomka$sources = new EnvironmentAttributeMap[8];
        this.lomka$weights = new double[8];
        this.lomka$count = 0;
        this.lomka$lastSource = null;
        this.lomka$lastIdx = -1;
    }

    /**
     * @author Starlev
     * @reason Clears only active source slots and cached last-source hints without map teardown.
     */
    @Overwrite
    public void clear() {
        if (this.lomka$sources == null) {
            this.lomka$init();
            return;
        }
        int n = this.lomka$count;
        if (n > 0) {
            Arrays.fill(this.lomka$sources, 0, n, null);
            this.lomka$count = 0;
        }
        this.lomka$lastSource = null;
        this.lomka$lastIdx = -1;
    }

    /**
     * @author Starlev
     * @reason Tracks spatial sources and weights in flat parallel arrays with a single-entry identity cache, avoiding Double.
     */
    @Overwrite
    public SpatialAttributeInterpolator accumulate(double weight, EnvironmentAttributeMap attributes) {
        if (this.lomka$sources == null) {
            this.lomka$init();
        }
        if (attributes == this.lomka$lastSource && this.lomka$lastIdx >= 0) {
            this.lomka$weights[this.lomka$lastIdx] += weight;
            return (SpatialAttributeInterpolator) (Object) this;
        }
        EnvironmentAttributeMap[] sources = this.lomka$sources;
        double[] weights = this.lomka$weights;
        int n = this.lomka$count;
        for (int i = 0; i < n; i++) {
            if (sources[i] == attributes) {
                weights[i] += weight;
                this.lomka$lastSource = attributes;
                this.lomka$lastIdx = i;
                return (SpatialAttributeInterpolator) (Object) this;
            }
        }
        if (n == sources.length) {
            int newCap = sources.length << 1;
            sources = Arrays.copyOf(sources, newCap);
            weights = Arrays.copyOf(weights, newCap);
            this.lomka$sources = sources;
            this.lomka$weights = weights;
        }
        sources[n] = attributes;
        weights[n] = weight;
        this.lomka$count = n + 1;
        this.lomka$lastSource = attributes;
        this.lomka$lastIdx = n;
        return (SpatialAttributeInterpolator) (Object) this;
    }

    /**
     * @author Starlev
     * @reason Iterates accumulated flat arrays directly without fastIterable or Entry objects.
     */
    @Overwrite
    public <Value> Value applyAttributeLayer(EnvironmentAttribute<Value> attribute, Value currentValue) {
        int n = this.lomka$count;
        if (n == 0) {
            return currentValue;
        }
        EnvironmentAttributeMap[] sources = this.lomka$sources;
        if (n == 1) {
            return sources[0].applyModifier(attribute, currentValue);
        }
        LerpFunction<Value> lerp = attribute.type().spatialLerp();
        double[] weights = this.lomka$weights;
        Value result = null;
        double accumulatedWeight = 0.0D;
        for (int i = 0; i < n; i++) {
            Value targetValue = sources[i].applyModifier(attribute, currentValue);
            double w = weights[i];
            accumulatedWeight += w;
            if (result == null) {
                result = targetValue;
            } else {
                float factor = (float) (w / accumulatedWeight);
                result = lerp.apply(factor, result, targetValue);
            }
        }
        return Objects.requireNonNull(result);
    }
}
