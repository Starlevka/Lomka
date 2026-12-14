//$ if >=1.12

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

import it.unimi.dsi.fastutil.objects.ObjectArraySet;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Replaces vanilla's per-entity empty {@code HashSet} scoreboard tag map with a compact
 * {@link ObjectArraySet} sharing an empty backing array, and short-circuits empty recursive
 * passenger queries before allocating temporary sets.
 */
@Mixin(Entity.class)
public abstract class EntityM {

    @Shadow @Final @Mutable private Set<String> commandTags;

    @Shadow
    public abstract List<Entity> getPassengers();

    @Inject(method = "<init>", at = @At("TAIL"))
    private void lomka$compactCommandTags(CallbackInfo ci) {
        this.commandTags = new ObjectArraySet<String>();
    }

    @Inject(
        method = "getAllUniquePassengers()Ljava/util/Collection;",
        at = @At("HEAD"),
        cancellable = true
    )
    private void lomka$fastEmptyAllUniquePassengers(CallbackInfoReturnable<Collection<Entity>> cir) {
        if (this.getPassengers().isEmpty()) {
            cir.setReturnValue(Collections.emptySet());
        }
    }

    @Inject(
        method = "getAllUniquePassengersOfType(Ljava/lang/Class;)Ljava/util/Collection;",
        at = @At("HEAD"),
        cancellable = true
    )
    private <T extends Entity> void lomka$fastEmptyAllUniquePassengersOfType(
        Class<T> entityClass,
        CallbackInfoReturnable<Collection<T>> cir
    ) {
        if (this.getPassengers().isEmpty()) {
            cir.setReturnValue(Collections.emptySet());
        }
    }
}
//$ end
