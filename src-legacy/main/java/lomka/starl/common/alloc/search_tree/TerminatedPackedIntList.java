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
package lomka.starl.common.alloc.search_tree;

/**
 * The character list of a suffix array, packed into two bytes per element.
 *
 * <p>The list holds the characters of every indexed string plus a negative terminator
 * after each of them, which is one value more than a char can address. The terminator
 * therefore takes the char zero and nonzero characters are stored as they are. A real
 * NUL character promotes the list to int storage before insertion, preserving both
 * that character and the distinct negative terminator.
 */
public final class TerminatedPackedIntList extends PackedIntList {

    @Override
    protected boolean fits(int value) {
        return value == -1 || (value > 0 && value <= 0xFFFF);
    }

    @Override
    protected char encode(int value) {
        return value < 0 ? '\u0000' : (char) value;
    }

    @Override
    protected int decode(char value) {
        return value == '\u0000' ? -1 : value;
    }
}
//$ end
