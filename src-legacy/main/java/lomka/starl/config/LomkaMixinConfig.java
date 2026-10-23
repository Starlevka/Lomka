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
import java.util.List;
import java.util.Locale;
import java.util.Properties;

/** Minecraft-free configuration model shared by the early plugin and the client editor. */
public final class LomkaMixinConfig {
    private static final String PREFIX = "lomka.starl.mixins.";
    private static final Path FILE = Paths.get("config", "lomka-mixins.properties");
    private static final String[][] GROUPS = {
        {"net.minecraft.client.animation.MixinKeyframeAnimation", "net.minecraft.client.animation.MixinEntry"},
        {"com.mojang.renderpearl.backend.opengl.MixinFrameBufferCache", "com.mojang.renderpearl.backend.opengl.MixinCacheKey"},
        {"net.minecraft.world.level.block.state.MixinBlockStateBase", "accessor.InvokerBlockBehaviour"},
        {"net.minecraft.client.renderer.texture.MixinTextureAtlas", "accessor.AbstractTextureAccessor"},
        {"net.minecraft.client.renderer.texture.MixinTextureAtlasMip", "net.minecraft.client.renderer.texture.MixinSpriteContents"}
    };
    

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

    private static String canonical(String name) {
        return name.startsWith(PREFIX) ? name.substring(PREFIX.length()) : name;
    }

    private static String lookup(Properties properties, String key) {
        String value = properties.getProperty(PREFIX + key);
        if (value == null) value = properties.getProperty(key);
        if (value == null) value = properties.getProperty(key.substring(key.lastIndexOf('.') + 1));
        return value;
    }

    private static String[] findGroup(String key) {
        for (String[] group : GROUPS) for (String member : group) if (member.equals(key)) return group;
        return null;
    }

    private static String[] group(String key) {
        String[] members = findGroup(key);
        return members == null ? new String[] {key} : members;
    }

    /** A disabled member disables the whole dependent group, including old alias keys. */
    public static boolean isEnabled(String name, Properties properties) {
        String key = canonical(name);
        String[] members = findGroup(key);
        if (members == null) {
            String value = lookup(properties, key);
            return value == null || value.equalsIgnoreCase("true") || value.equals("1");
        }
        for (String member : members) {
            // Ignore overrides for dependencies absent from this Minecraft version.
            if (!member.equals(key) && !LomkaMixinPlugin.lomka$packagedMixins().contains(member)) continue;
            String value = lookup(properties, member);
            if (value != null && !value.equalsIgnoreCase("true") && !value.equals("1")) return false;
        }
        return true;
    }

    public static final String[] CATEGORIES = {"all", "render", "world", "network", "data", "resources", "math", "other"};

    /**
     * Menu grouping by what a patch does, listing both loaders' package spellings for the patches
     * whose package was renamed between Forge and Ornithe. Keys no row lists fall back to "other".
     */
    /** Categories and descriptions are needed only by the settings editor. */
    private static final class UiData {
        private static final String[][] AREAS = {
            {"render", "net.minecraft.client.MixinMinecraft"},
            {"render", "net.minecraft.client.shader.MixinFramebuffer"},
            {"render", "net.minecraft.client.render.pipeline.MixinRenderTarget"},
            {"render", "net.minecraft.client.renderer.block.model.MixinFaceBakery"},
            {"render", "net.minecraft.client.render.model.block.MixinFaceBakery"},
            {"world", "net.minecraft.util.math.MixinAxisAlignedBB"},
            {"world", "net.minecraft.util.MixinAxisAlignedBB"},
            {"world", "net.minecraft.util.math.MixinBox"},
            {"world", "net.minecraft.util.math.MixinVec3i"},
            {"world", "net.minecraft.util.math.MixinDirection"},
            {"world", "net.minecraft.util.MixinEnumFacing"},
            {"data", "net.minecraft.nbt.MixinNbtIntArray"},
            {"data", "net.minecraft.nbt.MixinNbtLongArray"},
            {"data", "net.minecraft.nbt.MixinNBTTagIntArray"},
            {"data", "net.minecraft.nbt.MixinNBTTagLongArray"},
            {"data", "net.minecraft.client.util.MixinSuffixArrayGenerate"},
            {"data", "net.minecraft.client.util.MixinSuffixArrayPack"},
            {"data", "net.minecraft.client.util.MixinSuffixArraySearch"},
            {"data", "net.minecraft.client.search.MixinSuffixArrayGenerate"},
            {"data", "net.minecraft.client.search.MixinSuffixArrayPack"},
            {"data", "net.minecraft.client.search.MixinSuffixArraySearch"},
            {"data", "net.minecraft.resource.MixinIdentifier"},
            {"data", "net.minecraft.util.MixinResourceLocation"},
            {"network", "net.minecraft.network.MixinCompressionEncoder"},
            {"network", "net.minecraft.network.MixinNettyCompressionEncoder"},
            {"network", "net.minecraft.network.MixinCompressionDecoder"},
            {"network", "net.minecraft.network.MixinNettyCompressionDecoder"},
            {"resources", "net.minecraft.client.resources.MixinFallbackResourceManager"},
            {"resources", "net.minecraft.client.resource.manager.MixinFallbackResourceManager"},
            {"resources", "net.minecraft.client.resources.MixinAbstractResourcePack"},
            {"resources", "net.minecraft.client.resources.MixinLocale"},
            {"math", "net.minecraft.util.math.MixinMathHelper"}
        };

        /* Hover text, keyed by the simple class name because label() already shows that name and the
           two loaders spell the same patch under different packages. English only: these trees ship no
           language files, so this is the one copy. The strings are shared with the modern
           en_us.json - keep them in step when either side is edited. */
        private static final String[][] DESCRIPTIONS = {
            {"MixinLocale", "Skips regex work for plain translation strings, reducing temporary objects during language loading. Keeps formatting and the resulting dictionary unchanged."},
            {"MixinAbstractResourcePack",     "Caches repeated resource-pack metadata reads."},
            {"MixinAxisAlignedBB",            "Speeds up bounding-box calculations."},
            {"MixinBlockStateBase",           "Caches repeated block collision-shape calculations."},
            {"MixinBox",                      "Speeds up bounding-box calculations."},
            {"MixinCacheKey",                 "Bridge for resetting the framebuffer probe key in place."},
            {"MixinCompressionDecoder",       "Reduces copying while decompressing network packets."},
            {"MixinCompressionEncoder",       "Reduces copying while compressing network packets."},
            {"MixinDirection",                "Speeds up common direction operations."},
            {"MixinEntry",                    "Bridges the private Entry record through the IKeyframeAnimationEntry interface."},
            {"MixinEnumFacing",               "Speeds up common direction operations."},
            {"MixinFaceBakery",               "Finds model face directions with fewer calculations."},
            {"MixinFallbackResourceManager",  "Speeds up resource lookup across resource packs."},
            {"MixinFrameBufferCache",         "Reuses framebuffer lookup keys."},
            {"MixinFramebuffer",              "Skips redundant framebuffer state changes."},
            {"MixinIdentifier",               "Caches resource identifier strings and speeds up parsing."},
            {"MixinKeyframeAnimation",        "Reduces temporary objects when applying animations."},
            {"MixinMathHelper",               "Speeds up frequently used mathematical calculations."},
            {"MixinMinecraft",                "Removes unnecessary thread yielding in the render loop."},
            {"MixinNBTTagIntArray",           "Reads integer arrays from NBT in larger blocks."},
            {"MixinNBTTagLongArray",          "Reads long arrays from NBT in larger blocks."},
            {"MixinNbtIntArray",              "Reads integer arrays from NBT in larger blocks."},
            {"MixinNbtLongArray",             "Reads long arrays from NBT in larger blocks."},
            {"MixinNettyCompressionDecoder",  "Reduces copying while decompressing network packets."},
            {"MixinNettyCompressionEncoder",  "Reduces copying while compressing network packets."},
            {"MixinRenderTarget",             "Skips redundant framebuffer state changes."},
            {"MixinResourceLocation",         "Caches resource identifier strings and speeds up parsing."},
            {"MixinSpriteContents",           "Releases generated sprite mip levels after the atlas upload."},
            {"MixinSuffixArrayGenerate",      "Builds search indexes with packed sorting keys and trims unused numeric capacity, preserving the original suffix order."},
            {"MixinSuffixArrayPack",          "Uses compact numeric lists for creative and recipe search. Offsets start at one byte and widen when needed."},
            {"MixinSuffixArraySearch",        "Speeds up searches with many matches in creative inventory and the recipe book, preserving result order and duplicate removal."},
            {"MixinTextureAtlas",             "Reduces repeated work while updating animated textures."},
            {"MixinTextureAtlasMip",          "Releases unused texture mip data after upload."},
            {"MixinVec3i",                    "Speeds up integer coordinate calculations."}
        };
    }
    /** Empty for a patch with no entry: the internal accessors are hidden from the list anyway. */
    public static String help(String key) {
        String simple = key.substring(key.lastIndexOf('.') + 1);
        for (String[] row : UiData.DESCRIPTIONS) if (row[0].equals(simple)) return row[1];
        return "";
    }

    public String category(String key) {
        for (String[] row : UiData.AREAS) if (row[1].equals(key)) return row[0];
        return "other";
    }
    public List<String> entries(String query) { return entries(query, "all"); }
    public List<String> entries(String query, String category) {
        List<String> entries = new ArrayList<String>();
        String search = query.toLowerCase(Locale.ROOT);
        for (String key : available) {
            if (key.startsWith("accessor.")) continue;
            String representative = key;
            for (String member : group(key)) if (available.contains(member)) { representative = member; break; }
            if (!key.equals(representative)) continue;
            if (!category.equals("all") && !category.equals(category(key))) continue;
            if (key.toLowerCase(Locale.ROOT).contains(search)) entries.add(key);
        }
        Collections.sort(entries);
        return entries;
    }

    public boolean enabled(String key) { return isEnabled(key, pending); }
    public boolean changed() {
        for (String key : available) if (isEnabled(key, pending) != isEnabled(key, startup)) return true;
        return false;
    }
    public List<String> members(String key) {
        List<String> result = new ArrayList<String>();
        for (String member : group(key)) if (available.contains(member)) result.add(member);
        return result;
    }
    public String label(String key) {
        String simple = key.substring(key.lastIndexOf('.') + 1);
        String label = simple;
        for (String other : available) {
            if (!other.equals(key) && other.endsWith("." + simple)) {
                String owner = key.substring(0, key.lastIndexOf('.'));
                return label + " (" + owner.substring(owner.lastIndexOf('.') + 1) + ")";
            }
        }
        return label;
    }
    private void removeAliases(String key) {
        pending.remove(PREFIX + key);
        pending.remove(key);
        String simple = key.substring(key.lastIndexOf('.') + 1);
        String alias = pending.getProperty(simple);
        if (alias != null) {
            // A legacy simple-name key may control several patches. Preserve its effect on
            // siblings before replacing it with a precise key for the edited optimization.
            for (String other : available) {
                if (!other.equals(key) && other.endsWith("." + simple)
                        && pending.getProperty(PREFIX + other) == null && pending.getProperty(other) == null) {
                    pending.setProperty(other, alias);
                }
            }
            pending.remove(simple);
        }
    }
    public void toggle(String key) {
        boolean value = !enabled(key);
        for (String member : members(key)) removeAliases(member);
        if (!value) pending.setProperty(key, "false");
    }
    public void reset() {
        for (String key : available) {
            removeAliases(key);
        }
    }
    /** Persist overrides only; never mutate the plugin's startup snapshot. */
    public void save() throws IOException {
        if (pending.equals(opened)) return;
        Files.createDirectories(FILE.getParent());
        Path temporary = Files.createTempFile(FILE.getParent(), "lomka-mixins-", ".tmp");
        try {
            try (Writer writer = Files.newBufferedWriter(temporary, StandardCharsets.UTF_8)) {
                pending.store(writer, "Lomka optimization overrides. Restart Minecraft to apply changes.");
            }
            try { Files.move(temporary, FILE, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE); }
            catch (AtomicMoveNotSupportedException e) { Files.move(temporary, FILE, StandardCopyOption.REPLACE_EXISTING); }
        } finally { Files.deleteIfExists(temporary); }
    }
}
