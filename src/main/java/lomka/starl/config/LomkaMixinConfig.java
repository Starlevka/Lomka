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

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Properties;
import java.util.Set;

/** Minecraft-free configuration model shared by the early plugin and the client editor. */
public final class LomkaMixinConfig {
    private static final String PREFIX = "lomka.starl.mixins.";
    private static final Path FILE = Paths.get("config", "lomka-mixins.properties");

    /** Features disabled by default unless explicitly enabled by the user. */
    private static final Set<String> DEFAULT_OFF = Collections.emptySet();

    public static String nameKey(String key) {
        return "lomka.config.mixin." + featureKey(key) + ".name";
    }

    public static String tooltipKey(String key) {
        return "lomka.config.mixin." + featureKey(key) + ".description";
    }

    private final Properties pending = new Properties();
    private final Properties startup = new Properties();
    private final Properties opened = new Properties();
    private final List<String> available;

    public LomkaMixinConfig() throws IOException {
        available = LomkaMixinPlugin.lomka$packagedMixins();
        if (Files.exists(FILE)) {
            try (Reader reader = Files.newBufferedReader(FILE, StandardCharsets.UTF_8)) {
                try { pending.load(reader); }
                catch (IllegalArgumentException e) { throw new IOException("Invalid Lomka properties file", e); }
            }
        }
        startup.putAll(LomkaMixinPlugin.startupOptions());
        opened.putAll(pending);
    }

    static String canonical(String name) {
        return name.startsWith(PREFIX) ? name.substring(PREFIX.length()) : name;
    }

    /** Returns the feature-folder key for either a mixin class name or an already-resolved feature key. */
    static String featureKey(String name) {
        String canon = canonical(name);
        int dot = canon.lastIndexOf('.');
        if (dot > 0 && dot + 1 < canon.length() && Character.isUpperCase(canon.charAt(dot + 1))) {
            return canon.substring(0, dot);
        }
        return canon;
    }

    private static boolean isTrue(String value) {
        return "true".equalsIgnoreCase(value) || "1".equals(value);
    }

    private static String lookupDirect(Properties properties, String key) {
        String value = properties.getProperty(PREFIX + key);
        if (value == null) value = properties.getProperty(key);
        return value;
    }

    /** Resolves whether a mixin or feature is enabled, respecting defaults. */
    public static boolean isEnabled(String name, Properties properties) {
        String canon = canonical(name);
        String feature = featureKey(canon);

        String explicit = lookupDirect(properties, canon);
        if (explicit == null && !canon.equals(feature)) {
            explicit = lookupDirect(properties, feature);
        }
        if (explicit != null) {
            return isTrue(explicit);
        }

        return !DEFAULT_OFF.contains(feature);
    }

    /** Lists user-visible feature keys in packaged mixin order (one entry per feature folder). */
    public List<String> entries(String query) {
        List<String> entries = new ArrayList<>();
        Set<String> seen = new LinkedHashSet<>();
        String search = query.toLowerCase(Locale.ROOT);
        for (String mixin : available) {
            String feature = featureKey(mixin);
            if (!seen.add(feature)) continue;
            if (feature.toLowerCase(Locale.ROOT).contains(search)) entries.add(feature);
        }
        return entries;
    }

    public String lockReason(String key) {
        for (String member : members(key)) {
            if (LomkaMixinPlugin.isFailed(member)) {
                String target = LomkaMixinPlugin.targetClass(member);
                Set<String> owners = LomkaMixinPlugin.conflictOwners(member);
                if (!owners.isEmpty()) {
                    return String.join(", ", owners);
                }
                return target != null ? target : member;
            }
        }
        return null;
    }

    public boolean locked(String key) {
        return lockReason(key) != null;
    }

    public String warningReason(String key) {
        if (locked(key)) return null;
        Set<String> owners = new LinkedHashSet<>();
        for (String member : members(key)) {
            owners.addAll(LomkaMixinPlugin.conflictOwners(member));
        }
        return owners.isEmpty() ? null : String.join(", ", owners);
    }

    public boolean enabled(String key) {
        return isEnabled(key, pending);
    }

    public boolean changed() {
        for (String feature : entries("")) {
            if (isEnabled(feature, pending) != isEnabled(feature, startup)) return true;
        }
        return false;
    }

    public List<String> members(String key) {
        String feature = featureKey(key);
        List<String> result = new ArrayList<>();
        for (String mixin : available) {
            if (featureKey(mixin).equals(feature)) result.add(mixin);
        }
        return result;
    }

    public String label(String key) {
        return featureKey(key);
    }

    private void removeAliases(String feature) {
        pending.remove(PREFIX + feature);
        pending.remove(feature);
        for (String member : members(feature)) {
            pending.remove(PREFIX + member);
            pending.remove(member);
        }
    }

    public void toggle(String key) {
        String feature = featureKey(key);
        boolean value = !enabled(feature);
        removeAliases(feature);
        if (value == DEFAULT_OFF.contains(feature)) {
            pending.setProperty(feature, value ? "true" : "false");
        }
    }

    public void reset() {
        for (String feature : entries("")) {
            removeAliases(feature);
        }
    }

    /** Persist overrides only; never mutate the plugin's startup snapshot. */
    public void save() throws IOException {
        if (pending.equals(opened)) return;
        Files.createDirectories(FILE.getParent());
        Path temporary = Files.createTempFile(FILE.getParent(), "lomka-mixins-", ".tmp");
        try {
            try (Writer writer = Files.newBufferedWriter(temporary, StandardCharsets.UTF_8)) {
                pending.store(writer, LomkaMixinPlugin.lomka$defaultConfig().replace("# ", "").trim());
            }
            try { Files.move(temporary, FILE, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE); }
            catch (AtomicMoveNotSupportedException e) { Files.move(temporary, FILE, StandardCopyOption.REPLACE_EXISTING); }
        } finally { Files.deleteIfExists(temporary); }
    }
}
