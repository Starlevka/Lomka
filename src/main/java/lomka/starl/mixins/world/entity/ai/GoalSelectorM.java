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

import java.util.EnumSet;
import java.util.Map;
import java.util.Set;
/*? if <1.21.4 { */
/*import java.util.function.Supplier;
*//*?} */
/*? if >=1.21.4 { */
import net.minecraft.util.profiling.Profiler;
/*?} */
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.GoalSelector;
import net.minecraft.world.entity.ai.goal.WrappedGoal;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Replaces per-tick {@code EnumSet} and {@code EnumMap.entrySet().removeIf} iterators in
 * {@link GoalSelector#tick()} with direct flag-indexed array checks.
 */
@Mixin(GoalSelector.class)
public abstract class GoalSelectorM {

    @Unique
    private static final Goal.Flag[] LOMKA$FLAGS = Goal.Flag.values();

    @Shadow @Final private static WrappedGoal NO_GOAL;
    @Shadow @Final private Map<Goal.Flag, WrappedGoal> lockedFlags;
    @Shadow @Final private Set<WrappedGoal> availableGoals;
    @Shadow @Final private EnumSet<Goal.Flag> disabledFlags;
    /*? if <1.21.4 { */
    /*@Shadow @Final private Supplier<ProfilerFiller> profiler;
    *//*?} */

    @Shadow public abstract void tickRunningGoals(boolean forceTickAll);

    @Unique private WrappedGoal[] lomka$locked;

    @Inject(method = "<init>", at = @At("TAIL"))
    private void lomka$initLockedArray(CallbackInfo ci) {
        this.lomka$locked = new WrappedGoal[LOMKA$FLAGS.length];
    }

    /**
     * @author Starlev
     * @reason Avoids EnumSet and EnumMap.entrySet().removeIf() iterator allocations on every mob tick.
     */
    @Overwrite
    public void tick() {
        /*? if >=1.21.4 { */
        ProfilerFiller profiler = Profiler.get();
        /*?} else { */
        /*ProfilerFiller profiler = this.profiler.get();
        *//*?} */

        profiler.push("goalCleanup");
        EnumSet<Goal.Flag> disabled = this.disabledFlags;
        for (WrappedGoal goal : this.availableGoals) {
            if (goal.isRunning() && (lomka$hasAnyFlag(goal.getFlags(), disabled) || !goal.canContinueToUse())) {
                goal.stop();
            }
        }

        WrappedGoal[] locked = this.lomka$locked;
        for (int i = 0; i < LOMKA$FLAGS.length; i++) {
            WrappedGoal cur = locked[i];
            if (cur != null && !cur.isRunning()) {
                locked[i] = null;
                this.lockedFlags.remove(LOMKA$FLAGS[i]);
            }
        }
        profiler.pop();

        profiler.push("goalUpdate");
        for (WrappedGoal goal : this.availableGoals) {
            if (goal.isRunning()) {
                continue;
            }
            EnumSet<Goal.Flag> flags = goal.getFlags();
            if (lomka$hasAnyFlag(flags, disabled) || !lomka$canReplaceAll(goal, flags, locked) || !goal.canUse()) {
                continue;
            }
            if (!flags.isEmpty()) {
                for (int i = 0; i < LOMKA$FLAGS.length; i++) {
                    Goal.Flag flag = LOMKA$FLAGS[i];
                    if (flags.contains(flag)) {
                        WrappedGoal prev = locked[i];
                        if (prev != null) {
                            prev.stop();
                        } else {
                            NO_GOAL.stop();
                        }
                        locked[i] = goal;
                        this.lockedFlags.put(flag, goal);
                    }
                }
            }
            goal.start();
        }
        profiler.pop();

        this.tickRunningGoals(true);
    }

    @Unique
    private static boolean lomka$hasAnyFlag(EnumSet<Goal.Flag> goalFlags, EnumSet<Goal.Flag> disabled) {
        if (goalFlags.isEmpty() || disabled.isEmpty()) {
            return false;
        }
        for (int i = 0; i < LOMKA$FLAGS.length; i++) {
            Goal.Flag flag = LOMKA$FLAGS[i];
            if (goalFlags.contains(flag) && disabled.contains(flag)) {
                return true;
            }
        }
        return false;
    }

    @Unique
    private static boolean lomka$canReplaceAll(WrappedGoal candidate, EnumSet<Goal.Flag> goalFlags, WrappedGoal[] locked) {
        if (goalFlags.isEmpty()) {
            return true;
        }
        for (int i = 0; i < LOMKA$FLAGS.length; i++) {
            if (goalFlags.contains(LOMKA$FLAGS[i])) {
                WrappedGoal cur = locked[i];
                if (cur == null) {
                    cur = NO_GOAL;
                }
                if (!cur.canBeReplacedBy(candidate)) {
                    return false;
                }
            }
        }
        return true;
    }
}
