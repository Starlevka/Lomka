//$ if >=1.8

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

package lomka.starl.mixins.render.lighting.block_tint;

//$ if >=1.12
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.biome.Biome;
//$ else
import net.minecraft.util.BlockPos;
import net.minecraft.world.biome.BiomeGenBase;
//$ end
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.biome.BiomeColorHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Unique;

/**
 * Replaces vanilla's 3x3 biome color averaging iterator chain with direct coordinate stepping over a
 * single stack-local {@link BlockPos.MutableBlockPos}.
 */
@Mixin(BiomeColorHelper.class)
public abstract class BiomeColorHelperM {

    @Unique
    private static int lomka$averageColor(IBlockAccess blockAccess, BlockPos pos, int channel) {
        final int cx = pos.getX();
        final int cy = pos.getY();
        final int cz = pos.getZ();
        final BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        int red = 0;
        int green = 0;
        int blue = 0;

        for (int dz = -1; dz <= 1; dz++) {
            for (int dx = -1; dx <= 1; dx++) {
//$ if >=1.12
                cursor.setPos(cx + dx, cy, cz + dz);
                Biome biome = blockAccess.getBiome(cursor);
                int color = channel == 0
                    ? biome.getGrassColorAtPos(cursor)
                    : (channel == 1 ? biome.getFoliageColorAtPos(cursor) : biome.getWaterColor());
//$ else
                cursor.set(cx + dx, cy, cz + dz);
                BiomeGenBase biome = blockAccess.getBiomeGenForCoords(cursor);
                int color = channel == 0
                    ? biome.getGrassColorAtPos(cursor)
                    : (channel == 1 ? biome.getFoliageColorAtPos(cursor) : biome.getWaterColorMultiplier());
//$ end
                red += (color & 0xFF0000) >> 16;
                green += (color & 0xFF00) >> 8;
                blue += color & 0xFF;
            }
        }

        return (red / 9 & 0xFF) << 16 | (green / 9 & 0xFF) << 8 | (blue / 9 & 0xFF);
    }

    /**
     * @author Starlev
     * @reason Avoids allocating corner {@link BlockPos} bounds and box iterators on every 3x3 grass tint query.
     */
    @Overwrite
    public static int getGrassColorAtPos(IBlockAccess blockAccess, BlockPos pos) {
        return lomka$averageColor(blockAccess, pos, 0);
    }

    /**
     * @author Starlev
     * @reason Avoids allocating corner {@link BlockPos} bounds and box iterators on every 3x3 foliage tint query.
     */
    @Overwrite
    public static int getFoliageColorAtPos(IBlockAccess blockAccess, BlockPos pos) {
        return lomka$averageColor(blockAccess, pos, 1);
    }

    /**
     * @author Starlev
     * @reason Avoids allocating corner {@link BlockPos} bounds and box iterators on every 3x3 water tint query.
     */
    @Overwrite
    public static int getWaterColorAtPos(IBlockAccess blockAccess, BlockPos pos) {
        return lomka$averageColor(blockAccess, pos, 2);
    }
}
//$ end
