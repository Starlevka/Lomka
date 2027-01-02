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

import net.minecraft.entity.ai.goal.Goal;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Accessor for package-private GoalSelector$Entry fields in Feather mappings. */
@Mixin(targets = "net.minecraft.entity.ai.goal.GoalSelector$Entry")
public interface GoalSelectorEntryA {

    @Accessor("goal") Goal lomka$goal();
    @Accessor("priority") int lomka$priority();
    //$ if >=1.12
    @Accessor("running") boolean lomka$isRunning();
    @Accessor("running") void lomka$setRunning(boolean running);
    //$ end
}
//$ end
