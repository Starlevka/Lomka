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

package lomka.starl.mixins.world.heightmap.priming;

import java.util.Set;
import lomka.starl.common.world.heightmap.IHeightmap;
import lomka.starl.common.world.heightmap.ScratchHeightmap;
import net.minecraft.util.BitStorage;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.Heightmap;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

@Mixin(value = Heightmap.class, priority = 999) // Compatibility with others Heightmaps
public abstract class HeightmapM implements IHeightmap {

    @Shadow @Final private BitStorage data;

    /*
     * Priming writes into every requested map, not just the one this shadow belongs to,
     * and a @Shadow only resolves against the receiving instance - so the write goes
     * through IHeightmap, implemented here on behalf of every map.
     */
    @Override
    @Unique
    public void lomka$setHeightAt(int index, int height) {
        this.data.set(index, height);
    }

    /**
     * @author Starlev
     * @reason Vanilla reaches every block through a MutableBlockPos lookup on the chunk, walking Y by Y from the highest filled.
     */
    @Overwrite
    public static void primeHeightmaps(ChunkAccess chunk, Set<Heightmap.Types> types) {
        ScratchHeightmap.prime(chunk, types);
    }
}
