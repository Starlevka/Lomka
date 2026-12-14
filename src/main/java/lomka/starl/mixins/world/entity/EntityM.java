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

package lomka.starl.mixins.world.entity;

import com.google.common.collect.ImmutableList;
import it.unimi.dsi.fastutil.objects.ObjectArraySet;
/*? if <26.1 { */
import it.unimi.dsi.fastutil.objects.ReferenceArraySet;
/*?} */
import java.util.Set;
/*? if <1.18.2 { */
/*import java.util.List;
*//*?} */
import java.util.stream.Stream;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
/*? if >=1.21.6 { */
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
/*?} */
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Compacts per-entity collection allocations ({@code movementThisTick}, {@code tags},
 * {@code fluidOnEyes}, {@code fluidHeight}) and short-circuits empty passenger streams.
 */
@Mixin(Entity.class)
public abstract class EntityM {

    /*? if >=1.18.2 { */
    @Shadow private ImmutableList<Entity> passengers;
    /*?} else { */
    /*@Shadow private List<Entity> passengers;
    *//*?} */
    @Shadow @Final @Mutable private Set<String> tags;
    /*? if >=1.18.2 && <26.1 { */
    @SuppressWarnings("rawtypes")
    @Shadow @Final @Mutable private Set fluidOnEyes;
    /*?} */

    /*? if >=1.21.6 { */
    @ModifyConstant(method = "<init>", constant = @Constant(intValue = 100))
    private static int lomka$compactMovementQueueCapacity(int vanillaCapacity) {
        return 4;
    }
    /*?} */

    @SuppressWarnings("rawtypes")
    @Inject(method = "<init>", at = @At("TAIL"))
    private void lomka$compactEntityCollections(CallbackInfo ci) {
        this.tags = new ObjectArraySet<>(0);
        /*? if >=1.18.2 && <26.1 { */
        this.fluidOnEyes = new ReferenceArraySet(0);
        /*?} */
    }

    @Inject(method = "getSelfAndPassengers", at = @At("HEAD"), cancellable = true)
    private void lomka$fastEmptySelfAndPassengers(CallbackInfoReturnable<Stream<Entity>> cir) {
        if (this.passengers.isEmpty()) {
            cir.setReturnValue(Stream.of((Entity) (Object) this));
        }
    }

    /*? if >=1.21 { */
    @Inject(method = "getIndirectPassengersStream", at = @At("HEAD"), cancellable = true)
    private void lomka$fastEmptyIndirectPassengers(CallbackInfoReturnable<Stream<Entity>> cir) {
        if (this.passengers.isEmpty()) {
            cir.setReturnValue(Stream.empty());
        }
    }
    /*?} */
}
