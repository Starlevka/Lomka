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

//? if >=1.21.6 && <26.2 {
package lomka.starl.common.render.gpu;

import com.mojang.blaze3d.systems.RenderSystem;
import org.lwjgl.opengl.GL11C;
import org.lwjgl.opengl.GL32C;

/**
 * Epoch-based OpenGL fence timeline for {@code MappableRingBuffer} on 1.21.6-26.1.
 *
 * <p>Replaces per-ring {@code GlFence} allocations and per-rotate {@code glFenceSync}/{@code glClientWaitSync}
 * calls with a fixed primitive ring of raw {@code GLsync} handles sealed once per frame after
 * {@code RenderSystem.flipFrame} finishes presenting and rotating end-of-frame uniform buffers.
 */
public final class GlFrameTimeline {

    private static final int RING_SIZE = 8; // power of two, strictly larger than MappableRingBuffer's 3 slots
    private static final int RING_MASK = RING_SIZE - 1;

    private static final long[] SYNC_HANDLES = new long[RING_SIZE];
    private static final long[] SYNC_EPOCHS = new long[RING_SIZE];

    private static long currentEpoch = 1L;
    private static long completedEpoch = 0L;
    private static boolean currentEpochDirty = false;
    private static boolean frameHookActive = false;

    private GlFrameTimeline() {}

    /** Marks that the {@code RenderSystem.flipFrame} end-of-frame hook is installed and active. */
    public static void markFrameHookActive() {
        frameHookActive = true;
    }

    /** Returns whether the end-of-frame hook is active so ring buffers only opt in when frames are sealed. */
    public static boolean isFrameHookActive() {
        return frameHookActive;
    }

    /** Records that at least one OpenGL ring buffer rotated in the current epoch and returns its epoch id. */
    public static long markCurrentEpoch() {
        currentEpochDirty = true;
        return currentEpoch;
    }

    /** Seals the current epoch with a single {@code glFenceSync} if any OpenGL ring buffer rotated this frame. */
    public static void endFrame() {
        if (!currentEpochDirty) {
            return;
        }
        sealCurrentEpoch();
    }

    /** Ensures all GPU commands issued up through {@code epoch} have completed. */
    public static void awaitEpoch(final long epoch) {
        if (epoch <= completedEpoch) {
            return;
        }
        if (epoch == currentEpoch) {
            // Mid-frame wraparound (e.g. a ring buffer rotated all 3 slots before flipFrame).
            sealCurrentEpoch();
        }
        awaitAndRetire(epoch);
    }

    private static void sealCurrentEpoch() {
        RenderSystem.assertOnRenderThread();
        final long epoch = currentEpoch;
        final int slot = (int) (epoch & RING_MASK);

        // Retire any un-waited sync from RING_SIZE epochs ago before reusing its slot so no GLsync leaks.
        final long existing = SYNC_HANDLES[slot];
        if (existing != 0L) {
            awaitAndRetire(SYNC_EPOCHS[slot]);
        }

        final long sync = GL32C.glFenceSync(GL32C.GL_SYNC_GPU_COMMANDS_COMPLETE, 0);
        if (sync != 0L) {
            SYNC_HANDLES[slot] = sync;
            SYNC_EPOCHS[slot] = epoch;
        } else {
            completedEpoch = Math.max(completedEpoch, epoch);
        }
        currentEpoch = epoch + 1L;
        currentEpochDirty = false;
    }

    private static void awaitAndRetire(final long targetEpoch) {
        if (targetEpoch <= completedEpoch) {
            return;
        }
        RenderSystem.assertOnRenderThread();
        final int slot = (int) (targetEpoch & RING_MASK);
        final long sync = SYNC_HANDLES[slot];
        if (sync != 0L && SYNC_EPOCHS[slot] == targetEpoch) {
            int result;
            do {
                result = GL32C.glClientWaitSync(sync, GL32C.GL_SYNC_FLUSH_COMMANDS_BIT, Long.MAX_VALUE);
            } while (result == GL32C.GL_TIMEOUT_EXPIRED);

            if (result == GL32C.GL_WAIT_FAILED) {
                final int err = GL11C.glGetError();
                GL32C.glDeleteSync(sync);
                SYNC_HANDLES[slot] = 0L;
                SYNC_EPOCHS[slot] = 0L;
                throw new IllegalStateException("Failed to complete GPU fence: " + err);
            }
        }

        // OpenGL completes commands in strict FIFO order: once targetEpoch signals,
        // every earlier epoch <= targetEpoch is also complete and can be deleted immediately.
        for (long e = completedEpoch + 1L; e <= targetEpoch; e++) {
            final int s = (int) (e & RING_MASK);
            final long h = SYNC_HANDLES[s];
            if (h != 0L && SYNC_EPOCHS[s] == e) {
                GL32C.glDeleteSync(h);
                SYNC_HANDLES[s] = 0L;
                SYNC_EPOCHS[s] = 0L;
            }
        }
        completedEpoch = targetEpoch;
    }

    /** Deletes all live sync objects; intended for GL context teardown or tests. */
    public static void clear() {
        for (int i = 0; i < RING_SIZE; i++) {
            final long h = SYNC_HANDLES[i];
            if (h != 0L) {
                GL32C.glDeleteSync(h);
                SYNC_HANDLES[i] = 0L;
                SYNC_EPOCHS[i] = 0L;
            }
        }
        completedEpoch = Math.max(completedEpoch, currentEpoch - 1L);
        currentEpochDirty = false;
    }
}
//?}
