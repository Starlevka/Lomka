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

package lomka.starl.mixins.util.misc;

//? if >=1.21.11 {
import net.minecraft.util.Util;
//?} else {
/*import net.minecraft.Util;
*///?}
import java.util.Locale;
import net.minecraft.CharPredicate;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;

@Mixin(Util.class)
public abstract class UtilM {

    /**
     * @author Starlev
     * @reason Replaces Instant.now().toEpochMilli() with intrinsic System.currentTimeMillis(); eliminates heap allocation.
     */
    @Overwrite
    public static long getEpochMillis() {
        return System.currentTimeMillis();
    }

    /**
     * @author Starlev
     * @reason Keeps vanilla's exact pipeline semantics.
     */
    //? if >=1.18 {
    @Overwrite
    public static String sanitizeName(String s, CharPredicate charpredicate) {
        String lower = s.toLowerCase(Locale.ROOT);
        int len = lower.length();
        int firstInvalid = -1;
        for (int i = 0; i < len; ++i) {
            if (!charpredicate.test(lower.charAt(i))) {
                firstInvalid = i;
                break;
            }
        }
        if (firstInvalid < 0) {
            return lower;
        }
        char[] chars = lower.toCharArray();
        chars[firstInvalid] = '_';
        for (int i = firstInvalid + 1; i < len; ++i) {
            if (!charpredicate.test(chars[i])) {
                chars[i] = '_';
            }
        }
        return new String(chars);
    }
    //? }

}
