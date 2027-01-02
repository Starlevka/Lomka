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

package lomka.starl.mixins.hashcode.holder_set;

import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

@Mixin(HolderSet.Direct.class)
public abstract class HolderSetM<T> {

	@Shadow private List<Holder<T>> contents;
	@Unique private int lomka$cachedHash;

	/**
	 * @author Starlev
	 * @reason Lazily caches contents.hashCode() (using 1 as the sentinel for 0) to avoid rehashing on every lookup.
	 */
	@Overwrite
	public int hashCode() {
		int h = this.lomka$cachedHash;
		if (h == 0) {
			h = this.contents.hashCode();
			if (h == 0) {
				h = 1;
			}
			this.lomka$cachedHash = h;
		}
		return h;
	}
}
