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

package lomka.starl.mixins.hashcode.text_color;

import lomka.starl.common.text.TextColorCache;
import net.minecraft.network.chat.TextColor;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.gen.Invoker;

/** Interns unnamed RGB {@link TextColor} values and removes allocations in {@code hashCode()} and {@code formatValue()}. */
@Mixin(TextColor.class)
public abstract class TextColorM {

    @Shadow @Final private int value;
    @Shadow @Final private String name;

    @Invoker("<init>")
    private static TextColor lomka$new(int rgb) {
        throw new AssertionError();
    }

    /**
     * @author Starlev
     * @reason Reuses unnamed RGB TextColor instances via a lock-free 256-slot table to avoid repeated allocations.
     */
    @Overwrite
    public static TextColor fromRgb(int rgb) {
        int rgb24 = rgb & 0xFFFFFF;
        TextColor cached = TextColorCache.get(rgb24);
        if (cached != null) {
            return cached;
        }
        TextColor created = lomka$new(rgb24);
        TextColorCache.put(rgb24, created);
        return created;
    }

    /**
     * @author Starlev
     * @reason Computes Objects.hash(value, name) directly without Object[] varargs or Integer boxing.
     */
    @Overwrite
    public int hashCode() {
        String n = this.name;
        return 31 * (31 + this.value) + (n != null ? n.hashCode() : 0);
    }

    /**
     * @author Starlev
     * @reason Formats #RRGGBB directly into a char[7] buffer instead of String.format().
     */
    @Overwrite
    public String formatValue() {
        return TextColorCache.formatHex(this.value);
    }
}
