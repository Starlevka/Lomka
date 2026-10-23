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

package lomka.starl.mixins.net.minecraft.resources;

import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

/**
 * Lazy string cache adapted from C2ME's allocation optimizations by ishland.
 * Lower priority lets C2ME's overwrite take precedence when both are installed.
 * The upstream MIT notice is included in META-INF/licenses/lomka-c2me-identifier.txt.
 *
 * <p>Mojang renamed the patched class in 1.21.11. The mixin keeps a neutral name on
 * purpose: the version dependent name of a renamed class would differ from the file
 * name, which the source filter of the build would then exclude silently.
 */
@Mixin(value = Identifier.class, priority = 999)
public abstract class MixinResourceId {

    @Shadow @Final private String namespace;
    @Shadow @Final private String path;

    @Unique private String lomka$cachedString;

    /**
     * @author ishland (C2ME), Starlev (Lomka adaptation)
     * @reason Reuses the joined namespace and path for repeated string conversions.
     */
    @Overwrite
    public String toString() {
        String cached = this.lomka$cachedString;
        if (cached == null) {
            cached = this.namespace + ":" + this.path;
            this.lomka$cachedString = cached;
        }
        return cached;
    }
}
