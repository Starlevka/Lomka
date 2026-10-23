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

package lomka.starl.mixins.net.minecraft.locale;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.regex.Pattern;
import net.minecraft.locale.Language;
import net.minecraft.util.GsonHelper;
//? if neoforge {
/*import com.google.gson.JsonParseException;
import com.mojang.serialization.JsonOps;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
*///?}
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;

/** Avoids regex scratch objects for translation strings without format markers. */
@Mixin(Language.class)
public abstract class MixinLanguage {

    @Shadow @Final private static Gson GSON;
    @Shadow @Final private static Pattern UNSUPPORTED_FORMAT_PATTERN;

    /**
     * @author Starlev
     * @reason Skip regex matching for plain translations while retaining JSON conversion,
     *         callback order, stream ownership and the original formatting expression.
     */
    @Overwrite
    //? if neoforge {
    /*public static void loadFromJson(InputStream stream, BiConsumer<String, String> output,
                                    BiConsumer<String, Component> components) {
    *///?} else {
    public static void loadFromJson(InputStream stream, BiConsumer<String, String> output) {
    //?}
        JsonObject entries = GSON.fromJson(new InputStreamReader(stream, StandardCharsets.UTF_8), JsonObject.class);
        for (Map.Entry<String, JsonElement> entry : entries.entrySet()) {
            //? if neoforge {
            /*if (entry.getValue().isJsonArray()
                    //? if >=1.21.11 {
                    || entry.getValue().isJsonObject()
                    //?}
            ) {
                Component component = ComponentSerialization.CODEC.parse(JsonOps.INSTANCE, entry.getValue())
                        .getOrThrow(error -> new JsonParseException("Error parsing translation for " + entry.getKey() + ": " + error));
                output.accept(entry.getKey(), component.getString());
                components.accept(entry.getKey(), component);
                continue;
            }
            *///?}
            Pattern pattern = UNSUPPORTED_FORMAT_PATTERN;
            String text     = GsonHelper.convertToString(entry.getValue(), entry.getKey());
            // A foreign replacement of the formatting expression retains its original behavior.
            if (text.indexOf('%') >= 0 || !pattern.pattern().equals("%(\\d+\\$)?[\\d.]*[df]")
                    || pattern.flags() != 0) {
                text = pattern.matcher(text).replaceAll("%$1s");
            }
            output.accept(entry.getKey(), text);
        }
    }
}
