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

package lomka.starl.mixins.bugfix.region_cache;

import java.io.File;
import java.io.IOException;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.world.chunk.storage.RegionFile;
import net.minecraft.world.chunk.storage.RegionFileCache;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Replaces vanilla's flush-all-at-256 {@code HashMap} in {@link RegionFileCache} with an
 * access-order {@link LinkedHashMap} that evicts only the least recently used region file.
 */
@Mixin(RegionFileCache.class)
public abstract class RegionFileCacheM {

    //$ if >=1.12
    @Shadow @Final @Mutable
    private static Map<File, RegionFile> REGIONS_BY_FILE;
    //$ else
    @Shadow @Final @Mutable
    private static Map<File, RegionFile> regionsByFilename;
    //$ end

    @Shadow
    public static synchronized void clearRegionFileReferences() {
        throw new AssertionError();
    }

    @Inject(method = "<clinit>", at = @At("TAIL"))
    private static void lomka$initLruCache(CallbackInfo ci) {
        //$ if >=1.12
        REGIONS_BY_FILE = new LinkedHashMap<File, RegionFile>(256, 0.75F, true);
        //$ else
        regionsByFilename = new LinkedHashMap<File, RegionFile>(256, 0.75F, true);
        //$ end
    }

    @Redirect(
        method = {
            "createOrLoadRegionFile",
            //$ if >=1.12
            "getRegionFileIfExists",
            //$ end
        },
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/chunk/storage/RegionFileCache;clearRegionFileReferences()V")
    )
    private static void lomka$evictOldestRegionFile() {
        //$ if >=1.12
        Map<File, RegionFile> cache = REGIONS_BY_FILE;
        //$ else
        Map<File, RegionFile> cache = regionsByFilename;
        //$ end
        if (!(cache instanceof LinkedHashMap)) {
            clearRegionFileReferences();
            return;
        }
        Iterator<Map.Entry<File, RegionFile>> it = cache.entrySet().iterator();
        if (!it.hasNext()) {
            return;
        }
        RegionFile eldest = it.next().getValue();
        it.remove();
        if (eldest != null) {
            try {
                eldest.close();
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
    }
}
