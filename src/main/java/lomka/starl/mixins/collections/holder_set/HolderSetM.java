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
	 * @reason Avoids materialising a Set.copyOf for tiny direct holder sets, which is the common shape.
	 */
	@Overwrite
	public boolean contains(Holder<T> holder) {
		int size = this.contents.size();
		if (size <= 2) {
			for (int i = 0; i < size; i++) {
				if (holder.equals(this.contents.get(i))) {
					return true;
				}
			}
			return false;
		}
		if (this.contentsSet == null) {
			this.contentsSet = Set.copyOf(this.contents);
		}
		return this.contentsSet.contains(holder);
	}
}