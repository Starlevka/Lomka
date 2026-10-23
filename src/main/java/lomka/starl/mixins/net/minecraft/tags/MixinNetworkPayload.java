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

package lomka.starl.mixins.net.minecraft.tags;

import it.unimi.dsi.fastutil.ints.IntIterator;
import it.unimi.dsi.fastutil.ints.IntList;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.tags.TagLoader;
import net.minecraft.tags.TagNetworkSerialization;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(TagNetworkSerialization.NetworkPayload.class)
public abstract class MixinNetworkPayload {
    
    @Shadow @Final private Map<Identifier, IntList> tags;

    /**
     * @author Starlev
     * @reason Resolves IDs through a primitive iterator and pre-sized lists without
     *         an injection callback, retaining registry lookups and immutable results.
     */
    @Overwrite
    public <T> TagLoader.LoadResult<T> resolve(Registry<T> registry) {
        ResourceKey<? extends Registry<T>> registryKey = registry.key();
        Map<TagKey<T>,    List<Holder<T>>> resolved    = new HashMap<>();
        for (Map.Entry<Identifier, IntList> entry : this.tags.entrySet()) {
            TagKey<T> tagKey = TagKey.create(registryKey, entry.getKey());
            IntList ids      = entry.getValue();
            List<Holder<T>> holders = new ArrayList<>(ids.size());
            IntIterator iterator    = ids.iterator();

            while (iterator.hasNext()) {
                Optional<? extends Holder<T>> holder = registry.get(iterator.nextInt());
                if (holder.isPresent()) {
                    holders.add(holder.get());
                }
            }

            resolved.put(tagKey, List.copyOf(holders));
        }

        return new TagLoader.LoadResult<>(registryKey, resolved);
    }
}
