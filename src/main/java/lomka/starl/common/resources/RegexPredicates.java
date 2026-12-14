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

//? if >=1.19 {
package lomka.starl.common.resources;

import java.util.function.Predicate;
import java.util.regex.Pattern;

/** Conservative string equivalents of the JDK's regex search predicate. */
public final class RegexPredicates {

    private static final Class<?> REGEX_PREDICATE_CLASS = Pattern.compile("").asPredicate().getClass();

    private RegexPredicates() {}

    public static Predicate<String> specialize(Pattern pattern, Predicate<String> original) {
        // Leave custom predicate implementations and all flagged patterns intact.
        if (pattern.flags() != 0 || original.getClass() != REGEX_PREDICATE_CLASS) {
            return original;
        }

        String raw = pattern.pattern();
        boolean start = raw.startsWith("^");
        if (start) {
            raw = raw.substring(1);
        }
        if (raw.endsWith(".*")) {
            raw = raw.substring(0, raw.length() - 2);
        }

        StringBuilder literal = new StringBuilder();
        for (int i = 0; i < raw.length(); i++) {
            char c = raw.charAt(i);
            if (c == '\\') {
                if (++i == raw.length()) {
                    return original;
                }
                c = raw.charAt(i);
                if ("./-_:".indexOf(c) < 0) {
                    return original;
                }
            } else if ("^$.[](){}*+?|".indexOf(c) >= 0) {
                return original;
            }
            literal.append(c);
        }

        String text = literal.toString();
        return start ? s -> s.startsWith(text) : s -> s.contains(text);
    }
}
//?}
