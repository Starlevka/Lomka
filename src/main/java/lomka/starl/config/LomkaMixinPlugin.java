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

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.io.InputStream;
import java.io.IOException;
import java.io.ByteArrayOutputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Properties;
import java.util.Set;

//? if >=1.17 {
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
//?} else {
/*import org.apache.logging.log4j.Logger;
import org.apache.logging.log4j.LogManager;
*///?}
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

/**
 * Runtime switchboard for Lomka's mixins: on first launch the shipped
 * {@code config/lomka-mixins.properties} starts empty except for a notice, and each
 * line a user adds controls one optimization group:
 * <pre>
 *   net.minecraft.core.MixinCursor3D = false
 * </pre>
 * Keys are fully qualified mixin names exactly as listed in {@code lomka.mixins.json};
 * missing keys always mean enabled, so new mixins added by an update work without any
 * file migration. Descriptions and the full patch list live in the wiki - long before
 * any game class exists, so this class must stay free of Minecraft imports.
 */
public final class LomkaMixinPlugin implements IMixinConfigPlugin {

    //? if >=1.17 {
    private static final Logger LOGGER = LoggerFactory.getLogger("Lomka/MixinConfig");
    //?} else {
    /*private static final Logger LOGGER = LogManager.getLogger("Lomka/MixinConfig");*/
    //?}
    private static final String WIKI_URL = " https://github.com/Starlevka/Lomka/wiki/Mixin-Configuration";
    private static final String MIXIN_PREFIX = "lomka.starl.mixins.";
    private static volatile Properties options = new Properties();

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        Properties startup = options;
        // These properties are owned by the plugin and never have a defaults chain.
        if (!startup.isEmpty() && !LomkaMixinConfig.isEnabled(mixinClassName, startup)) {
            return false;
        }

        //? if >=1.21.4 {
        // A patch that overwrites a method another mod also patches would destroy that
        // mod's injection anchor, which fails their mixin and, with "required": true,
        // crashes the launch. Step aside instead - there is no API to switch their
        // mixin off from here. Only 1.21.4+ ships an arbitrated patch, so the older
        // variants have no competing anchor and skip this check entirely.
        String key = LomkaMixinConfig.canonical(mixinClassName);
        String[] group = LomkaMixinConfig.groupMembers(key);
        String competitor = null;
        if (group == null) {
            competitor = LomkaCompat.deferTo(key);
        } else {
            for (int i = 0; i < group.length; i++) {
                competitor = LomkaCompat.deferTo(group[i]);
                if (competitor != null) break;
            }
        }
        if (competitor != null) {
            LOGGER.warn("Skipping {} - {} owns the same mixin anchor and our overwrite would break it",
                    mixinClassName, competitor);
            return false;
        }
        //? }

        return true;
    }

    private static void lomka$loadOptions() {
        Path file = Paths.get("config", "lomka-mixins.properties");

        if (!Files.isReadable(file)) {
            try {
                Files.createDirectories(file.getParent());
                Files.write(file, lomka$defaultConfig().getBytes(StandardCharsets.UTF_8));
                LOGGER.info("Created default {}", file);
            } catch (Exception e) {
                LOGGER.info("Could not create {} - all mixins stay enabled", file, e);
                return;
            }
        }

        try {
            Properties loaded = new Properties();
            try (java.io.Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) { loaded.load(reader); }
            options = loaded;

            Set<String> packaged = new java.util.HashSet<>(lomka$packagedMixins());
            for (String p : new java.util.HashSet<>(packaged)) {
                packaged.add(p.substring(p.lastIndexOf('.') + 1));
            }
            List<String> disabled = new ArrayList<>();
            List<String> stale = new ArrayList<>();

            for (String key : loaded.stringPropertyNames()) {
                String raw = loaded.getProperty(key);

                String norm = key.startsWith(MIXIN_PREFIX) ? key.substring(MIXIN_PREFIX.length()) : key;
                String simple = key.substring(key.lastIndexOf('.') + 1);
                if (!packaged.contains(key) && !packaged.contains(norm) && !packaged.contains(simple)) {
                    stale.add(key);
                    continue;
                }

                if (!(raw.equalsIgnoreCase("true") || raw.equals("1")
                        || raw.equalsIgnoreCase("false") || raw.equals("0"))) {
                    LOGGER.warn("Value '{}' for '{}' is not true/false - treating it as false", raw, key);
                }

                if (!(raw.equalsIgnoreCase("true") || raw.equals("1"))) {
                    disabled.add(key.substring(key.lastIndexOf('.') + 1));
                }
            }

            if (!stale.isEmpty()) {
                LOGGER.warn(
                        "{} unknown key(s) ignored (not present in this build - wrong version or typo?): {}",
                        stale.size(), String.join(", ", stale));
            }

            if (!disabled.isEmpty()) {
                LOGGER.warn("Disabled {} mixin(s): {}", disabled.size(), String.join(", ", disabled));
            }
        } catch (Exception e) {
            LOGGER.error("Failed to read {}, falling back to all-enabled", file, e);
            options = new Properties();
        }
    }

    private static String lomka$defaultConfig() {
        return "# Lomka mixin overrides. Missing keys are enabled.\n"
                + "# Use the mod-list settings screen or set <mixin>=false.\n"
                + "# Dependent patches are toggled together. Restart Minecraft to apply.\n"
                + "# " + WIKI_URL + "\n";
    }

    /** Reads the packaged, version-resolved mixin list from our own config resource. */
    public static Properties startupOptions() { Properties copy = new Properties(); copy.putAll(options); return copy; }
    private static List<String> packagedCache;
    public static synchronized List<String> lomka$packagedMixins() {
        if (packagedCache == null) packagedCache = Collections.unmodifiableList(lomka$readPackagedMixins());
        return packagedCache;
    }
    private static List<String> lomka$readPackagedMixins() {
		List<String> out = new ArrayList<String>();
		InputStream in = LomkaMixinPlugin.class.getResourceAsStream("/lomka.mixins.json");
		if (in == null) {
			LOGGER.warn("Packaged lomka.mixins.json not found - key validation skipped");
			return out;
		}

		try {
			ByteArrayOutputStream buffer = new ByteArrayOutputStream();
			byte[] chunk = new byte[4096];
			int read;
			while ((read = in.read(chunk)) > 0) {
				buffer.write(chunk, 0, read);
			}

			String text = new String(buffer.toByteArray(), StandardCharsets.UTF_8);
			int i = 0;
			while (i < text.length()) {
				int open = text.indexOf('[', i);
				if (open < 0) {
					break;
				}
				int close = text.indexOf(']', open);
				if (close < 0) {
					break;
				}
				String array = text.substring(open + 1, close);
				int quote = array.indexOf('"');
				while (quote >= 0) {
					int end = array.indexOf('"', quote + 1);
					if (end < 0) {
						break;
					}
					out.add(array.substring(quote + 1, end));
					quote = array.indexOf('"', end + 1);
				}
				i = close + 1;
			}
		} catch (Exception e) {
			LOGGER.warn("Failed to read packaged mixin list - key validation skipped", e);
			return Collections.emptyList();
		} finally {
			try {
				in.close();
			} catch (IOException ignored) {
				// Nothing useful to do about a failure to close a read-only stream.
			}
		}
		return out;
	}

    @Override public String getRefMapperConfig() { return null; }
    @Override public List<String> getMixins() { return Collections.emptyList(); }
    @Override public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {}

    @Override public void onLoad(String configPath) {
        // joml.fastmath must be set before org.joml.Math is initialized (vanilla MatrixUtil/GivensParameters + any mod using JOML)
        // speeds-up sodium's models
        // Every property below keeps a null-check so an explicit -Djoml...=false on the command line wins.
        // org.joml.Math consults SIN_LOOKUP only inside its FASTMATH branch, so joml.fastmath is the
        // load-bearing one: setting it to false alone restores java.lang.Math for all three.
        //? if >=1.17 {
        if (System.getProperty("joml.fastmath") == null) {
            System.setProperty("joml.fastmath", "true");
        }

        if (System.getProperty("joml.sinLookup") == null) {
            System.setProperty("joml.sinLookup", "true");
        }

        if (System.getProperty("joml.sinLookup.bits") == null) {
            System.setProperty("joml.sinLookup.bits", "11");
        }

        //?}
        lomka$loadOptions();
    }
    @Override public void preApply(String targetClass, org.objectweb.asm.tree.ClassNode classNode, String mixinClass, IMixinInfo mixinInfo) {}
    @Override public void postApply(String targetClass, org.objectweb.asm.tree.ClassNode classNode, String mixinClass, IMixinInfo mixinInfo) {}
}
