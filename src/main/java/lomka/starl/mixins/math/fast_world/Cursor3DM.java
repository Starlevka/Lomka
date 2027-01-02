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
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Cursor3D.class)
public abstract class Cursor3DM {

	@Shadow private int index;
	@Shadow private int end;
	@Shadow private int x;
	@Shadow private int y;
	@Shadow private int z;
	@Shadow private int width;
	@Shadow private int height;
	@Shadow private int depth;

	@Unique private int lomka$maxX;
	@Unique private int lomka$maxY;
	@Unique private int lomka$maxZ;
	@Unique private int lomka$edgeYZ;

	@Inject(method = "<init>", at = @At("TAIL"))
	private void lomka$initFastCursor(int originX, int originY, int originZ, int endX, int endY, int endZ, CallbackInfo ci) {
		this.lomka$maxX = this.width - 1;
		this.lomka$maxY = this.height - 1;
		this.lomka$maxZ = this.depth - 1;
		this.x = -1;
		this.lomka$edgeYZ = 2;
	}

	/**
	 * @author Starlev
	 * @reason Replaces two integer divisions (and modulos) and the first-step branch with incremental stepping and cached Y/Z boundary count.
	 */
	@Overwrite
	public boolean advance() {
		if (this.index == this.end) {
			return false;
		}
		int nx = this.x + 1;
		if (nx == this.width) {
			nx = 0;
			int ny = this.y + 1;
			if (ny == this.height) {
				ny = 0;
				this.z++;
			}
			this.y = ny;
			this.lomka$edgeYZ = ((ny == 0 || ny == this.lomka$maxY) ? 1 : 0)
					+ ((this.z == 0 || this.z == this.lomka$maxZ) ? 1 : 0);
		}
		this.x = nx;
		this.index++;
		return true;
	}

	/**
	 * @author Starlev
	 * @reason Reuses Y/Z boundary count maintained by {@code advance()} and cached max bounds instead of re-checking all three axes every voxel.
	 */
	@Overwrite
	public int getNextType() {
		return this.lomka$edgeYZ + ((this.x == 0 || this.x == this.lomka$maxX) ? 1 : 0);
	}
}