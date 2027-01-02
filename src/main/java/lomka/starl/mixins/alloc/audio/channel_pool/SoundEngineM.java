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

package lomka.starl.mixins.alloc.audio.channel_pool;

import java.util.List;
import java.util.Queue;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Stream;
import com.mojang.blaze3d.audio.Library;
import lomka.starl.common.audio.EmptyStream;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.resources.sounds.TickableSoundInstance;
import net.minecraft.client.sounds.ChannelAccess;
import net.minecraft.client.sounds.ChannelAccess.ChannelHandle;
import net.minecraft.client.sounds.SoundEngine;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.Slice;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Keeps a small pool of pre-acquired channel handles sized to the active {@link Library} limits. */
@Mixin(SoundEngine.class)
public abstract class SoundEngineM {

    @Unique @Final private static final int LOMKA$MAX_STREAMING_CAP = 3;
    @Unique @Final private static final int LOMKA$MAX_STATIC_CAP = 16;
    @Unique @Final private static final int LOMKA$STREAMING = 1;

    @Shadow @Final private Library library;

    @Unique private volatile Queue<ChannelHandle>[] lomka$pooled;
    @Unique private volatile AtomicInteger[] lomka$acquiring;
    @Unique private volatile AtomicInteger[] lomka$pooledCount;
    @Unique private volatile int[] lomka$caps;

    @Unique
    private void lomka$ensurePools() {
        if (this.lomka$pooled == null) {
            this.lomka$pooled = lomka$queues();
            this.lomka$acquiring = lomka$counters();
            this.lomka$pooledCount = lomka$sizes();
        }
    }

    @Unique
    private int lomka$capFor(int index) {
        int[] caps = this.lomka$caps;
        if (caps == null) {
            int staticMax = 0;
            int streamingMax = 0;
            try {
                //? if >=26.4 {
                /*net.minecraft.client.gui.components.debug.DebugFact fact = new net.minecraft.client.gui.components.debug.DebugFact();
                this.library.getChannelDebugString(fact);
                String debug = fact.result().getString();*/
                //?} else if >=26.1 {
                /*String debug = this.library.getChannelDebugString();*/
                //?} else {
                String debug = this.library.getDebugString();
                //?}
                int firstSlash = debug.indexOf('/');
                int plus = debug.indexOf('+', firstSlash + 1);
                int secondSlash = debug.indexOf('/', plus + 1);
                if (firstSlash >= 0 && plus > firstSlash && secondSlash > plus) {
                    staticMax = lomka$parseIntAfter(debug, firstSlash + 1);
                    streamingMax = lomka$parseIntAfter(debug, secondSlash + 1);
                }
            } catch (RuntimeException ignored) {
                return 0;
            }
            if (staticMax <= 0 && streamingMax <= 0) {
                return 0;
            }
            caps = new int[]{
                Math.min(LOMKA$MAX_STATIC_CAP, staticMax / 2),
                Math.min(LOMKA$MAX_STREAMING_CAP, streamingMax / 2)
            };
            this.lomka$caps = caps;
        }
        return caps[index];
    }

    @Unique
    private static int lomka$parseIntAfter(String text, int start) {
        int i = start;
        int len = text.length();
        while (i < len && text.charAt(i) == ' ') {
            i++;
        }
        int val = 0;
        while (i < len) {
            char c = text.charAt(i);
            if (c < '0' || c > '9') {
                break;
            }
            val = val * 10 + (c - '0');
            i++;
        }
        return val;
    }

    //? if >=1.21.6 {
    @Shadow public abstract SoundEngine.PlayResult play(SoundInstance sound);
    //?} else {
    /*@Shadow public abstract void play(SoundInstance sound);
    *///?}

    // Replace queuedTickableSounds.stream().filter(SoundInstance::canPlaySound).forEach(this::play)
    // with an indexed loop and return EmptyStream.instance() so downstream stream calls never hit null.
    @Redirect(
            //? if >=1.21.6 {
            method = "tickInGameSound",
            //?} else {
            /*method = "tickNonPaused",
            *///?}
            slice = @Slice(
                    from = @At(value = "FIELD", target = "Lnet/minecraft/client/sounds/SoundEngine;queuedTickableSounds:Ljava/util/List;"),
                    to = @At(value = "INVOKE", target = "Ljava/util/List;clear()V")
            ),
            at = @At(value = "INVOKE", target = "Ljava/util/List;stream()Ljava/util/stream/Stream;")
    )
    private Stream<TickableSoundInstance> lomka$drainQueuedTickableSounds(List<TickableSoundInstance> queued) {
        for (int i = 0, size = queued.size(); i < size; i++) {
            TickableSoundInstance sound = queued.get(i);
            if (sound.canPlaySound()) {
                this.play(sound);
            }
        }
        return EmptyStream.instance();
    }

    @Redirect(
            //? if neoforge && >=26.4 {
            /*method = "playWithoutEvent",*/
            //?} else {
            method = "play",
            //?}
            at = @At(value = "INVOKE", target =
            "Lnet/minecraft/client/sounds/ChannelAccess;"
          + "createHandle(Lcom/mojang/blaze3d/audio/Library$Pool;)"
          + "Ljava/util/concurrent/CompletableFuture;"))
    private CompletableFuture<ChannelHandle> lomka$acquireChannelHandle(
            ChannelAccess channelAccess, Library.Pool pool) {
        this.lomka$ensurePools();
        int index = pool == Library.Pool.STREAMING ? LOMKA$STREAMING : 0;
        ChannelHandle pooled = this.lomka$poll(index);

        if (pooled != null) {
            this.lomka$topUp(channelAccess, pool, index);
            return CompletableFuture.completedFuture(pooled);
        }

        // On miss/saturation do not issue a redundant refill before the real acquire.
        CompletableFuture<ChannelHandle> requested = channelAccess.createHandle(pool);
        return requested.thenApply(handle -> handle != null ? handle : this.lomka$poll(index));
    }

    /*
     * Drops the pooled handles: stopAll() has already released every channel they point at, so a
     * leftover entry would hand out a dead handle and silently drop the sound. The in-flight
     * counters and cached pool caps are reset too so device changes recompute real limits.
     */
    @Inject(method = "stopAll", at = @At("TAIL"))
    private void lomka$dropPooledHandles(CallbackInfo ci) {
        this.lomka$caps = null;
        Queue<ChannelHandle>[] pooled = this.lomka$pooled;
        if (pooled == null) {
            return;
        }
        for (Queue<ChannelHandle> queue : pooled) {
            queue.clear();
        }
        for (AtomicInteger acquiring : this.lomka$acquiring) {
            acquiring.set(0);
        }
        for (AtomicInteger size : this.lomka$pooledCount) {
            size.set(0);
        }
    }

    /** Schedules at most one refill while the pool has drained past half its Library-bounded cap. */
    @Unique
    private void lomka$topUp(ChannelAccess channelAccess, Library.Pool pool, int index) {
        int cap = this.lomka$capFor(index);
        if (cap <= 0 || this.lomka$pooledCount[index].get() * 2 >= cap) {
            return;
        }

        AtomicInteger acquiring = this.lomka$acquiring[index];
        if (acquiring.get() < cap) {
            acquiring.incrementAndGet();
            this.lomka$refill(channelAccess, pool, index);
        }
    }

    @Unique
    private ChannelHandle lomka$poll(int index) {
        ChannelHandle handle = this.lomka$pooled[index].poll();
        if (handle != null) {
            this.lomka$pooledCount[index].decrementAndGet();
        }
        return handle;
    }

    @Unique
    private void lomka$refill(ChannelAccess channelAccess, Library.Pool pool, int index) {
        CompletableFuture<ChannelHandle> pending = channelAccess.createHandle(pool);
        pending.whenComplete((handle, error) -> {
            this.lomka$acquiring[index].decrementAndGet();
            if (error == null && handle != null) {
                this.lomka$pooledCount[index].incrementAndGet();
                this.lomka$pooled[index].offer(handle);
            }
        });
    }

    @Unique
    @SuppressWarnings("unchecked")
    private static Queue<ChannelHandle>[] lomka$queues() {
        return new Queue[]{new ConcurrentLinkedQueue<>(), new ConcurrentLinkedQueue<>()};
    }

    /*
     * Built by a helper rather than as an array literal: the legacy Forge pipeline merges @Unique
     * field initialisers into the target initialiser, and an array literal puts an AASTORE opcode
     * in there, which its Mixin version cannot handle.
     */
    @Unique
    private static AtomicInteger[] lomka$counters() {
        return new AtomicInteger[]{new AtomicInteger(), new AtomicInteger()};
    }

    @Unique
    private static AtomicInteger[] lomka$sizes() {
        return new AtomicInteger[]{new AtomicInteger(), new AtomicInteger()};
    }
}
