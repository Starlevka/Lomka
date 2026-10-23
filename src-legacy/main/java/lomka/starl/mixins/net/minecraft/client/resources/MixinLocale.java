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

package lomka.starl.mixins.net.minecraft.client.resources;

import com.google.common.base.Splitter;
import com.google.common.collect.Iterables;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.regex.Pattern;
import net.minecraft.client.resources.Locale;
//$ if >=1.8
import net.minecraftforge.fml.common.FMLCommonHandler;
//$ end
import org.apache.commons.io.IOUtils;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;

/** Avoids regex scratch objects for plain translations without retaining a cache. */
@Mixin(Locale.class)
public abstract class MixinLocale {
    //$ if >=1.12
    @Shadow @Final private static Splitter SPLITTER;
    @Shadow @Final private static Pattern PATTERN;
    //$ else
    @Shadow @Final private static Splitter splitter;
    //$ if >=1.8
    @Shadow @Final private static Pattern pattern;
    //$ else
    @Shadow @Final private static Pattern field_135031_c;
    //$ end
    //$ end
    //$ if >=1.8
    @Shadow private Map<String, String> properties;
    //$ else
    @Shadow private Map<String, String> field_135032_a;
    //$ end

    /**
     * @author Starlev
     * @reason Skip regex matching for plain translations while preserving line parsing,
     *         duplicate replacement, stream ownership and Forge's language hook.
     */
    @Overwrite
    private void loadLocaleData(InputStream stream) throws IOException {
        //$ if >=1.8
        stream = FMLCommonHandler.instance().loadLanguage(this.properties, stream);
        if (stream == null) return;
        //$ end
        for (String line : IOUtils.readLines(stream, StandardCharsets.UTF_8)) {
            if (line.isEmpty() || line.charAt(0) == '#') continue;
            //$ if >=1.12
            String[] parts = Iterables.toArray(SPLITTER.split(line), String.class);
            //$ else
            String[] parts = Iterables.toArray(splitter.split(line), String.class);
            //$ end
            if (parts == null || parts.length != 2) continue;
            String key = parts[0];
            //$ if >=1.12
            Pattern formatting = PATTERN;
            //$ else
            //$ if >=1.8
            Pattern formatting = pattern;
            //$ else
            Pattern formatting = field_135031_c;
            //$ end
            //$ end
            String text = parts[1];
            if (text.indexOf('%') >= 0 || !formatting.pattern().equals("%(\\d+\\$)?[\\d\\.]*[df]")
                    || formatting.flags() != 0) {
                text = formatting.matcher(text).replaceAll("%$1s");
            }
            //$ if >=1.8
            this.properties.put(key, text);
            //$ else
            this.field_135032_a.put(key, text);
            //$ end
        }
    }
}
