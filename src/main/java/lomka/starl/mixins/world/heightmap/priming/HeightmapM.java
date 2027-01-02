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
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.Heightmap;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

@Mixin(value = Heightmap.class, priority = 999) // Compatibility with others Heightmaps
public abstract class HeightmapM implements IHeightmap {

    @Shadow
    private void setHeight(int x, int z, int height) {
        throw new AssertionError();
    }

    /*
     * Priming writes into every requested map, not just the one this shadow belongs to,
     * and routes through Heightmap#setHeight so mods caching BitStorage writes (e.g. Moonrise)
     * stay synchronized.
     */
    @Override
    @Unique
    public void lomka$setHeight(int x, int z, int height) {
        this.setHeight(x, z, height);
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
