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

package lomka.starl.mixins.net.minecraft.network.protocol.game;

import java.util.EnumMap;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collector;
import java.util.stream.Collectors;
import net.minecraft.network.protocol.game.ClientboundLevelChunkPacketData;
import net.minecraft.world.level.levelgen.Heightmap;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Uses an enum-keyed snapshot map while retaining the constructor's filter and
 * mapping functions, including its defensive array copies. Lower priority and
 * an optional call site defer to a foreign redirect or constructor replacement.
 */
@Mixin(ClientboundLevelChunkPacketData.class)
public abstract class MixinClientboundLevelChunkPacketData {

    // Only the outgoing chunk constructor collects heightmaps; decoded maps already use EnumMap.
    @Redirect(
        method = "<init>(Lnet/minecraft/world/level/chunk/LevelChunk;)V",
        at = @At(value = "INVOKE", target = "Ljava/util/stream/Collectors;toMap(Ljava/util/function/Function;Ljava/util/function/Function;)Ljava/util/stream/Collector;"),
        require = 0, allow = 1
    )
    private static <T> Collector<T, ?, Map<Heightmap.Types, long[]>> lomka$heightmapCollector(
            Function<? super T, ? extends Heightmap.Types> keyMapper,
            Function<? super T, ? extends long[]>          valueMapper) {
        return Collectors.toMap(keyMapper, valueMapper, (first, second) -> {
            throw new IllegalStateException("Duplicate heightmap type");
        }, () -> new EnumMap<>(Heightmap.Types.class));
    }
}
