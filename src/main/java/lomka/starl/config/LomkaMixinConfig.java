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
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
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
    public static String tooltipKey(String key) {
        return "lomka.config.mixin." + canonical(key) + ".description";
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

    //? if >=1.21.4 {
    /**
     * The members of the toggle group a patch belongs to, in the canonical form the
     * group table uses. A compatibility deferral has to cover the whole group for the
     * same reason a user toggle does: a disabled dependency companion is not a state
     * the mod can ship in. Returns null for a standalone patch.
     */
    static String[] groupMembers(String name) {
        return findGroup(canonical(name));
    }
    //? }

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

    public static final String[] CATEGORIES = {
        "audio", "render", "models", "entities", "world", "network", "data", "resources", "math", "core", "other"
    };

    /** UI metadata is initialized only when the settings editor needs it. */
    private static final class UiData {
        /**
         * Maps a toggle group's members to the area of its primary patch. The first element of each row
         * is the group's dependency companion; every member listed resolves to the area named second.
         * Listing the companion explicitly means it inherits the primary's area in every build, so a
         * companion never falls through to "other" just because its primary is absent there.
         */
        private static final String[][] AREA_OF_GROUP = {
            {"net.minecraft.client.animation.MixinKeyframeAnimation", "entities"},
            {"com.mojang.renderpearl.backend.opengl.MixinFrameBufferCache", "render"},
            {"net.minecraft.world.level.block.state.MixinBlockStateBase", "world"},
            {"net.minecraft.client.renderer.texture.MixinTextureAtlas", "render"},
            {"net.minecraft.client.renderer.texture.MixinTextureAtlasMip", "render"}
        };
        private static final Map<String, String> GROUP_AREA = new HashMap<String, String>();
        static {
            for (String[] row : AREA_OF_GROUP) for (String member : row) GROUP_AREA.put(member, row[1]);
        }



        /**
         * Menu grouping by what a patch does. Keying on the vanilla package instead put every
         * {@code net.minecraft.client.*} patch under "render" (including sound and the tick loop) and
         * swept every {@code net.minecraft.core.*} patch under "math", so the table is explicit and
         * keys that no entry lists fall back to "other" instead of disappearing.
         */
        private static final Map<String, String> AREAS = new HashMap<String, String>();
        static {
            area("audio",
                "com.mojang.blaze3d.audio.MixinChannel",
                "com.mojang.blaze3d.audio.MixinListener",
                "net.minecraft.client.sounds.MixinSoundEngine",
                "net.minecraft.client.sounds.MixinJOrbisAudioStream",
                "net.minecraft.client.sounds.MixinChunkedSampleByteBuf");
            area("render",
                "com.mojang.blaze3d.buffers.MixinGpuBuffer",
                "com.mojang.blaze3d.buffers.MixinStd140Builder",
                "com.mojang.blaze3d.buffers.MixinStd140SizeCalculator",
                "com.mojang.blaze3d.opengl.MixinGlProgram",
                "com.mojang.blaze3d.pipeline.MixinRenderTarget",
                "com.mojang.blaze3d.platform.MixinLighting",
                "com.mojang.blaze3d.platform.MixinTextureUtil",
                "com.mojang.blaze3d.systems.MixinAutoStorageIndexBuffer",
                "com.mojang.blaze3d.vertex.MixinUberGpuBuffer",
                "com.mojang.renderpearl.backend.opengl.MixinCacheKey",
                "com.mojang.renderpearl.backend.opengl.MixinFrameBufferCache",
                "net.minecraft.client.renderer.MixinDynamicGpuDataStorageMapped",
                "net.minecraft.client.renderer.MixinDynamicUniformStorage",
                "net.minecraft.client.renderer.MixinLightTexture",
                "net.minecraft.client.renderer.MixinLightmap",
                "net.minecraft.client.renderer.MixinLightmapRenderStateExtractor",
                "net.minecraft.client.color.block.MixinBlockTintCache",
                "net.minecraft.client.renderer.MixinRenderTypes",
                "net.minecraft.client.renderer.chunk.MixinCompileTaskDynamicQueue",
                "net.minecraft.client.renderer.texture.MixinSpriteContents",
                "net.minecraft.client.renderer.texture.MixinTextureAtlas",
                "net.minecraft.client.renderer.texture.MixinTextureAtlasMip");
            area("models",
                "com.mojang.blaze3d.vertex.MixinBufferBuilder",
                "com.mojang.blaze3d.vertex.MixinByteBufferBuilder",
                "com.mojang.blaze3d.vertex.MixinMeshData",
                "com.mojang.blaze3d.vertex.MixinMultiple",
                "com.mojang.blaze3d.vertex.MixinPose",
                "com.mojang.blaze3d.vertex.MixinPoseStack",
                "com.mojang.blaze3d.vertex.MixinVertexConsumer",
                "com.mojang.blaze3d.vertex.MixinVertexFormat",
                "com.mojang.blaze3d.vertex.MixinVertexFormatElement",
                "com.mojang.math.MixinQuadrant",
                "com.mojang.math.MixinTransformation",
                "net.minecraft.client.model.MixinModel",
                "net.minecraft.client.model.geom.MixinModelPart",
                "net.minecraft.client.renderer.block.model.MixinFaceBakery",
                "net.minecraft.client.renderer.block.model.multipart.MixinMultiPartModel",
                "net.minecraft.client.resources.model.MixinBuilder",
                "net.minecraft.client.resources.model.MixinMaterial");
            area("entities",
                "net.minecraft.client.MixinCamera",
                "net.minecraft.client.animation.MixinEntry",
                "net.minecraft.client.animation.MixinKeyframeAnimation",
                "net.minecraft.client.renderer.MixinGameRenderer",
                "net.minecraft.client.renderer.MixinItemInHandRenderer",
                "net.minecraft.client.renderer.entity.MixinDisplayRenderer");
            area("world",
                "net.minecraft.core.MixinBlockPos",
                "net.minecraft.core.MixinCursor3D",
                "net.minecraft.core.MixinDirection",
                "net.minecraft.core.MixinSectionPos",
                "net.minecraft.core.MixinVec3i",
                "net.minecraft.util.MixinLightCoordsUtil",
                "net.minecraft.world.level.MixinBlockGetter",
                "net.minecraft.world.level.block.state.MixinBlockStateBase",
                "net.minecraft.world.level.chunk.MixinPalettedContainer",
                "net.minecraft.world.level.chunk.status.MixinChunkStatus",
                "net.minecraft.world.level.levelgen.MixinHeightmap",
                "net.minecraft.world.level.lighting.MixinLayerLightSectionStorage",
                "net.minecraft.world.phys.MixinAABB",
                "net.minecraft.world.phys.MixinVec3",
                "net.minecraft.world.phys.shapes.MixinBitSetDiscreteVoxelShape",
                "net.minecraft.world.phys.shapes.MixinDiscreteVoxelShape",
                "net.minecraft.world.phys.shapes.MixinVoxelShape");
            area("network",
                "net.minecraft.network.MixinCompressionDecoder",
                "net.minecraft.network.MixinCompressionEncoder",
                "net.minecraft.network.MixinFriendlyByteBuf",
                "net.minecraft.network.MixinLpVec3",
                "net.minecraft.network.protocol.game.MixinClientboundLevelChunkPacketData",
                "net.minecraft.network.protocol.game.MixinVecDeltaCodec",
                "net.minecraft.tags.MixinNetworkPayload");
            area("data",
                "net.minecraft.client.searchtree.MixinSuffixArrayGenerate",
                "net.minecraft.client.searchtree.MixinSuffixArrayPack",
                "net.minecraft.core.MixinDirect",
                "net.minecraft.nbt.MixinIntArrayTag",
                "net.minecraft.nbt.MixinLongArrayTag",
                "net.minecraft.nbt.MixinStringTagVisitorKeys",
                "net.minecraft.nbt.MixinStringTagVisitorStrings",
                "net.minecraft.resources.MixinHolderSetCodec",
                "net.minecraft.resources.MixinResourceId",
                "net.minecraft.util.MixinByIdMap",
                "net.minecraft.util.random.MixinCompact");
            area("resources",
                "net.minecraft.util.MixinResourcePattern",
                "net.minecraft.locale.MixinLanguage",
                "net.minecraft.server.packs.MixinFilePackResources",
                "net.minecraft.server.packs.MixinVanillaPackResources",
                "net.minecraft.server.packs.resources.MixinFallbackResourceManager",
                "net.minecraft.server.packs.resources.MixinMultiPackResourceManager",
                "net.minecraft.server.packs.resources.MixinResourceFilterSection");
            area("math",
                "net.minecraft.util.MixinARGB",
                "net.minecraft.util.MixinArrayListDeque",
                "net.minecraft.util.MixinMth",
                "net.minecraft.util.MixinUtil");
            area("core",
                "com.mojang.blaze3d.platform.MixinKey",
                "net.minecraft.client.MixinMinecraft",
                "net.minecraft.util.thread.MixinBlockableEventLoop",
                "net.minecraft.world.level.levelgen.MixinLegacyRandomSource",
                "net.minecraft.world.level.levelgen.MixinXoroshiroRandomSource");
        }
        private static void area(String id, String... keys) {
            for (String key : keys) AREAS.put(key, id);
        }
        private static final Comparator<String> LABEL_ORDER = new Comparator<String>() {
            public int compare(String left, String right) {
                int byLabel = simple(left).compareTo(simple(right));
                return byLabel != 0 ? byLabel : left.compareTo(right);
            }
        };
    }
    public String category(String key) {
        String id = UiData.AREAS.get(key);
        if (id != null) return id;
        // A dependency companion has no area of its own: it is toggled through its primary patch,
        // so it inherits that patch's area rather than falling through to "other".
        String viaGroup = UiData.GROUP_AREA.get(key);
        return viaGroup == null ? "other" : viaGroup;
    }
    public List<String> entries(String query) { return entries(query, "all"); }
    /**
     * Patches of one menu area, primary patches only: a dependent companion is toggled through
     * its group, so listing it as a row of its own would offer the player two switches for the
     * same decision. Within an area the order is by label, so the list reads as prose rather
     * than as the package order the mixin config happens to use.
     */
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
        Collections.sort(entries, UiData.LABEL_ORDER);
        return entries;
    }
    private static String simple(String key) { return key.substring(key.lastIndexOf('.') + 1); }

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
