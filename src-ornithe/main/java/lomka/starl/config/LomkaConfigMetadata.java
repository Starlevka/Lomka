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

import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Properties;
import java.util.logging.Level;
import java.util.logging.Logger;

/** Bundled menu metadata; no game classes or user settings are loaded here. */
final class LomkaConfigMetadata {
    private static final String RESOURCE = "/assets/lomka/config/menu.properties";
    private static final Properties VALUES = load();

    private LomkaConfigMetadata() {}

    private static Properties load() {
        Properties values = new Properties();
        try (InputStream stream = LomkaConfigMetadata.class.getResourceAsStream(RESOURCE)) {
            if (stream == null) throw new IOException("Missing " + RESOURCE);
            try (InputStreamReader reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
                values.load(reader);
            }
        } catch (IOException | IllegalArgumentException e) {
            Logger.getLogger("Lomka/Config").log(Level.WARNING, "Cannot read menu metadata; using technical labels", e);
            values.clear();
        }
        return values;
    }

    static String name(String key) { return VALUES.getProperty("name." + key, key); }

    static String help(String key) {
        String description = VALUES.getProperty("description." + key);
        return description == null ? key : description + "\n\n" + key;
    }
}
