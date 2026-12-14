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

//? if >=26.1 {
/*package lomka.starl.common.render.lighting;

import java.util.Arrays;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.core.BlockPos;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.state.BlockState;

public final class BlockLightCache {

    public static final int GRID_SIZE = 20;
    public static final int STRIDE_X = 1;
    public static final int STRIDE_Z = GRID_SIZE;
    public static final int STRIDE_Y = GRID_SIZE * GRID_SIZE;
    private static final int TOTAL_CELLS = GRID_SIZE * GRID_SIZE * GRID_SIZE;

    private static final int FLAG_STATE = 1;
    private static final int FLAG_BRIGHTNESS = 2;
    private static final int FLAG_LIGHT = 4;
    private static final int FLAG_SHADE = 8;
    private static final int FLAG_PERMEABLE = 16;
    private static final int FLAG_SOLID = 32;

    private final int[] cellGen = new int[TOTAL_CELLS];
    private final byte[] flags = new byte[TOTAL_CELLS];
    private final BlockState[] states = new BlockState[TOTAL_CELLS];
    private final int[] packedBrightness = new int[TOTAL_CELLS];
    private final int[] lightCoords = new int[TOTAL_CELLS];
    private final float[] shades = new float[TOTAL_CELLS];
    private final boolean[] permeable = new boolean[TOTAL_CELLS];
    private final boolean[] solidRender = new boolean[TOTAL_CELLS];
    private final BlockPos.MutableBlockPos scratch = new BlockPos.MutableBlockPos();

    private boolean enabled;
    private boolean originSet;
    private int originX;
    private int originY;
    private int originZ;
    private int generation = 1;
    private BlockAndTintGetter lastLevel;

    public void enable() {
        this.enabled = true;
        this.originSet = false;
        this.lastLevel = null;
        this.bumpGeneration();
    }

    public void disable() {
        this.enabled = false;
        this.originSet = false;
        this.lastLevel = null;
        this.bumpGeneration();
    }

    private void bumpGeneration() {
        int next = ++this.generation;
        if (next == 0) {
            Arrays.fill(this.cellGen, 0);
            this.generation = 1;
        }
    }

    private void ensureLevel(BlockAndTintGetter level) {
        if (this.lastLevel != level) {
            this.lastLevel = level;
            this.originSet = false;
            this.bumpGeneration();
        }
    }

    public int tryGetCenterIndex(BlockAndTintGetter level, int cx, int cy, int cz) {
        if (!this.enabled) {
            return -1;
        }
        this.ensureLevel(level);
        if (!this.originSet) {
            this.originX = cx & ~15;
            this.originY = cy & ~15;
            this.originZ = cz & ~15;
            this.originSet = true;
        }
        int rx = cx - this.originX;
        int ry = cy - this.originY;
        int rz = cz - this.originZ;
        if ((rx | ry | rz) < 0 || rx >= 16 || ry >= 16 || rz >= 16) {
            return -1;
        }
        return (ry + 2) * STRIDE_Y + (rz + 2) * STRIDE_Z + (rx + 2);
    }

    public void seedCenterState(int idx, BlockState state) {
        int gen = this.generation;
        if (this.cellGen[idx] != gen) {
            this.cellGen[idx] = gen;
            this.flags[idx] = FLAG_STATE;
            this.states[idx] = state;
        } else if ((this.flags[idx] & FLAG_STATE) == 0) {
            this.flags[idx] |= FLAG_STATE;
            this.states[idx] = state;
        }
    }

    private BlockState getStateByIndex(BlockAndTintGetter level, int idx, int x, int y, int z) {
        int gen = this.generation;
        if (this.cellGen[idx] != gen) {
            this.cellGen[idx] = gen;
            BlockState state = level.getBlockState(this.scratch.set(x, y, z));
            this.states[idx] = state;
            this.flags[idx] = FLAG_STATE;
            return state;
        }
        if ((this.flags[idx] & FLAG_STATE) != 0) {
            return this.states[idx];
        }
        BlockState state = level.getBlockState(this.scratch.set(x, y, z));
        this.states[idx] = state;
        this.flags[idx] |= FLAG_STATE;
        return state;
    }

    private int getPackedBrightnessByIndex(BlockAndTintGetter level, int idx, int x, int y, int z) {
        int gen = this.generation;
        if (this.cellGen[idx] == gen && (this.flags[idx] & FLAG_BRIGHTNESS) != 0) {
            return this.packedBrightness[idx];
        }
        if (this.cellGen[idx] != gen) {
            this.cellGen[idx] = gen;
            this.flags[idx] = 0;
        }
        BlockPos pos = this.scratch.set(x, y, z);
        int sky = level.getBrightness(LightLayer.SKY, pos);
        int block = level.getBrightness(LightLayer.BLOCK, pos);
        int packed = LightCoordsUtil.pack(block, sky);
        this.packedBrightness[idx] = packed;
        this.flags[idx] |= FLAG_BRIGHTNESS;
        return packed;
    }

    public int getLightCoordsByIndex(BlockAndTintGetter level, int idx, int x, int y, int z) {
        int gen = this.generation;
        if (this.cellGen[idx] == gen && (this.flags[idx] & FLAG_LIGHT) != 0) {
            return this.lightCoords[idx];
        }
        BlockState state = this.getStateByIndex(level, idx, x, y, z);
        int coords;
        BlockPos pos = this.scratch.set(x, y, z);
        if (BlockLightCompat.isEmissive(state, level, pos)) {
            coords = LightCoordsUtil.FULL_BRIGHT;
        } else {
            int packed = this.getPackedBrightnessByIndex(level, idx, x, y, z);
            int emit = BlockLightCompat.getLightEmission(state, level, pos);
            coords = LightCoordsUtil.block(packed) < emit ? LightCoordsUtil.withBlock(packed, emit) : packed;
        }
        this.lightCoords[idx] = coords;
        this.flags[idx] |= FLAG_LIGHT;
        return coords;
    }

    public float getShadeByIndex(BlockAndTintGetter level, int idx, int x, int y, int z) {
        int gen = this.generation;
        if (this.cellGen[idx] == gen && (this.flags[idx] & FLAG_SHADE) != 0) {
            return this.shades[idx];
        }
        BlockState state = this.getStateByIndex(level, idx, x, y, z);
        float shade = state.getShadeBrightness(level, this.scratch.set(x, y, z));
        this.shades[idx] = shade;
        this.flags[idx] |= FLAG_SHADE;
        return shade;
    }

    public boolean isPermeableByIndex(BlockAndTintGetter level, int idx, int x, int y, int z) {
        int gen = this.generation;
        if (this.cellGen[idx] == gen && (this.flags[idx] & FLAG_PERMEABLE) != 0) {
            return this.permeable[idx];
        }
        BlockState state = this.getStateByIndex(level, idx, x, y, z);
        boolean result = BlockLightCompat.isPermeable(state, level, this.scratch.set(x, y, z));
        this.permeable[idx] = result;
        this.flags[idx] |= FLAG_PERMEABLE;
        return result;
    }

    public boolean isSolidRenderByIndex(BlockAndTintGetter level, int idx, int x, int y, int z) {
        int gen = this.generation;
        if (this.cellGen[idx] == gen && (this.flags[idx] & FLAG_SOLID) != 0) {
            return this.solidRender[idx];
        }
        BlockState state = this.getStateByIndex(level, idx, x, y, z);
        boolean solid = state.isSolidRender();
        this.solidRender[idx] = solid;
        this.flags[idx] |= FLAG_SOLID;
        return solid;
    }

    public int getLightCoords(BlockState state, BlockAndTintGetter level, BlockPos pos) {
        if (BlockLightCompat.isEmissive(state, level, pos)) {
            return LightCoordsUtil.FULL_BRIGHT;
        }
        int packed;
        if (this.enabled) {
            this.ensureLevel(level);
            int x = pos.getX();
            int y = pos.getY();
            int z = pos.getZ();
            if (!this.originSet) {
                this.originX = x & ~15;
                this.originY = y & ~15;
                this.originZ = z & ~15;
                this.originSet = true;
            }
            int rx = x - this.originX + 2;
            int ry = y - this.originY + 2;
            int rz = z - this.originZ + 2;
            if ((rx | ry | rz) >= 0 && rx < GRID_SIZE && ry < GRID_SIZE && rz < GRID_SIZE) {
                int idx = ry * STRIDE_Y + rz * STRIDE_Z + rx;
                int gen = this.generation;
                if (this.cellGen[idx] == gen && (this.flags[idx] & FLAG_BRIGHTNESS) != 0) {
                    packed = this.packedBrightness[idx];
                } else {
                    if (this.cellGen[idx] != gen) {
                        this.cellGen[idx] = gen;
                        this.flags[idx] = 0;
                    }
                    int sky = level.getBrightness(LightLayer.SKY, pos);
                    int block = level.getBrightness(LightLayer.BLOCK, pos);
                    packed = LightCoordsUtil.pack(block, sky);
                    this.packedBrightness[idx] = packed;
                    this.flags[idx] |= FLAG_BRIGHTNESS;
                }
            } else {
                packed = LightCoordsUtil.pack(level.getBrightness(LightLayer.BLOCK, pos), level.getBrightness(LightLayer.SKY, pos));
            }
        } else {
            packed = LightCoordsUtil.pack(level.getBrightness(LightLayer.BLOCK, pos), level.getBrightness(LightLayer.SKY, pos));
        }
        int emit = BlockLightCompat.getLightEmission(state, level, pos);
        return LightCoordsUtil.block(packed) < emit ? LightCoordsUtil.withBlock(packed, emit) : packed;
    }

    public float getShadeBrightness(BlockState state, BlockAndTintGetter level, BlockPos pos) {
        if (!this.enabled) {
            return state.getShadeBrightness(level, pos);
        }
        this.ensureLevel(level);
        int x = pos.getX();
        int y = pos.getY();
        int z = pos.getZ();
        if (!this.originSet) {
            this.originX = x & ~15;
            this.originY = y & ~15;
            this.originZ = z & ~15;
            this.originSet = true;
        }
        int rx = x - this.originX + 2;
        int ry = y - this.originY + 2;
        int rz = z - this.originZ + 2;
        if ((rx | ry | rz) >= 0 && rx < GRID_SIZE && ry < GRID_SIZE && rz < GRID_SIZE) {
            int idx = ry * STRIDE_Y + rz * STRIDE_Z + rx;
            int gen = this.generation;
            if (this.cellGen[idx] == gen && (this.flags[idx] & FLAG_SHADE) != 0) {
                return this.shades[idx];
            }
            if (this.cellGen[idx] != gen) {
                this.cellGen[idx] = gen;
                this.flags[idx] = 0;
            }
            float shade = state.getShadeBrightness(level, pos);
            this.shades[idx] = shade;
            this.flags[idx] |= FLAG_SHADE;
            return shade;
        }
        return state.getShadeBrightness(level, pos);
    }
}*/
//?}
