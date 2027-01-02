//$ if >=1.8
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
import net.minecraft.entity.ai.goal.Goal;
import net.minecraft.entity.ai.goal.GoalSelector;
import net.minecraft.util.profiler.Profiler;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Replaces activeGoals with an insertion-ordered array-backed set to remove per-tick iterator allocations. */
@Mixin(GoalSelector.class)
public abstract class GoalSelectorM {

    @Shadow @Final private Set<Object> goals;
    @Shadow @Final @Mutable private Set<Object> activeGoals;
    @Shadow @Final private Profiler profiler;
    @Shadow private int ticks;
    @Shadow private int constantThree;

    @Shadow public boolean isControlFlagDisabled(int flag) { throw new AssertionError(); }

    @Unique private FastTaskSet<Object> lomka$active;

    @Inject(method = "<init>", at = @At("TAIL"))
    private void lomka$replaceActiveSet(Profiler profiler, CallbackInfo ci) {
        FastTaskSet<Object> fast = new FastTaskSet<Object>();
        this.activeGoals = fast;
        this.lomka$active = fast;
    }

    @Unique
    private boolean lomka$canUse(Object rawEntry) {
        FastTaskSet<Object> exec = this.lomka$active;
        if (exec == null || exec.fastSize() == 0) {
            return true;
        }
        GoalSelectorEntryA entry = (GoalSelectorEntryA) rawEntry;
        Goal goal = entry.lomka$goal();
        int controls = goal.getControls();
        if (this.isControlFlagDisabled(controls)) {
            return false;
        }
        int priority = entry.lomka$priority();
        Object[] arr = exec.backing();
        int n = exec.fastSize();
        for (int i = 0; i < n; i++) {
            Object rawActive = arr[i];
            if (rawActive != rawEntry) {
                GoalSelectorEntryA active = (GoalSelectorEntryA) rawActive;
                if (priority >= active.lomka$priority()) {
                    if ((controls & active.lomka$goal().getControls()) != 0) {
                        return false;
                    }
                } else if (!active.lomka$goal().canStop()) {
                    return false;
                }
            }
        }
        return true;
    }

    /**
     * @author Starlev
     * @reason Scans active AI goals from the backing array without LinkedHashSet iterators.
     */
    @Overwrite
    public void tick() {
        FastTaskSet<Object> exec = this.lomka$active;
        if (exec == null) {
            return;
        }
        this.profiler.push("goalSetup");

        if (this.ticks++ % this.constantThree == 0) {
            for (Object raw : this.goals) {
                GoalSelectorEntryA entry = (GoalSelectorEntryA) raw;
                Goal goal = entry.lomka$goal();
                if (entry.lomka$isRunning()) {
                    if (!this.lomka$canUse(raw) || !goal.shouldContinue()) {
                        entry.lomka$setRunning(false);
                        goal.stop();
                        exec.remove(raw);
                    }
                } else if (this.lomka$canUse(raw) && goal.canStart()) {
                    entry.lomka$setRunning(true);
                    goal.start();
                    exec.add(raw);
                }
            }
        } else {
            int i = 0;
            while (i < exec.fastSize()) {
                Object raw = exec.backing()[i];
                GoalSelectorEntryA entry = (GoalSelectorEntryA) raw;
                Goal goal = entry.lomka$goal();
                if (!goal.shouldContinue()) {
                    entry.lomka$setRunning(false);
                    goal.stop();
                    if (i < exec.fastSize() && exec.backing()[i] == raw) {
                        exec.removeAt(i);
                    } else {
                        exec.remove(raw);
                    }
                    continue;
                }
                i++;
            }
        }

        this.profiler.pop();

        if (exec.fastSize() > 0) {
            this.profiler.push("goalTick");
            for (int i = 0; i < exec.fastSize(); i++) {
                ((GoalSelectorEntryA) exec.backing()[i]).lomka$goal().tick();
            }
            this.profiler.pop();
        }
    }
}
//$ else
import java.util.List;
import net.minecraft.entity.ai.goal.Goal;
import net.minecraft.entity.ai.goal.GoalSelector;
import net.minecraft.util.profiler.Profiler;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

/** Replaces per-tick List iterators in GoalSelector.tick() with indexed loops. */
@Mixin(GoalSelector.class)
public abstract class GoalSelectorM {

    @Shadow private List<Object> goals;
    @Shadow private List<Object> activeGoals;
    @Shadow @Final private Profiler profiler;
    @Shadow private int ticks;
    @Shadow private int constantThree;

    @Unique
    private boolean lomka$canUse(Object rawEntry) {
        GoalSelectorEntryA entry = (GoalSelectorEntryA) rawEntry;
        int priority = entry.lomka$priority();
        int controls = entry.lomka$goal().getControls();
        List<Object> tasks = this.goals;
        List<Object> exec = this.activeGoals;
        for (int i = 0; i < tasks.size(); i++) {
            Object rawOther = tasks.get(i);
            if (rawOther != rawEntry) {
                GoalSelectorEntryA other = (GoalSelectorEntryA) rawOther;
                if (priority >= other.lomka$priority()) {
                    if (exec.contains(rawOther) && (controls & other.lomka$goal().getControls()) != 0) {
                        return false;
                    }
                } else if (exec.contains(rawOther) && !other.lomka$goal().canStop()) {
                    return false;
                }
            }
        }
        return true;
    }

    /**
     * @author Starlev
     * @reason Replaces per-tick ArrayList iterators in GoalSelector.tick() with indexed loops.
     */
    @Overwrite
    public void tick() {
        List<Object> tasks = this.goals;
        List<Object> exec = this.activeGoals;
        this.profiler.push("goalSetup");

        if (this.ticks++ % this.constantThree == 0) {
            for (int i = 0; i < tasks.size(); i++) {
                Object raw = tasks.get(i);
                GoalSelectorEntryA entry = (GoalSelectorEntryA) raw;
                Goal goal = entry.lomka$goal();
                if (exec.contains(raw)) {
                    if (this.lomka$canUse(raw) && goal.shouldContinue()) {
                        continue;
                    }
                    goal.stop();
                    exec.remove(raw);
                }
                if (this.lomka$canUse(raw) && goal.canStart()) {
                    goal.start();
                    exec.add(raw);
                }
            }
        } else {
            int i = 0;
            while (i < exec.size()) {
                Object raw = exec.get(i);
                Goal goal = ((GoalSelectorEntryA) raw).lomka$goal();
                if (!goal.shouldContinue()) {
                    goal.stop();
                    if (i < exec.size() && exec.get(i) == raw) {
                        exec.remove(i);
                    } else {
                        exec.remove(raw);
                    }
                    continue;
                }
                i++;
            }
        }

        this.profiler.pop();
        this.profiler.push("goalTick");
        for (int i = 0; i < exec.size(); i++) {
            ((GoalSelectorEntryA) exec.get(i)).lomka$goal().tick();
        }
        this.profiler.pop();
    }
}
//$ end
//$ end
