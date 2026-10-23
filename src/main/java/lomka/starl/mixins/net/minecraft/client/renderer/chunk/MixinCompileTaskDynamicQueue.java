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

package lomka.starl.mixins.net.minecraft.client.renderer.chunk;

import java.util.List;
//? if >=26.2 {
/*import net.minecraft.client.renderer.chunk.SectionRenderDispatcher.RenderSection.SectionTask;*/
//?} else {
import net.minecraft.client.renderer.chunk.SectionRenderDispatcher.RenderSection.CompileTask;
//?}
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;

/**
 * @author Starlev
 * Selects the nearest live task while compacting cancelled entries in one indexed pass.
 * The surviving list keeps its original order, including equal-distance ties. Distances
 * are evaluated against the current camera on every poll. The vanilla quota transitions,
 * including the reset on an empty queue, are preserved.
 */
//? if >=26.2 {
/*@Mixin(targets = "net.minecraft.client.renderer.chunk.SectionTaskDynamicQueue")*/
//?} else {
@Mixin(targets = "net.minecraft.client.renderer.chunk.CompileTaskDynamicQueue")
//?}
@SuppressWarnings({"rawtypes", "unchecked"})
public abstract class MixinCompileTaskDynamicQueue {

    @Shadow @Final private static int MAX_RECOMPILE_QUOTA;
    @Shadow @Final @SuppressWarnings("rawtypes") private List tasks;

    @Shadow private int recompileQuota;

    /**
     * @author Starlev
     * @reason Picks the nearest live task in one indexed pass over the queue and compacts
     *         the cancelled entries out of the same pass, so a poll neither allocates an
     *         iterator nor shifts the tail of the list once per cancelled task. The
     *         surviving tasks keep their insertion order, the earliest task wins a distance
     *         tie and the recompile quota follows the vanilla transitions.
     */
    //? if >=26.2 {
    /*@Overwrite
    public synchronized SectionTask poll(Vec3 cameraPos) {
    *///? } else {
    @Overwrite
    public synchronized CompileTask poll(Vec3 cameraPos) {
    //?}
        List tasks = this.tasks;

        int size  = tasks.size();
        int write = 0;
        int bestInitialIndex   = -1;
        int bestRecompileIndex = -1;

        double bestInitialDistance   = Double.MAX_VALUE;
        double bestRecompileDistance = Double.MAX_VALUE;

        for (int read = 0; read < size; read++) {
            //? if >=26.2 {
            /*SectionTask task = (SectionTask) tasks.get(read);*/
            //?} else {
            CompileTask task = (CompileTask) tasks.get(read);
            //?}
            if (task.isCancelled.get()) {
                continue;
            }

            if (write != read) {
                tasks.set(write, task);
            }

            //? if <1.21.6 {
            /*double distance = task.getOrigin().distToCenterSqr(cameraPos);*/
            //?} else {
            double distance = task.getRenderOrigin().distToCenterSqr(cameraPos);
            //?}
            if (task.isRecompile()) {
                if (distance < bestRecompileDistance) {
                    bestRecompileDistance = distance;
                    bestRecompileIndex    = write;
                }
            } else if (distance < bestInitialDistance) {
                bestInitialDistance = distance;
                bestInitialIndex    = write;
            }
            write++;
        }

        for (int i = size - 1; i >= write; i--) {
            tasks.remove(i);
        }

        int chosen;
        if (bestRecompileIndex >= 0 && (bestInitialIndex < 0
                || this.recompileQuota > 0 && bestRecompileDistance < bestInitialDistance)) {
            this.recompileQuota--;
            chosen = bestRecompileIndex;
        } else {
            this.recompileQuota = MAX_RECOMPILE_QUOTA;
            chosen = bestInitialIndex;
        }

        //? if >=26.2 {
        /*return chosen >= 0 ? (SectionTask) tasks.remove(chosen) : null;*/
        //?} else {
        return chosen >= 0 ? (CompileTask) tasks.remove(chosen) : null;
        //?}
    }
}
