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

//? if >=26.3 && neoforge {
/*package lomka.starl.common.render.lighting;

import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

final class BlockLightCompat {

    private BlockLightCompat() {}

    static boolean isEmissive(BlockState state, BlockAndTintGetter level, BlockPos pos) {
        return state.emissiveRendering();
    }

    static boolean isPermeable(BlockState state, BlockAndTintGetter level, BlockPos pos) {
        return state.isLightPermeable();
    }

    static int getLightEmission(BlockState state, BlockAndTintGetter level, BlockPos pos) {
        return state.getLightEmission(level, pos);
    }
}*/
//?} else if >=26.3 {
/*package lomka.starl.common.render.lighting;

import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

final class BlockLightCompat {

    private BlockLightCompat() {}

    static boolean isEmissive(BlockState state, BlockAndTintGetter level, BlockPos pos) {
        return state.emissiveRendering();
    }

    static boolean isPermeable(BlockState state, BlockAndTintGetter level, BlockPos pos) {
        return state.isLightPermeable();
    }

    static int getLightEmission(BlockState state, BlockAndTintGetter level, BlockPos pos) {
        return state.getLightEmission();
    }
}*/
//?} else if >=26.2 && neoforge {
/*package lomka.starl.common.render.lighting;

import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

final class BlockLightCompat {

    private BlockLightCompat() {}

    static boolean isEmissive(BlockState state, BlockAndTintGetter level, BlockPos pos) {
        return state.emissiveRendering();
    }

    static boolean isPermeable(BlockState state, BlockAndTintGetter level, BlockPos pos) {
        return !state.isViewBlocking(level, pos) || state.getLightDampening() == 0;
    }

    static int getLightEmission(BlockState state, BlockAndTintGetter level, BlockPos pos) {
        return state.getLightEmission(level, pos);
    }
}*/
//?} else if >=26.2 {
/*package lomka.starl.common.render.lighting;

import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

final class BlockLightCompat {

    private BlockLightCompat() {}

    static boolean isEmissive(BlockState state, BlockAndTintGetter level, BlockPos pos) {
        return state.emissiveRendering();
    }

    static boolean isPermeable(BlockState state, BlockAndTintGetter level, BlockPos pos) {
        return !state.isViewBlocking(level, pos) || state.getLightDampening() == 0;
    }

    static int getLightEmission(BlockState state, BlockAndTintGetter level, BlockPos pos) {
        return state.getLightEmission();
    }
}*/
//?} else if >=26.1 && neoforge {
/*package lomka.starl.common.render.lighting;

import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

final class BlockLightCompat {

    private BlockLightCompat() {}

    static boolean isEmissive(BlockState state, BlockAndTintGetter level, BlockPos pos) {
        return state.emissiveRendering(level, pos);
    }

    static boolean isPermeable(BlockState state, BlockAndTintGetter level, BlockPos pos) {
        return !state.isViewBlocking(level, pos) || state.getLightDampening() == 0;
    }

    static int getLightEmission(BlockState state, BlockAndTintGetter level, BlockPos pos) {
        return state.getLightEmission(level, pos);
    }
}*/
//?} else if >=26.1 {
/*package lomka.starl.common.render.lighting;

import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

final class BlockLightCompat {

    private BlockLightCompat() {}

    static boolean isEmissive(BlockState state, BlockAndTintGetter level, BlockPos pos) {
        return state.emissiveRendering(level, pos);
    }

    static boolean isPermeable(BlockState state, BlockAndTintGetter level, BlockPos pos) {
        return !state.isViewBlocking(level, pos) || state.getLightDampening() == 0;
    }

    static int getLightEmission(BlockState state, BlockAndTintGetter level, BlockPos pos) {
        return state.getLightEmission();
    }
}*/
//?}
