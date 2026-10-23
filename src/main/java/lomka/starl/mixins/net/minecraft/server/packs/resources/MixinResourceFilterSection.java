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

package lomka.starl.mixins.net.minecraft.server.packs.resources;

import java.util.List;
import net.minecraft.server.packs.resources.ResourceFilterSection;
import net.minecraft.util.IdentifierPattern;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(ResourceFilterSection.class)
public abstract class MixinResourceFilterSection {

    @Shadow @Final private List<IdentifierPattern> blockList;

    /**
     * @author Starlev
     * @reason Checks namespace predicates in order without a stream pipeline,
     *         retaining the first-match short circuit and original regex predicates.
     */
    @Overwrite
    public boolean isNamespaceFiltered(String namespace) {
        List<IdentifierPattern> rules = this.blockList;
        for (int i = 0, count = rules.size(); i < count; i++) {
            if (rules.get(i).namespacePredicate().test(namespace)) {
                return true;
            }
        }
        return false;
    }

    /**
     * @author Starlev
     * @reason Checks path predicates in order without a stream pipeline,
     *         retaining the first-match short circuit and original regex predicates.
     */
    @Overwrite
    public boolean isPathFiltered(String path) {
        List<IdentifierPattern> rules = this.blockList;
        for (int i = 0, count = rules.size(); i < count; i++) {
            if (rules.get(i).pathPredicate().test(path)) {
                return true;
            }
        }
        return false;
    }
}
