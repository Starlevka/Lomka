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

package lomka.starl.mixins.thirdparty.datastructium;

import java.util.stream.Stream;
import lomka.starl.common.thirdparty.datastructium.SectionPosIterator;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;

/** Section-iteration idea from DataStructium by ZZZank, based on ModernFix by embeddedt. */
@Mixin(value = SectionPos.class, priority = 999)
public abstract class SectionPosM {

    /**
     * @author ZZZank (DataStructium), embeddedt (ModernFix), Starlev (Lomka port)
     * @reason Streams section block positions via a direct primitive spliterator instead of Cursor3D iterator wrapping.
     */
    @Overwrite
    public Stream<BlockPos> blocksInside() {
        SectionPos section = (SectionPos) (Object) this;
        int baseX = section.minBlockX();
        int baseY = section.minBlockY();
        int baseZ = section.minBlockZ();
        int maxX = section.maxBlockX();
        int maxY = section.maxBlockY();
        int maxZ = section.maxBlockZ();
        if (maxX - baseX != 15
         || maxY - baseY != 15
         || maxZ - baseZ != 15) {
            return BlockPos.betweenClosedStream(baseX, baseY, baseZ, maxX, maxY, maxZ);
        }
        return SectionPosIterator.stream(baseX, baseY, baseZ);
    }
}
