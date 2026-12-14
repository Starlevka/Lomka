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

package lomka.starl.mixins.render.textures.metadata;

import java.util.List;
import java.util.Optional;
import java.util.RandomAccess;
import net.minecraft.client.renderer.texture.SpriteContents;
import net.minecraft.server.packs.metadata.MetadataSectionType;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(SpriteContents.class)
public abstract class SpriteContentsM {

    @Shadow @Final private List<MetadataSectionType.WithValue<?>> additionalMetadata;

    /**
     * @author Starlev
     * @reason Scans metadata lists by index without iterator or Optional allocations.
     */
    @SuppressWarnings("unchecked")
    @Overwrite
    public <T> Optional<T> getAdditionalMetadata(MetadataSectionType<T> type) {
        List<MetadataSectionType.WithValue<?>> list = this.additionalMetadata;
        int size = list.size();
        if (size == 0) {
            return Optional.empty();
        }
        if (list instanceof RandomAccess) {
            for (int i = 0; i < size; i++) {
                MetadataSectionType.WithValue<?> entry = list.get(i);
                if (entry.type() == type) {
                    return Optional.of((T) entry.value());
                }
            }
        } else {
            for (MetadataSectionType.WithValue<?> entry : list) {
                if (entry.type() == type) {
                    return Optional.of((T) entry.value());
                }
            }
        }
        return Optional.empty();
    }
}
