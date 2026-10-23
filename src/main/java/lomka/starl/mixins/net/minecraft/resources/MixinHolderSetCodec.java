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

package lomka.starl.mixins.net.minecraft.resources;

import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.DynamicOps;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.resources.HolderSetCodec;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

@Mixin(HolderSetCodec.class)
public abstract class MixinHolderSetCodec<E> {

    @Shadow @Final private Codec<Holder<E>> elementCodec;
    
    @Unique private Codec<List<Holder<E>>> lomka$rawListCodec;

    /**
     * @author Starlev
     * @reason Reuses the raw list codec and pre-sizes the direct-holder list without
     *         an injection callback, preserving decode errors and partial results.
     */
    @Overwrite
    private <T> DataResult<Pair<HolderSet<E>, T>> decodeWithoutRegistry(DynamicOps<T> ops, T input) {
        Codec<List<Holder<E>>> codec = this.lomka$rawListCodec;
        if (codec == null) {
            codec = this.elementCodec.listOf();
            this.lomka$rawListCodec = codec;
        }
        return codec.decode(ops, input).flatMap(pair -> {
            List<Holder<E>> decoded = pair.getFirst();
            List<Holder<E>> direct = new ArrayList<>(decoded.size());
            for (Holder<E> holder : decoded) {
                if (!(holder instanceof Holder.Direct<E>)) {
                    /*? if >=1.20 { */
                    return DataResult.error(() -> "Can't decode element " + holder + " without registry");
                    /*?} else { */
                    /*return DataResult.error("Can't decode element " + holder + " without registry");
                    *//*?} */
                }
                direct.add(holder);
            }
            return DataResult.success(Pair.of(HolderSet.direct(direct), pair.getSecond()));
        });
    }
}
