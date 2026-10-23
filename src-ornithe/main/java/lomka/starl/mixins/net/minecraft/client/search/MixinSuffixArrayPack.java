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

//$ if >=1.12
package lomka.starl.mixins.net.minecraft.client.search;

import it.unimi.dsi.fastutil.ints.IntList;
import lomka.starl.utils.list.AdaptiveIntList;
import lomka.starl.utils.list.PackedIntList;
import lomka.starl.utils.list.TerminatedPackedIntList;
import net.minecraft.client.search.SuffixArray;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * @author Starlev
 * Uses compact primitive lists for the character, word and offset indexes.
 * Offsets start as unsigned bytes and widen to chars or ints when needed. The
 * character and word lists retain their char-backed storage and int fallback.
 */
@Mixin(SuffixArray.class)
public abstract class MixinSuffixArrayPack {

    @Mutable @Shadow private IntList chars;
    @Shadow private IntList suffixToValue;
    @Shadow private IntList offsets;

    /**
     * Replaces the three index lists with their packed views. The lists are only filled
     * afterwards, so no entry is lost and the index is built into the packed storage from
     * the start.
     */
    @Inject(method = "<init>", at = @At("RETURN"))
    private void lomka$packIndex(CallbackInfo ci) {
        this.chars = new TerminatedPackedIntList();
        this.suffixToValue = new PackedIntList();
        this.offsets = new AdaptiveIntList();
    }
}
//$ end
