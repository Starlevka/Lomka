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

package lomka.starl.mixins.net.minecraft.nbt;

import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.StringTagVisitor;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;

/** Uses the vanilla destination-buffer quoting overload introduced with the newer SNBT grammar. */
@Mixin(value = StringTagVisitor.class, priority = 999)
public abstract class MixinStringTagVisitorStrings {
    @Shadow @Final private StringBuilder builder;

    /**
     * @author Starlev
     * @reason Writes quoted strings into the existing visitor buffer, avoiding intermediate buffers and strings.
     */
    @Overwrite
    public void visitString(StringTag value) {
        StringTag.quoteAndEscape(value.value(), this.builder);
    }
}
