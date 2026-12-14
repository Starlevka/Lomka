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

package lomka.starl.mixins.hashcode.style;

import java.util.Arrays;
import java.util.Objects;
import net.minecraft.network.chat.contents.TranslatableContents;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

@Mixin(TranslatableContents.class)
public abstract class TranslatableContentsM {

    @Shadow @Final private String key;
    @Shadow @Final private String fallback;
    @Shadow @Final private Object[] args;

    @Unique private int lomka$hashCode;

    /**
     * @author Starlev
     * @reason Caches TranslatableContents hashCode to avoid repeated Arrays.hashCode(args) in component caches.
     */
    @Overwrite(remap = false)
    public int hashCode() {
        int h = this.lomka$hashCode;
        if (h == 0) {
            h = Objects.hashCode(this.key);
            h = 31 * h + Objects.hashCode(this.fallback);
            h = 31 * h + (this.args == null ? 0 : (this.args.length == 0 ? 1 : Arrays.hashCode(this.args)));
            if (h == 0) h = 1;
            this.lomka$hashCode = h;
        }
        return h;
    }
}
