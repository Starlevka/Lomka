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
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.stream.Stream;
import com.mojang.blaze3d.audio.Library;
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

/** Keeps a small pool of pre-acquired channel handles so playing a sound no longer blocks on the sound executor. */
@Mixin(SoundEngine.class)
public abstract class SoundEngineM {

    /** Vanilla derives its channel pool limits from the device source count, and the streaming pool never exceeds {@code clamp(sqrt(sources), 2, 8)} sources. */
    @Unique @Final private static final int LOMKA$STREAMING_CAP = 3;
    @Unique @Final private static final int LOMKA$STATIC_CAP = 16;
    @Unique @Final private static final int LOMKA$STREAMING = 1;

    @Unique private Queue<ChannelHandle>[] lomka$pooled;
    @Unique private AtomicInteger[] lomka$acquiring;
    @Unique private AtomicInteger[] lomka$pooledCount;

    @Unique
    private void lomka$ensurePools() {
        if (this.lomka$pooled == null) {
            this.lomka$pooled = lomka$queues();
            this.lomka$acquiring = lomka$counters();
            this.lomka$pooledCount = lomka$sizes();
        }
    }

    //? if >=1.21.6 {
    @Shadow public abstract SoundEngine.PlayResult play(SoundInstance sound);
    //?} else {
    /*@Shadow public abstract void play(SoundInstance sound);
    *///?}

    // Replace queuedTickableSounds.stream().filter(SoundInstance::canPlaySound).forEach(this::play)
    // with a direct indexed loop to avoid per-tick Stream pipeline allocations even when empty.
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
        return null;
    }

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
            at = @At(value = "INVOKE", target = "Ljava/util/stream/Stream;filter(Ljava/util/function/Predicate;)Ljava/util/stream/Stream;")
    )
    private Stream<TickableSoundInstance> lomka$skipQueuedFilter(Stream<TickableSoundInstance> stream, Predicate<? super TickableSoundInstance> predicate) {
        return null;
    }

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
            at = @At(value = "INVOKE", target = "Ljava/util/stream/Stream;forEach(Ljava/util/function/Consumer;)V")
    )
    private void lomka$skipQueuedForEach(Stream<TickableSoundInstance> stream, Consumer<? super TickableSoundInstance> action) {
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

        /*
         * Replenish on hits too: refilling only on misses leaves the next burst waiting for the
         * executor again. A hit avoids that wait while the executor can replenish the pool
         * faster than playback drains it. Idle pooled handles still occupy device sources and
         * participate in scheduleTick's state queries. At source saturation, unsuccessful
         * refill requests add executor work before the ordinary acquisition, so this policy
         * does not guarantee lower latency than vanilla in that regime.
         */
        this.lomka$topUp(channelAccess, pool, index);

        if (pooled != null) {
            return CompletableFuture.completedFuture(pooled);
        }

        CompletableFuture<ChannelHandle> requested = channelAccess.createHandle(pool);

        return requested.thenApply(handle -> handle != null ? handle : this.lomka$poll(index));
    }

    /*
     * Drops the pooled handles: stopAll() has already released every channel they point at, so a
     * leftover entry would hand out a dead handle and silently drop the sound. The in-flight
     * counters are reset too, because stopAll() shuts the executor down - and with it every
     * pending acquisition - before the channels are released, so their continuations never run.
     */
    @Inject(method = "stopAll", at = @At("TAIL"))
    private void lomka$dropPooledHandles(CallbackInfo ci) {
        if (this.lomka$pooled == null) {
            return;
        }
        for (Queue<ChannelHandle> queue : this.lomka$pooled) {
            queue.clear();
        }

        for (AtomicInteger acquiring : this.lomka$acquiring) {
            acquiring.set(0);
        }

        for (AtomicInteger size : this.lomka$pooledCount) {
            size.set(0);
        }
    }

    /** Schedules at most one acquisition while the pool has drained past half its cap, and never while {@code cap}. */
    @Unique
    private void lomka$topUp(ChannelAccess channelAccess, Library.Pool pool, int index) {
        int cap = index == LOMKA$STREAMING ? LOMKA$STREAMING_CAP : LOMKA$STATIC_CAP;

        if (this.lomka$pooledCount[index].get() * 2 >= cap) {
            return;
        }

        if (this.lomka$acquiring[index].get() < cap) {
            this.lomka$acquiring[index].incrementAndGet();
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
        @SuppressWarnings("unchecked")
        CompletableFuture<ChannelHandle> pending = channelAccess.createHandle(pool);

        pending.thenAccept(handle -> {
            this.lomka$acquiring[index].decrementAndGet();

            if (handle != null) {
                this.lomka$pooled[index].offer(handle);
                this.lomka$pooledCount[index].incrementAndGet();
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
