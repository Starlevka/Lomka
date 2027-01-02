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

package lomka.starl.mixins.collections.holder_set;

import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;
import java.util.List;
import java.util.Set;

@Mixin(HolderSet.Direct.class)
public abstract class HolderSetM<T> {

	@Shadow private List<Holder<T>> contents;
	@Shadow private Set <Holder<T>> contentsSet;

	/**
	 * @author Starlev
	 * @reason Linear scan beats Set.copyOf (Set12/SetN allocation and hashing) for direct holder sets of size <= 4.
	 */
	@Overwrite
	public boolean contains(Holder<T> holder) {
		Set<Holder<T>> set = this.contentsSet;
		if (set != null) {
			return set.contains(holder);
		}
		List<Holder<T>> list = this.contents;
		int size = list.size();
		if (size <= 4) {
			for (int i = 0; i < size; i++) {
				Holder<T> item = list.get(i);
				if (item == holder || item.equals(holder)) {
					return true;
				}
			}
			return false;
		}
		set = Set.copyOf(list);
		this.contentsSet = set;
		return set.contains(holder);
	}
}