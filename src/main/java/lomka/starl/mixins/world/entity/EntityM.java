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

/*? if (>=1.18.2 && <26.1) || >=26.4 { */
/*? if fabric || neoforge { */
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
/*? } else { */
/*import org.spongepowered.asm.mixin.Unique;*/
/*?} */
/*?} */
/*? if >=1.21.4 { */
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
/*?} */
import it.unimi.dsi.fastutil.objects.ObjectArraySet;
/*? if <26.1 { */
import it.unimi.dsi.fastutil.objects.ReferenceArraySet;
/*?} */
import java.util.HashSet;
import java.util.Set;
import net.minecraft.world.entity.Entity;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
/*? if >=1.21.6 { */
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
/*?} */
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Compacts per-entity collection allocations ({@code movementThisTick}, {@code tags},
 * {@code fluidOnEyes}, {@code visitedBlocks}) without allocating discarded vanilla sets.
 */
@Mixin(Entity.class)
public abstract class EntityM {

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

    /*? if >=1.21.4 { */
    @Redirect(
            method = "<init>",
            at = @At(value = "NEW", target = "()Lit/unimi/dsi/fastutil/longs/LongOpenHashSet;")
    )
    private static LongOpenHashSet lomka$compactVisitedBlocks() {
        return new LongOpenHashSet(2);
    }
    /*?} */

    /*? if <26.4 { */
    @Redirect(
            method = "<init>",
            at = @At(value = "INVOKE", target = "Lcom/google/common/collect/Sets;newHashSet()Ljava/util/HashSet;")
    )
    private HashSet<String> lomka$skipVanillaTagsSet() {
        return null;
    }
    /*?} */

    /*? if >=1.18.2 && <26.1 { */
    /*? if fabric || neoforge { */
    @SuppressWarnings("rawtypes")
    @WrapOperation(
            method = "<init>",
            at = @At(value = "NEW", target = "()Ljava/util/HashSet;")
    )
    private static HashSet lomka$skipVanillaFluidOnEyesSet(Operation<HashSet> original) {
        return null;
    }
    /*? } else { */
    /*@Unique
    @SuppressWarnings("rawtypes")
    private static final HashSet LOMKA$DISCARDED_FLUID_SET = new HashSet(0);

    @SuppressWarnings("rawtypes")
    @Redirect(
            method = "<init>",
            at = @At(value = "NEW", target = "()Ljava/util/HashSet;")
    )
    private HashSet lomka$skipVanillaFluidOnEyesSet() {
        return LOMKA$DISCARDED_FLUID_SET;
    }*/
    /*?} */
    /*?} else if >=26.4 { */
    /*@WrapOperation(
            method = "<init>",
            at = @At(value = "NEW", target = "()Ljava/util/HashSet;")
    )
    private static HashSet<String> lomka$skipVanillaTagsSet(Operation<HashSet<String>> original) {
        return null;
    }*/
    /*?} */

    @Redirect(
            method = "<init>",
            at = @At(
                    value = "FIELD",
                    target = "Lnet/minecraft/world/entity/Entity;tags:Ljava/util/Set;",
                    opcode = Opcodes.PUTFIELD
            )
    )
    private void lomka$initCompactTags(Entity self, Set<String> ignored) {
        this.tags = new ObjectArraySet<>(0);
    }

    /*? if >=1.18.2 && <26.1 { */
    @SuppressWarnings("rawtypes")
    @Redirect(
            method = "<init>",
            at = @At(
                    value = "FIELD",
                    target = "Lnet/minecraft/world/entity/Entity;fluidOnEyes:Ljava/util/Set;",
                    opcode = Opcodes.PUTFIELD
            )
    )
    private void lomka$initCompactFluidOnEyes(Entity self, Set ignored) {
        this.fluidOnEyes = new ReferenceArraySet(0);
    }
    /*?} */
}
