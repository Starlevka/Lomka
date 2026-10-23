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

package lomka.starl.mixins.net.minecraft.core;

import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;

import java.util.List;
import java.util.Set;

@Mixin(HolderSet.Direct.class)
public abstract class MixinDirect<T> {

	@Shadow private List<Holder<T>> contents;
	@Shadow private Set <Holder<T>> contentsSet;

	/**
	 * @author Starlev
	 * @reason Avoids materialising a Set.copyOf for tiny direct holder sets, which is the
	 * 		   common shape: HolderSet.direct(singleHolder) is what Ingredient.of(ItemLike),
	 * 		   Repairable and Equippable#setAllowedEntities all build, so most instances of
	 * 		   this class in a running game hold exactly one holder. Sets past the threshold
	 * 		   fall through to the lazy Set cache unchanged.
	 *
	 * 		   The threshold is not arbitrary and is not "where the scan gets slow" - a
	 * 		   linear scan gets monotonically slower and the Set lookup stays flat, so
	 * 		   there is a real crossover. It sits lower than this constant. See the
	 * 		   HolderSetDirectBench section in scripts/bench/README.md for the measured
	 * 		   curve, the reproducibility check and the fixture caveats; the figures are
	 * 		   deliberately not repeated here.
	 *
	 * 		   Two things that measurement settled, and that are worth knowing before
	 * 		   anyone reworks this:
	 * 		   - Past the threshold this runs vanilla's own body verbatim, so the larger-set
	 * 		     side cannot lose; it is only ever a question of the linear scan versus the
	 * 		     cached set lookup on small sets.
	 * 		   - The win on small sets is on hits. On misses the scan has to walk the whole
	 * 		     list while the set pays one hash, so a hit-poor caller loses. Whether that
	 * 		     matters depends on the caller's hit rate, which is not knowable from here.
	 */
	@Overwrite
	public boolean contains(Holder<T> holder) {
		if (this.contents.size() <= 8) {
			return this.contents.contains(holder);
		}
		if (this.contentsSet == null) {
			this.contentsSet = Set.copyOf(this.contents);
		}
		return this.contentsSet.contains(holder);
	}
}