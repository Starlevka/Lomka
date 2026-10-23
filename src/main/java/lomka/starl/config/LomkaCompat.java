//? if >=1.21.4 {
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

package lomka.starl.config;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.spongepowered.asm.mixin.MixinEnvironment;

/**
 * Compatibility arbitration between Lomka's patches and other mods' mixins.
 *
 * <p>Some of our patches are {@code @Overwrite}s, and an overwrite replaces the target
 * method node outright. A foreign injector anchored to an instruction <em>inside</em>
 * that method - a MixinExtras {@code @WrapOperation} on a call site, for example -
 * loses its anchor and cannot be applied. Mixin then fails the other mod's mixin, and
 * with {@code "required": true} in that mod's config this is a boot crash rather than
 * a warning.
 *
 * <p>There is no API to switch another mod's mixin off: a mixin plugin governs only
 * the config that declares it. The only lever a mod has is to step aside itself, so
 * this class decides - per patch - whether a competitor that owns the same anchor is
 * present, and the plugin then skips our patch for that launch.
 *
 * <p>Detection is deliberately two-sided, and either signal is enough:
 * <ul>
 *   <li>the competitor's mixin class file is visible on the classpath. This is the
 *       precise signal, because a competitor usually ships one jar per Minecraft
 *       version and only carries the mixin that version needs.</li>
 *   <li>the competitor's mixin config is registered in this Mixin environment. This
 *       is the fallback for the case where the classpath probe cannot see the other
 *       jar, which is a loader-dependent property.</li>
 * </ul>
 * A false positive costs one micro-optimisation for as long as that competitor is
 * installed; a false negative costs a boot crash. The asymmetry decides the direction:
 * when in doubt, step aside.
 *
 * <p>This class must stay free of Minecraft imports - the plugin runs long before any
 * game class exists.
 *
 * <p>It exists on 1.21.4 and above only, because every patch it arbitrates lives
 * there: the model pose overwrite is 1.21.4+, the dynamic uniform storage
 * overwrite is 1.21.6+ and the framebuffer cache is 26.2+. Older versions ship no
 * competing anchor, so there is nothing to step aside for and neither the table
 * nor the plugin's deferral check is compiled into them.
 */
public final class LomkaCompat {

    private LomkaCompat() {
    }

    /**
     * One competitor patch that owns the same anchor as one of ours.
     *
     * <p>{@code classHint} is the resource path of the competitor's mixin class file,
     * {@code configHint} an optional substring of the competitor's mixin config name
     * used as a fallback when the classpath probe comes up empty.
     */
    private static final class Rule {

        private final String patch;
        private final String competitor;
        private final String classHint;
        private final String configHint;

        private Rule(String patch, String competitor, String classHint, String configHint) {
            this.patch = patch;
            this.competitor = competitor;
            this.classHint = classHint;
            this.configHint = configHint;
        }

        private boolean competitorPresent() {
            if (classVisible(this.classHint)) return true;
            return this.configHint != null && configRegistered(this.configHint);
        }
    }

    /**
     * The arbitration table.
     *
     * <p>Every entry names a patch of ours that overwrites a method another mod also
     * patches, and the competitor mixin whose anchor that overwrite would destroy.
     * A patch that does not overwrite the contested method needs no entry: a foreign
     * injection into a method we only read from is harmless.
     *
     * <p>Do not add a competitor that merely re-implements the same optimisation. If
     * the foreign patch owns the method we overwrite, the foreign body is the one that
     * wins the tie anyway, and stepping aside only loses our work.
     */
    private static final Rule[] RULES = {
        // Polydium wraps List.iterator() inside Model#resetPose. Our overwrite of that
        // method has no iterator call left to wrap, so the anchor is gone.
        new Rule("net.minecraft.client.model.MixinModel",
                "Polydium MixinModelPoseReset",
                "org/polyfrost/polydium/mixin/client/perf/MixinModelPoseReset.class",
                "polydium"),
        // Polydium wraps the GpuBuffer.slice / GpuBufferSlice.map calls inside
        // DynamicUniformStorage#writeUniform. Our overwrite moved both into a private
        // helper, so the anchors are gone.
        new Rule("net.minecraft.client.renderer.MixinDynamicUniformStorage",
                "Polydium MixinDynamicGpuDataPersistentWrite",
                "org/polyfrost/polydium/mixin/client/perf/vulkan/MixinDynamicGpuDataPersistentWrite.class",
                "polydium"),
        // ZakoOpt injects at the RETURN of FrameBufferCache#getFbo. A method level
        // anchor survives our overwrite when we are applied first, and is lost when
        // ZakoOpt is applied first - so the outcome depends on mod load order.
        new Rule("com.mojang.renderpearl.backend.opengl.MixinFrameBufferCache",
                "ZakoOpt FrameBufferCacheMixin",
                "zako/opt/mixin/gl/FrameBufferCacheMixin.class",
                null)
    };

    /**
     * The competitor that owns this patch's anchor, or {@code null} when there is none
     * and our patch may be applied.
     *
     * <p>Called once per patch per target class while the mixin configs are prepared,
     * which is before anything is applied, so the answer is independent of the order
     * in which the mods are loaded.
     *
     * @param patch our mixin name, relative to {@code lomka.starl.mixins}
     * @return the competitor's name, or {@code null}
     */
    public static String deferTo(String patch) {
        if (patch == null) return null;

        for (int i = 0; i < RULES.length; i++) {
            Rule rule = RULES[i];
            if (rule.patch.equals(patch) && rule.competitorPresent()) return rule.competitor;
        }

        return null;
    }

    /** Whether a resource is visible to any of the classloaders that can see this mod. */
    private static boolean classVisible(String resource) {
        if (resource == null) return false;

        ClassLoader[] loaders = candidateLoaders();
        for (int i = 0; i < loaders.length; i++) {
            if (loaders[i] != null && loaders[i].getResource(resource) != null) return true;
        }

        return false;
    }

    /**
     * The classloaders that may be able to see another mod's jar: the one that loaded
     * this class, the thread's context classloader, and the system classloader. Which
     * of them can reach a foreign jar is a loader detail - Fabric routes everything
     * through the launch knot, NeoForge through the game module layer - and no single
     * one of them is guaranteed on every loader.
     */
    private static ClassLoader[] candidateLoaders() {
        List<ClassLoader> found = new ArrayList<ClassLoader>(3);

        addLoader(found, LomkaCompat.class.getClassLoader());

        try {
            addLoader(found, Thread.currentThread().getContextClassLoader());
        } catch (Throwable ignored) {
            // A restricted thread may refuse the context classloader.
        }

        try {
            addLoader(found, ClassLoader.getSystemClassLoader());
        } catch (Throwable ignored) {
            // A security manager may refuse the system classloader.
        }

        return found.toArray(new ClassLoader[found.size()]);
    }

    private static void addLoader(List<ClassLoader> found, ClassLoader loader) {
        if (loader != null && !found.contains(loader)) found.add(loader);
    }

    /** Whether a mixin config whose name contains the hint is registered in this environment. */
    private static boolean configRegistered(String hint) {
        String needle = hint.toLowerCase(Locale.ROOT);

        if (matches(currentConfigNames(), needle)) return true;
        return matches(defaultConfigNames(), needle);
    }

    @SuppressWarnings("deprecation")
    private static List<String> currentConfigNames() {
        try {
            MixinEnvironment environment = MixinEnvironment.getCurrentEnvironment();
            return environment == null ? null : environment.getMixinConfigs();
        } catch (Throwable ignored) {
            // The accessor is deprecated and a newer Mixin may have dropped it. The
            // classpath probe is the primary signal, so this only costs precision.
            return null;
        }
    }

    @SuppressWarnings("deprecation")
    private static List<String> defaultConfigNames() {
        try {
            MixinEnvironment environment = MixinEnvironment.getDefaultEnvironment();
            return environment == null ? null : environment.getMixinConfigs();
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static boolean matches(List<String> names, String needle) {
        if (names == null) return false;

        for (int i = 0; i < names.size(); i++) {
            String name = names.get(i);
            if (name != null && name.toLowerCase(Locale.ROOT).contains(needle)) return true;
        }

        return false;
    }
}
//? }
