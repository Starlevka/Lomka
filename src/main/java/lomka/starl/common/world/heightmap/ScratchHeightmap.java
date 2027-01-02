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

package lomka.starl.common.world.heightmap;

import java.util.Arrays;
import java.util.Set;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.chunk.PalettedContainer;
import net.minecraft.world.level.levelgen.Heightmap;

/** Thread-confined scratch arrays and priming loop for {@code Heightmap.primeHeightmaps}. */
public final class ScratchHeightmap {

    private static final ThreadLocal<ScratchHeightmap> INSTANCE =
            ThreadLocal.withInitial(ScratchHeightmap::new);

    private IHeightmap[] maps = new IHeightmap[0];
    private Heightmap.Types[] types = new Heightmap.Types[0];
    private BlockState[] uniforms = new BlockState[0];

    private ScratchHeightmap() {
    }

    /** Primes all requested heightmaps on {@code chunk} using thread-local scratch arrays. */
    public static void prime(ChunkAccess chunk, Set<Heightmap.Types> types) {
        if (types.isEmpty()) {
            return;
        }

        int requested = types.size();
        ScratchHeightmap scratch = INSTANCE.get();
        IHeightmap[] maps = scratch.maps(requested);
        Heightmap.Types[] tracked = scratch.types(requested);
        BlockState[] uniforms = null;
        int count = 0;
        int sectionCount = 0;
        try {
            for (Heightmap.Types type : types) {
                maps[count] = (IHeightmap) chunk.getOrCreateHeightmapUnprimed(type);
                tracked[count] = type;
                count++;
            }

            int initialPending = (1 << count) - 1;

            //? if >=1.21.4 {
            int minY = chunk.getMinY();
            //?} else if >=1.18 {
            /*int minY = chunk.getMinBuildHeight();
            *///?} else {
            /*int minY = 0;
            *///?}

            LevelChunkSection[] sections = chunk.getSections();

            /*
             * One uniform state per section, null meaning "walk the blocks". A null/non-air
             * section is also what bounds the walk: vanilla starts at the highest filled
             * section (same hasOnlyAir criterion) and above it no block can match.
             */
            sectionCount = sections.length;
            uniforms = scratch.uniforms(sectionCount);
            int topSection = -1;
            //? if >=1.18 {
            for (int section = 0; section < sectionCount; section++) {
                LevelChunkSection levelChunkSection = sections[section];
                if (levelChunkSection == null || levelChunkSection.hasOnlyAir()) {
                    continue;
                }

                topSection = section;
                PalettedContainer<BlockState> states = levelChunkSection.getStates();
                if (states instanceof IPalettedContainer) {
                    BlockState uniform = (BlockState) ((IPalettedContainer) states).lomka$uniformValue();
                    if (uniform != null && !uniform.isAir()) {
                        uniforms[section] = uniform;
                    }
                }
            }
            //?} else {
            /*for (int section = 0; section < sectionCount; section++) {
                LevelChunkSection levelChunkSection = sections[section];
                if (LevelChunkSection.isEmpty(levelChunkSection)) {
                    continue;
                }

                topSection = section;
            }
            *///?}

            for (int x = 0; x < 16; x++) {
                column:
                for (int z = 0; z < 16; z++) {
                    int pending = initialPending;

                    for (int section = topSection; section >= 0; section--) {
                        LevelChunkSection levelChunkSection = sections[section];
                        //? if >=1.18 {
                        if (levelChunkSection == null || levelChunkSection.hasOnlyAir()) {
                            continue;
                        }

                        BlockState uniform = uniforms[section];
                        if (uniform != null) {
                            /*
                             * The whole section is one state, so it either matches a predicate
                             * everywhere or nowhere. Pass world y + 1 for the top block of the
                             * section so Heightmap#setHeight stores the relative height and notifies hooks.
                             */
                            int uniformHeight = minY + (section << 4) + 16;
                            int remaining = pending;

                            do {
                                int type = Integer.numberOfTrailingZeros(remaining);
                                remaining &= remaining - 1;
                                if (tracked[type].isOpaque().test(uniform)) {
                                    maps[type].lomka$setHeight(x, z, uniformHeight);
                                    pending &= ~(1 << type);
                                }
                            } while (remaining != 0);

                            if (pending == 0) {
                                continue column;
                            }

                            continue;
                        }
                        //?} else {
                        /*if (LevelChunkSection.isEmpty(levelChunkSection)) {
                            continue;
                        }
                        *///?}

                        int baseY = minY + (section << 4);
                        for (int y = 15; y >= 0; y--) {
                            BlockState state = levelChunkSection.getBlockState(x, y, z);
                            // Vanilla tests is(Blocks.AIR) here; no Types predicate matches any
                            // air variant, so skipping all of them visits the same blocks.
                            if (state.isAir()) {
                                continue;
                            }

                            int remaining = pending;
                            do {
                                int type = Integer.numberOfTrailingZeros(remaining);
                                remaining &= remaining - 1;
                                if (tracked[type].isOpaque().test(state)) {
                                    maps[type].lomka$setHeight(x, z, baseY + y + 1);
                                    pending &= ~(1 << type);
                                }
                            } while (remaining != 0);

                            if (pending == 0) {
                                continue column;
                            }
                        }
                    }
                }
            }
        } finally {
            Arrays.fill(maps, 0, count, null);
            if (uniforms != null) {
                Arrays.fill(uniforms, 0, sectionCount, null);
            }
        }
    }

    private IHeightmap[] maps(int size) {
        if (this.maps.length < size) {
            this.maps = new IHeightmap[size];
        }
        return this.maps;
    }

    private Heightmap.Types[] types(int size) {
        if (this.types.length < size) {
            this.types = new Heightmap.Types[size];
        } else {
            Arrays.fill(this.types, null);
        }
        return this.types;
    }

    private BlockState[] uniforms(int size) {
        if (this.uniforms.length < size) {
            this.uniforms = new BlockState[size];
        }
        return this.uniforms;
    }
}
