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

package lomka.starl.mixins.net.minecraft.server.packs.resources;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
//? if <26.3 {
import java.util.function.Predicate;
//?}
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.FallbackResourceManager;
//? if >=26.3 {
/*import net.minecraft.server.packs.resources.ResourceManager;
*///?}
import net.minecraft.server.packs.resources.MultiPackResourceManager;
import net.minecraft.server.packs.resources.Resource;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(MultiPackResourceManager.class)
public abstract class MixinMultiPackResourceManager {

    @Shadow @Final private Map<String, FallbackResourceManager> namespacedManagers;
    //? if >=1.20 {
    @Shadow private static void checkTrailingDirectoryPath(String path) {}
    //?}

    /**
     * @author Starlev
     * @reason Bypass redundant TreeMap copying when one namespace manager exists or only one manager yields results.
     */
    @Overwrite
    //? if >=26.3 {
    /*public Map<Identifier, Resource> listResources(String path, ResourceManager.Selector filter) {*/
    //?} else {
    public Map<Identifier, Resource> listResources(String path, Predicate<Identifier> filter) {
    //?}
        //? if >=1.20 {
        checkTrailingDirectoryPath(path);
        //?}
        Collection<FallbackResourceManager> managers = this.namespacedManagers.values();
        int size = managers.size();
        if (size == 0) {
            return new TreeMap<>();
        }
        if (size == 1) {
            return managers.iterator().next().listResources(path, filter);
        }
        Map<Identifier, Resource> firstNonEmpty = null;
        TreeMap<Identifier, Resource> combined = null;
        for (FallbackResourceManager manager : managers) {
            Map<Identifier, Resource> resources = manager.listResources(path, filter);
            if (resources.isEmpty()) {
                continue;
            }
            if (firstNonEmpty == null) {
                firstNonEmpty = resources;
            } else {
                if (combined == null) {
                    combined = new TreeMap<>(firstNonEmpty);
                }
                combined.putAll(resources);
            }
        }
        if (combined != null) {
            return combined;
        }
        return firstNonEmpty != null ? firstNonEmpty : new TreeMap<>();
    }

    /**
     * @author Starlev
     * @reason Bypass redundant TreeMap copying when one namespace manager exists or only one manager yields results.
     */
    @Overwrite
    //? if >=26.3 {
    /*public Map<Identifier, List<Resource>> listResourceStacks(String path, ResourceManager.Selector filter) {*/
    //?} else {
    public Map<Identifier, List<Resource>> listResourceStacks(String path, Predicate<Identifier> filter) {
    //?}
        //? if >=1.20 {
        checkTrailingDirectoryPath(path);
        //?}
        Collection<FallbackResourceManager> managers = this.namespacedManagers.values();
        int size = managers.size();
        if (size == 0) {
            return new TreeMap<>();
        }
        if (size == 1) {
            return managers.iterator().next().listResourceStacks(path, filter);
        }
        Map<Identifier, List<Resource>> firstNonEmpty = null;
        TreeMap<Identifier, List<Resource>> combined = null;
        for (FallbackResourceManager manager : managers) {
            Map<Identifier, List<Resource>> stacks = manager.listResourceStacks(path, filter);
            if (stacks.isEmpty()) {
                continue;
            }
            if (firstNonEmpty == null) {
                firstNonEmpty = stacks;
            } else {
                if (combined == null) {
                    combined = new TreeMap<>(firstNonEmpty);
                }
                combined.putAll(stacks);
            }
        }
        if (combined != null) {
            return combined;
        }
        return firstNonEmpty != null ? firstNonEmpty : new TreeMap<>();
    }
}
