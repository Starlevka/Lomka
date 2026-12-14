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

package lomka.starl.mixins.math.fast_world;

import net.minecraft.core.Cursor3D;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(Cursor3D.class)
public abstract class Cursor3DM {

	@Shadow private int index;
	@Shadow private int end;
	@Shadow private int x;
	@Shadow private int y;
	@Shadow private int z;
	@Shadow private int width;
	@Shadow private int height;

	/**
	 * @author Starlev
	 * @reason Replaces two integer divisions (and two modulos) per voxel in vanilla's index decode with incremental counter stepping.
	 */
	@Overwrite
	public boolean advance() {
		if (this.index == this.end) {
			return false;
		}
		if (this.index > 0) {
			this.x++;
			if (this.x == this.width) {
				this.x = 0;
				this.y++;
				if (this.y == this.height) {
					this.y = 0;
					this.z++;
				}
			}
		}
		this.index++;
		return true;
	}
}