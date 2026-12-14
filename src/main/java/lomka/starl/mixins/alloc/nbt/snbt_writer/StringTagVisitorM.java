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

package lomka.starl.mixins.alloc.nbt.snbt_writer;

import lomka.starl.common.nbt.SnbtKeyRules;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.StringTagVisitor;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;

/** Preserves the SNBT grammar and writes quoted values directly to the visitor buffer. */
@Mixin(StringTagVisitor.class)
public abstract class StringTagVisitorM {

    //? if >=1.21.5 {
    @Shadow @Final private StringBuilder builder;
    //?}

    /**
     * @author Starlev
     * @reason Checks the version's unquoted-key grammar directly, retaining vanilla reserved words and quoting.
     */
    //? if >=1.21.5 {
    @Overwrite
    private void handleKeyEscape(String value) {
        if (!value.equalsIgnoreCase("true") && !value.equalsIgnoreCase("false") &&
            SnbtKeyRules.isUnquoted(value)) {
            this.builder.append(value);
        } else {
            StringTag.quoteAndEscape(value, this.builder);
        }
    }
    //? } else {
    /*@Overwrite
    protected static String handleEscape(String value) {
        return SnbtKeyRules.isUnquoted(value) ? value : StringTag.quoteAndEscape(value);
    }
    *///?}
    //? if >=1.21.5 {
    /**
     * @author Starlev
     * @reason Writes quoted strings directly into the existing visitor buffer.
     */
    @Overwrite
    public void visitString(StringTag value) {
        StringTag.quoteAndEscape(value.value(), this.builder);
    }
    //? }
}
