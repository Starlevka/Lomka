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

package lomka.starl.common.math.traversal;

import java.util.Spliterators.AbstractSpliterator;
import java.util.function.Consumer;
import net.minecraft.world.level.ChunkPos;

/** Spliterator for rectangular ranges of chunk coordinates. */
public final class ChunkPosSpliterator extends AbstractSpliterator<ChunkPos> {

    private final int fromX;
    private final int toX;
    private final int toZ;
    private final int xDiff;
    private final int zDiff;
    private int x;
    private int z;
    private boolean started;
    private boolean done;

    public ChunkPosSpliterator(int fromX, int fromZ, int toX, int toZ) {
        super((long) (Math.abs(fromX - toX) + 1) * (long) (Math.abs(fromZ - toZ) + 1), 64);
        this.fromX = fromX;
        this.toX = toX;
        this.toZ = toZ;
        this.xDiff = fromX < toX ? 1 : -1;
        this.zDiff = fromZ < toZ ? 1 : -1;
        this.x = fromX;
        this.z = fromZ;
    }

    @Override
    public boolean tryAdvance(Consumer<? super ChunkPos> action) {
        if (this.done) {
            return false;
        }
        if (!this.started) {
            this.started = true;
        } else if (this.x == this.toX) {
            if (this.z == this.toZ) {
                this.done = true;
                return false;
            }
            this.x = this.fromX;
            this.z += this.zDiff;
        } else {
            this.x += this.xDiff;
        }
        action.accept(new ChunkPos(this.x, this.z));
        return true;
    }

    @Override
    public void forEachRemaining(Consumer<? super ChunkPos> action) {
        if (this.done) {
            return;
        }
        int curX = this.x;
        int curZ = this.z;
        int fx = this.fromX;
        int tx = this.toX;
        int tz = this.toZ;
        int dx = this.xDiff;
        int dz = this.zDiff;
        if (!this.started) {
            this.started = true;
            action.accept(new ChunkPos(curX, curZ));
        }
        while (curX != tx || curZ != tz) {
            if (curX == tx) {
                curX = fx;
                curZ += dz;
            } else {
                curX += dx;
            }
            action.accept(new ChunkPos(curX, curZ));
        }
        this.x = tx;
        this.z = tz;
        this.done = true;
    }
}
