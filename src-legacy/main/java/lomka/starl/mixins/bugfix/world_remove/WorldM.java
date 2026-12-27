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

package lomka.starl.mixins.bugfix.world_remove;

import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Avoids quadratic {@code ArrayList.removeAll(ArrayList)} stalls during {@link World#updateEntities()}
 * by skipping empty removals and switching to a {@link HashSet} once the batch reaches 16 entries.
 */
@Mixin(World.class)
public abstract class WorldM {

    private static final int LOMKA_HASH_THRESHOLD = 16;

    @Redirect(
        method = "updateEntities()V",
        at = @At(value = "INVOKE", target = "Ljava/util/List;removeAll(Ljava/util/Collection;)Z")
    )
    private boolean lomka$fastRemoveAll(List<?> target, Collection<?> toRemove) {
        if (toRemove.isEmpty() || target.isEmpty()) {
            return false;
        }
        if (toRemove.size() < LOMKA_HASH_THRESHOLD) {
            return target.removeAll(toRemove);
        }
        return target.removeAll(new HashSet<Object>(toRemove));
    }
}
