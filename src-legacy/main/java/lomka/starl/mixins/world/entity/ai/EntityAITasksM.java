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

package lomka.starl.mixins.world.entity.ai;

//$ if >=1.12
import java.util.Set;
import lomka.starl.common.world.entity.ai.FastTaskSet;
import net.minecraft.entity.ai.EntityAITasks;
import net.minecraft.profiler.Profiler;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Replaces executingTaskEntries with an insertion-ordered array-backed set to remove per-tick iterator allocations. */
@Mixin(EntityAITasks.class)
public abstract class EntityAITasksM {

    @Shadow @Final public Set<EntityAITasks.EntityAITaskEntry> taskEntries;
    @Shadow @Final @Mutable private Set<EntityAITasks.EntityAITaskEntry> executingTaskEntries;
    @Shadow @Final private Profiler profiler;
    @Shadow private int tickCount;
    @Shadow private int tickRate;

    @Shadow private boolean canContinue(EntityAITasks.EntityAITaskEntry taskEntry) { throw new AssertionError(); }
    @Shadow private boolean areTasksCompatible(EntityAITasks.EntityAITaskEntry taskEntry1, EntityAITasks.EntityAITaskEntry taskEntry2) { throw new AssertionError(); }
    @Shadow public boolean isControlFlagDisabled(int flag) { throw new AssertionError(); }

    @Unique private FastTaskSet<EntityAITasks.EntityAITaskEntry> lomka$executing;

    @Inject(method = "<init>", at = @At("TAIL"))
    private void lomka$replaceExecutingSet(Profiler profiler, CallbackInfo ci) {
        FastTaskSet<EntityAITasks.EntityAITaskEntry> fast = new FastTaskSet<EntityAITasks.EntityAITaskEntry>();
        this.executingTaskEntries = fast;
        this.lomka$executing = fast;
    }

    /**
     * @author Starlev
     * @reason Scans active AI tasks from the backing array without LinkedHashSet iterators.
     */
    @Overwrite
    public void onUpdateTasks() {
        FastTaskSet<EntityAITasks.EntityAITaskEntry> exec = this.lomka$executing;
        if (exec == null) {
            return;
        }
        this.profiler.startSection("goalSetup");

        if (this.tickCount++ % this.tickRate == 0) {
            for (EntityAITasks.EntityAITaskEntry entry : this.taskEntries) {
                if (entry.using) {
                    if (!this.canUse(entry) || !this.canContinue(entry)) {
                        entry.using = false;
                        entry.action.resetTask();
                        exec.remove(entry);
                    }
                } else if (this.canUse(entry) && entry.action.shouldExecute()) {
                    entry.using = true;
                    entry.action.startExecuting();
                    exec.add(entry);
                }
            }
        } else {
            int i = 0;
            while (i < exec.fastSize()) {
                @SuppressWarnings("unchecked")
                EntityAITasks.EntityAITaskEntry entry = (EntityAITasks.EntityAITaskEntry) exec.backing()[i];
                if (!this.canContinue(entry)) {
                    entry.using = false;
                    entry.action.resetTask();
                    if (i < exec.fastSize() && exec.backing()[i] == entry) {
                        exec.removeAt(i);
                    } else {
                        exec.remove(entry);
                    }
                    continue;
                }
                i++;
            }
        }

        this.profiler.endSection();

        if (exec.fastSize() > 0) {
            this.profiler.startSection("goalTick");
            for (int i = 0; i < exec.fastSize(); i++) {
                @SuppressWarnings("unchecked")
                EntityAITasks.EntityAITaskEntry entry = (EntityAITasks.EntityAITaskEntry) exec.backing()[i];
                entry.action.updateTask();
            }
            this.profiler.endSection();
        }
    }

    /**
     * @author Starlev
     * @reason Scans active AI tasks from the backing array instead of allocating a LinkedHashIterator per non-running task.
     */
    @Overwrite
    private boolean canUse(EntityAITasks.EntityAITaskEntry taskEntry) {
        FastTaskSet<EntityAITasks.EntityAITaskEntry> exec = this.lomka$executing;
        if (exec == null || exec.fastSize() == 0) {
            return true;
        }
        if (this.isControlFlagDisabled(taskEntry.action.getMutexBits())) {
            return false;
        }
        Object[] arr = exec.backing();
        int n = exec.fastSize();
        for (int i = 0; i < n; i++) {
            EntityAITasks.EntityAITaskEntry active = (EntityAITasks.EntityAITaskEntry) arr[i];
            if (active != taskEntry) {
                if (taskEntry.priority >= active.priority) {
                    if (!this.areTasksCompatible(taskEntry, active)) {
                        return false;
                    }
                } else if (!active.action.isInterruptible()) {
                    return false;
                }
            }
        }
        return true;
    }
}
//$ else
import java.util.ArrayList;
import java.util.List;
import net.minecraft.entity.ai.EntityAITasks;
import net.minecraft.profiler.Profiler;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

/** Replaces per-tick List iterators and scratch ArrayList allocations in EntityAITasks.onUpdateTasks(). */
@Mixin(EntityAITasks.class)
public abstract class EntityAITasksM {

    @Shadow public List<EntityAITasks.EntityAITaskEntry> taskEntries;
    @Shadow private List<EntityAITasks.EntityAITaskEntry> executingTaskEntries;
    //$ if >=1.8
    @Shadow @Final private Profiler theProfiler;
    //$ else
    @Shadow @Final private Profiler theProfiler;
    //$ end
    @Shadow private int tickCount;
    @Shadow private int tickRate;

    @Shadow private boolean canContinue(EntityAITasks.EntityAITaskEntry taskEntry) { throw new AssertionError(); }
    @Shadow private boolean areTasksCompatible(EntityAITasks.EntityAITaskEntry taskEntry1, EntityAITasks.EntityAITaskEntry taskEntry2) { throw new AssertionError(); }

    //$ if <1.8
    @Unique private List<EntityAITasks.EntityAITaskEntry> lomka$startingTasks;
    //$ end

    /**
     * @author Starlev
     * @reason Uses indexed ArrayList loops and skips idle scratch ArrayList and profiler getSimpleName() allocations.
     */
    @Overwrite
    public void onUpdateTasks() {
        List<EntityAITasks.EntityAITaskEntry> tasks = this.taskEntries;
        List<EntityAITasks.EntityAITaskEntry> exec = this.executingTaskEntries;
        //$ if >=1.8
        this.theProfiler.startSection("goalSetup");
        if (this.tickCount++ % this.tickRate == 0) {
            for (int i = 0; i < tasks.size(); i++) {
                EntityAITasks.EntityAITaskEntry entry = tasks.get(i);
                if (exec.contains(entry)) {
                    if (this.canUse(entry) && this.canContinue(entry)) {
                        continue;
                    }
                    entry.action.resetTask();
                    exec.remove(entry);
                }
                if (this.canUse(entry) && entry.action.shouldExecute()) {
                    entry.action.startExecuting();
                    exec.add(entry);
                }
            }
        } else {
            int i = 0;
            while (i < exec.size()) {
                EntityAITasks.EntityAITaskEntry entry = exec.get(i);
                if (!this.canContinue(entry)) {
                    entry.action.resetTask();
                    if (i < exec.size() && exec.get(i) == entry) {
                        exec.remove(i);
                    } else {
                        exec.remove(entry);
                    }
                    continue;
                }
                i++;
            }
        }
        this.theProfiler.endSection();
        this.theProfiler.startSection("goalTick");
        for (int i = 0; i < exec.size(); i++) {
            exec.get(i).action.updateTask();
        }
        this.theProfiler.endSection();
        //$ else
        List<EntityAITasks.EntityAITaskEntry> starting = this.lomka$startingTasks;
        if (this.tickCount++ % this.tickRate == 0) {
            for (int i = 0; i < tasks.size(); i++) {
                EntityAITasks.EntityAITaskEntry entry = tasks.get(i);
                if (exec.contains(entry)) {
                    if (this.canUse(entry) && this.canContinue(entry)) {
                        continue;
                    }
                    entry.action.resetTask();
                    exec.remove(entry);
                }
                if (this.canUse(entry) && entry.action.shouldExecute()) {
                    if (starting == null) {
                        starting = new ArrayList<EntityAITasks.EntityAITaskEntry>(4);
                        this.lomka$startingTasks = starting;
                    }
                    starting.add(entry);
                    exec.add(entry);
                }
            }
        } else {
            int i = 0;
            while (i < exec.size()) {
                EntityAITasks.EntityAITaskEntry entry = exec.get(i);
                if (!entry.action.continueExecuting()) {
                    entry.action.resetTask();
                    if (i < exec.size() && exec.get(i) == entry) {
                        exec.remove(i);
                    } else {
                        exec.remove(entry);
                    }
                    continue;
                }
                i++;
            }
        }
        boolean profiling = this.theProfiler.profilingEnabled;
        if (profiling) {
            this.theProfiler.startSection("goalStart");
        }
        if (starting != null && !starting.isEmpty()) {
            for (int i = 0; i < starting.size(); i++) {
                EntityAITasks.EntityAITaskEntry entry = starting.get(i);
                if (profiling) {
                    this.theProfiler.startSection(entry.action.getClass().getSimpleName());
                }
                entry.action.startExecuting();
                if (profiling) {
                    this.theProfiler.endSection();
                }
            }
            starting.clear();
        }
        if (profiling) {
            this.theProfiler.endSection();
            this.theProfiler.startSection("goalTick");
        }
        for (int i = 0; i < exec.size(); i++) {
            exec.get(i).action.updateTask();
        }
        if (profiling) {
            this.theProfiler.endSection();
        }
        //$ end
    }

    /**
     * @author Starlev
     * @reason Uses an indexed ArrayList loop and skips profiler calls when profiling is disabled.
     */
    @Overwrite
    private boolean canUse(EntityAITasks.EntityAITaskEntry taskEntry) {
        //$ if <1.8
        boolean profiling = this.theProfiler.profilingEnabled;
        if (profiling) {
            this.theProfiler.startSection("canUse");
        }
        //$ end
        List<EntityAITasks.EntityAITaskEntry> tasks = this.taskEntries;
        List<EntityAITasks.EntityAITaskEntry> exec = this.executingTaskEntries;
        for (int i = 0; i < tasks.size(); i++) {
            EntityAITasks.EntityAITaskEntry other = tasks.get(i);
            if (other != taskEntry) {
                if (taskEntry.priority >= other.priority) {
                    if (exec.contains(other) && !this.areTasksCompatible(taskEntry, other)) {
                        //$ if <1.8
                        if (profiling) {
                            this.theProfiler.endSection();
                        }
                        //$ end
                        return false;
                    }
                } else if (exec.contains(other) && !other.action.isInterruptible()) {
                    //$ if <1.8
                    if (profiling) {
                        this.theProfiler.endSection();
                    }
                    //$ end
                    return false;
                }
            }
        }
        //$ if <1.8
        if (profiling) {
            this.theProfiler.endSection();
        }
        //$ end
        return true;
    }
}
//$ end
