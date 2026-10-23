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

package lomka.starl.mixins.net.minecraft.util;

import net.minecraft.util.ResourceLocation;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

/**
 * Lazy string cache adapted from C2ME's allocation optimizations by ishland.
 * Lower priority lets C2ME's overwrite take precedence when both are installed.
 * The upstream MIT notice is included in META-INF/licenses/lomka-c2me-identifier.txt.
 */
@Mixin(value = ResourceLocation.class, priority = 999)
public abstract class MixinResourceLocation {

    //$ if >=1.12
    @Shadow @Final private String namespace;
    @Shadow @Final private String path;
    //$ else
    // SRG aliases also resolve production Forge fields without a refmap.
    @Shadow(aliases = "field_110626_a") @Final private String resourceDomain;
    @Shadow(aliases = "field_110625_b") @Final private String resourcePath;
    //$ end
    
    @Unique private String lomka$cachedString;

    /**
     * @author ishland (C2ME), Starlev (Lomka adaptation)
     * @reason Reuses the joined domain and path without changing legacy parsing.
     */
    @Overwrite
    public String toString() {
        String cached = this.lomka$cachedString;
        if (cached == null) {
            //$ if >=1.12
            cached = this.namespace + ":" + this.path;
            //$ else
            cached = this.resourceDomain + ":" + this.resourcePath;
            //$ end
            this.lomka$cachedString = cached;
        }
        return cached;
    }
}
