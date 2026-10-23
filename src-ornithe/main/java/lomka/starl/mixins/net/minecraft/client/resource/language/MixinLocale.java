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

package lomka.starl.mixins.net.minecraft.client.resource.language;

import com.google.common.base.Splitter;
import com.google.common.collect.Iterables;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.regex.Pattern;
import net.minecraft.client.resource.language.Locale;
import org.apache.commons.io.IOUtils;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;

/** Avoids regex scratch objects for plain translations without retaining a cache. */
@Mixin(Locale.class)
public abstract class MixinLocale {
    @Shadow @Final private static Splitter SPLITTER;
    @Shadow @Final private static Pattern ILLEGAL_CHARACTERS_PATTERN;
    @Shadow private Map<String, String> translations;

    /**
     * @author Starlev
     * @reason Skip regex matching for plain translations while preserving line parsing,
     *         duplicate replacement and the caller's ownership of the input stream.
     */
    @Overwrite
    private void loadFrom(InputStream stream) throws IOException {
        for (String line : IOUtils.readLines(stream, StandardCharsets.UTF_8)) {
            if (line.isEmpty() || line.charAt(0) == '#') continue;
            String[] parts = Iterables.toArray(SPLITTER.split(line), String.class);
            if (parts == null || parts.length != 2) continue;
            String key = parts[0];
            Pattern formatting = ILLEGAL_CHARACTERS_PATTERN;
            String text = parts[1];
            if (text.indexOf('%') >= 0 || !formatting.pattern().equals("%(\\d+\\$)?[\\d\\.]*[df]")
                    || formatting.flags() != 0) {
                text = formatting.matcher(text).replaceAll("%$1s");
            }
            this.translations.put(key, text);
        }
    }
}
