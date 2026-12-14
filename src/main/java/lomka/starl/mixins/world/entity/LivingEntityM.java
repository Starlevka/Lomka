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

package lomka.starl.mixins.world.entity;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;

/**
 * Replaces the {@code Stream} pipeline in {@link LivingEntity#updateSynchronizedMobEffectParticles()}
 * with a direct loop and zero-allocation fast paths for 0 or 1 visible effect.
 */
@Mixin(LivingEntity.class)
public abstract class LivingEntityM extends Entity {

    @Shadow @Final private static EntityDataAccessor<List<ParticleOptions>> DATA_EFFECT_PARTICLES;
    @Shadow @Final private static EntityDataAccessor<Boolean> DATA_EFFECT_AMBIENCE_ID;
    @Shadow @Final private Map<Holder<MobEffect>, MobEffectInstance> activeEffects;

    @Shadow
    private static boolean areAllEffectsAmbient(Collection<MobEffectInstance> effects) {
        throw new AssertionError();
    }

    protected LivingEntityM(EntityType<?> type, Level level) {
        super(type, level);
    }

    /**
     * @author Starlev
     * @reason Eliminates Stream pipeline allocations when updating synchronized mob effect particles.
     */
    @Overwrite
    private void updateSynchronizedMobEffectParticles() {
        Collection<MobEffectInstance> effects = this.activeEffects.values();
        List<ParticleOptions> particles;
        if (effects.isEmpty()) {
            particles = List.of();
        } else {
            ParticleOptions first = null;
            ArrayList<ParticleOptions> list = null;
            for (MobEffectInstance inst : effects) {
                if (inst.isVisible()) {
                    ParticleOptions opt = inst.getParticleOptions();
                    if (first == null) {
                        first = opt;
                    } else {
                        if (list == null) {
                            list = new ArrayList<>(effects.size());
                            list.add(first);
                        }
                        list.add(opt);
                    }
                }
            }
            particles = list != null ? List.copyOf(list) : (first != null ? List.of(first) : List.of());
        }
        this.entityData.set(DATA_EFFECT_PARTICLES, particles);
        this.entityData.set(DATA_EFFECT_AMBIENCE_ID, areAllEffectsAmbient(effects));
    }
}
