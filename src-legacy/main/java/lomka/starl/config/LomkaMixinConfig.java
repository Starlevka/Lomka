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
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;
import java.util.Set;

/** Minecraft-free configuration model shared by the early plugin and the client editor. */
public final class LomkaMixinConfig {
    private static final String PREFIX = "lomka.starl.mixins.";
    private static final Path FILE = Paths.get("config", "lomka-mixins.properties");
    private static final Map<String, String> LEGACY_TO_FEATURE = buildLegacyMap();

    private static Map<String, String> buildLegacyMap() {
        Map<String, String> m = new HashMap<String, String>();
        reg(m, "net.minecraft.client.MixinMinecraft", "client_tick.game_loop");
        reg(m, "net.minecraft.client.renderer.block.model.MixinFaceBakery", "render.model.baking");
        reg(m, "net.minecraft.client.shader.MixinFramebuffer", "thirdparty.tritium");
        reg(m, "net.minecraft.client.resources.MixinLocale", "resources.language");
        reg(m, "net.minecraft.client.resources.MixinFallbackResourceManager", "resources.packs.fallback");
        reg(m, "net.minecraft.client.resources.MixinAbstractResourcePack", "resources.packs.zip");
        reg(m, "net.minecraft.client.util.MixinSuffixArray", "alloc.search_tree");
        reg(m, "net.minecraft.client.util.MixinSuffixArrayGenerate", "alloc.search_tree");
        reg(m, "net.minecraft.client.util.MixinSuffixArrayPack", "alloc.search_tree");
        reg(m, "net.minecraft.nbt.MixinNBTTagIntArray", "alloc.nbt.bulk_read");
        reg(m, "net.minecraft.nbt.MixinNBTTagLongArray", "alloc.nbt.bulk_read");
        reg(m, "net.minecraft.network.MixinNettyCompressionDecoder", "network.compression");
        reg(m, "net.minecraft.network.MixinNettyCompressionEncoder", "network.compression");
        reg(m, "net.minecraft.network.MixinNetworkManager", "network.connection");
        reg(m, "net.minecraft.util.MixinResourceLocation", "thirdparty.c2me");
        reg(m, "net.minecraft.util.MixinAxisAlignedBB", "math.fast_geom");
        reg(m, "net.minecraft.util.math.MixinAxisAlignedBB", "math.fast_geom");
        reg(m, "net.minecraft.util.MixinEnumFacing", "math.fast_geom");
        reg(m, "net.minecraft.util.math.MixinMathHelper", "math.fast_util");
        reg(m, "net.minecraft.util.math.MixinVec3iHash", "thirdparty.efficienthashing");
        return Collections.unmodifiableMap(m);
    }

    private static void reg(Map<String, String> map, String legacyKey, String feature) {
        map.put(legacyKey, feature);
        map.put(legacyKey.substring(legacyKey.lastIndexOf('.') + 1), feature);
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
        if (dot > 0 && Character.isUpperCase(canon.charAt(dot + 1))) {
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

    static boolean isLegacyAlias(String name) {
        return LEGACY_TO_FEATURE.containsKey(canonical(name));
    }

    /** Resolves whether a mixin or feature is enabled, respecting legacy key overrides. */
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

        for (Map.Entry<String, String> entry : LEGACY_TO_FEATURE.entrySet()) {
            if (!entry.getValue().equals(feature)) continue;
            String prev = lookupDirect(properties, entry.getKey());
            if (prev != null && !isTrue(prev)) {
                return false;
            }
        }
        return true;
    }

    public static String help(String key) { return LomkaConfigMetadata.help(featureKey(key)); }

    /** Lists user-visible feature keys in packaged mixin order (one entry per feature folder). */
    public List<String> entries(String query) {
        List<String> entries = new ArrayList<String>();
        Set<String> seen = new LinkedHashSet<String>();
        String search = query.toLowerCase(Locale.ROOT);
        for (String mixin : available) {
            String feature = featureKey(mixin);
            if (!seen.add(feature)) continue;
            if (feature.toLowerCase(Locale.ROOT).contains(search)) entries.add(feature);
        }
        return entries;
    }

    public boolean enabled(String key) { return isEnabled(key, pending); }

    public boolean changed() {
        for (String feature : entries("")) {
            if (isEnabled(feature, pending) != isEnabled(feature, startup)) return true;
        }
        return false;
    }

    public List<String> members(String key) {
        String feature = featureKey(key);
        List<String> result = new ArrayList<String>();
        for (String mixin : available) {
            if (featureKey(mixin).equals(feature)) result.add(mixin);
        }
        return result;
    }

    public String label(String key) { return LomkaConfigMetadata.name(featureKey(key)); }

    private void removeAliases(String feature) {
        pending.remove(PREFIX + feature);
        pending.remove(feature);
        for (String member : members(feature)) {
            pending.remove(PREFIX + member);
            pending.remove(member);
        }
        for (Map.Entry<String, String> entry : LEGACY_TO_FEATURE.entrySet()) {
            if (entry.getValue().equals(feature)) {
                pending.remove(PREFIX + entry.getKey());
                pending.remove(entry.getKey());
            }
        }
    }

    public void toggle(String key) {
        String feature = featureKey(key);
        boolean value = !enabled(feature);
        removeAliases(feature);
        if (!value) pending.setProperty(feature, "false");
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
