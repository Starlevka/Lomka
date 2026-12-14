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
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

//? if >=1.17 {
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
//?} else {
/*import org.apache.logging.log4j.Logger;
import org.apache.logging.log4j.LogManager;
*///?}
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

/** Runtime switchboard for Lomka's mixins, reading {@code config/lomka-mixins.properties} at mixin plugin load time. */
public final class LomkaMixinPlugin implements IMixinConfigPlugin {

    //? if >=1.17 {
    private static final Logger LOGGER = LoggerFactory.getLogger("Lomka/MixinConfig");
    //?} else {
    /*private static final Logger LOGGER = LogManager.getLogger("Lomka/MixinConfig");*/
    //?}
    private static final String WIKI_URL = " https://github.com/Starlevka/Lomka/wiki/Mixin-Configuration";
    private static final String MIXIN_PREFIX = "lomka.starl.mixins.";
    private static volatile Properties options = new Properties();
    private static final Map<String, String> MIXIN_TARGETS = new ConcurrentHashMap<>();
    private static final Set<String> REQUESTED = ConcurrentHashMap.newKeySet();
    private static final Set<String> PRE_APPLIED = ConcurrentHashMap.newKeySet();
    private static final Set<String> APPLIED = ConcurrentHashMap.newKeySet();
    private static final Set<String> LOADED_TARGETS = ConcurrentHashMap.newKeySet();
    private static final Set<String> OTHER_TARGETS = ConcurrentHashMap.newKeySet();
    private static final Map<String, Set<String>> OTHER_TARGET_OWNERS = new ConcurrentHashMap<>();
    private static volatile java.lang.reflect.Method fabricIsClassLoaded;
    private static volatile Object fabricLauncher;
    private static volatile boolean fabricCheckInit;

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        String canon = LomkaMixinConfig.canonical(mixinClassName);
        if (targetClassName != null) {
            MIXIN_TARGETS.put(canon, targetClassName);
        }
        Properties startup = options;
        boolean enabled = LomkaMixinConfig.isEnabled(mixinClassName, startup);
        if (enabled) {
            REQUESTED.add(canon);
        }
        return enabled;
    }

    private static boolean isTargetLoaded(String target) {
        if (target == null) return false;
        String dotName = target.replace('/', '.');
        if (LOADED_TARGETS.contains(dotName)) return true;
        if (!fabricCheckInit) {
            try {
                Class<?> base = Class.forName("net.fabricmc.loader.impl.launch.FabricLauncherBase");
                Object launcher = base.getMethod("getLauncher").invoke(null);
                if (launcher != null) {
                    fabricIsClassLoaded = launcher.getClass().getMethod("isClassLoaded", String.class);
                    fabricLauncher = launcher;
                }
            } catch (Throwable ignored) {
            } finally {
                fabricCheckInit = true;
            }
        }
        if (fabricLauncher != null && fabricIsClassLoaded != null) {
            try {
                return Boolean.TRUE.equals(fabricIsClassLoaded.invoke(fabricLauncher, dotName));
            } catch (Throwable ignored) {}
        }
        return false;
    }

    public static boolean isFailed(String key) {
        String canon = LomkaMixinConfig.canonical(key);
        if (!REQUESTED.contains(canon) || APPLIED.contains(canon)) {
            return false;
        }
        if (PRE_APPLIED.contains(canon)) {
            return true;
        }
        return isTargetLoaded(MIXIN_TARGETS.get(canon));
    }

    public static String targetClass(String key) {
        return MIXIN_TARGETS.get(LomkaMixinConfig.canonical(key));
    }

    public static Set<String> conflictOwners(String key) {
        String target = targetClass(key);
        if (target == null) return Collections.emptySet();
        String dotName = target.replace('/', '.');
        Set<String> owners = OTHER_TARGET_OWNERS.get(dotName);
        if (owners != null && !owners.isEmpty()) return Collections.unmodifiableSet(owners);
        if (OTHER_TARGETS.contains(dotName) || OTHER_TARGETS.contains(target.replace('.', '/'))) {
            return Collections.singleton("another mod");
        }
        return Collections.emptySet();
    }

    private static void lomka$loadOptions() {
        Path file = Paths.get("config", "lomka-mixins.properties");

        if (!Files.isReadable(file)) {
            try {
                Files.createDirectories(file.getParent());
                Files.write(file, lomka$defaultConfig().getBytes(StandardCharsets.UTF_8));
                LOGGER.info("Created default {}", file);
            } catch (Exception e) {
                LOGGER.info("Could not create {} - using built-in defaults", file, e);
                return;
            }
        }

        try {
            Properties loaded = new Properties();
            try (java.io.Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) { loaded.load(reader); }
            options = loaded;

            Set<String> packaged = new java.util.HashSet<>(lomka$packagedMixins());
            Set<String> features = new java.util.HashSet<>();
            for (String p : packaged) {
                features.add(LomkaMixinConfig.featureKey(p));
            }
            List<String> disabled = new ArrayList<>();
            List<String> stale = new ArrayList<>();

            for (String key : loaded.stringPropertyNames()) {
                String raw = loaded.getProperty(key);

                String norm = key.startsWith(MIXIN_PREFIX) ? key.substring(MIXIN_PREFIX.length()) : key;
                if (!features.contains(norm) && !packaged.contains(norm)) {
                    stale.add(key);
                    continue;
                }

                if (!(raw.equalsIgnoreCase("true") || raw.equals("1")
                        || raw.equalsIgnoreCase("false") || raw.equals("0"))) {
                    LOGGER.warn("Value '{}' for '{}' is not true/false - treating it as false", raw, key);
                }

                if (!(raw.equalsIgnoreCase("true") || raw.equals("1"))) {
                    disabled.add(LomkaMixinConfig.featureKey(norm));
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
            LOGGER.error("Failed to read {}, falling back to built-in defaults", file, e);
            options = new Properties();
        }
    }

    static String lomka$defaultConfig() {
        return "# Lomka optimization overrides. Missing keys use built-in defaults.\n"
                + "# Prefer the in-game settings screen; server users can set <mixin>=true/false.\n"
                + "# Restart Minecraft to apply changes.\n"
                + "# Technical keys and compatibility details: " + WIKI_URL.trim() + "\n";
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
    @Override
    public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {
        if (otherTargets != null) {
            for (String target : otherTargets) {
                if (target != null) OTHER_TARGETS.add(target.replace('/', '.'));
            }
        }
        try {
            for (org.spongepowered.asm.mixin.transformer.Config cfg : org.spongepowered.asm.mixin.Mixins.getConfigs()) {
                String name = cfg.getName();
                if (name == null || "lomka.mixins.json".equals(name)) continue;
                org.spongepowered.asm.mixin.extensibility.IMixinConfig mc = cfg.getConfig();
                if (mc == null) continue;
                Set<String> targets = mc.getTargets();
                if (targets == null) continue;
                String label = formatCompetingConfig(name, mc);
                for (String t : targets) {
                    if (t == null) continue;
                    OTHER_TARGET_OWNERS.computeIfAbsent(t.replace('/', '.'), k -> new LinkedHashSet<>()).add(label);
                }
            }
        } catch (Throwable ignored) {
            // Fall back to OTHER_TARGETS if Mixins.getConfigs() differs on an older Mixin runtime.
        }
    }

    private static String formatCompetingConfig(String configName, org.spongepowered.asm.mixin.extensibility.IMixinConfig mc) {
        String modId = null;
        try {
            Object src = mc.getClass().getMethod("getConfigSource").invoke(mc);
            if (src != null) {
                Object id = src.getClass().getMethod("getId").invoke(src);
                if (id != null && !id.toString().isEmpty()) {
                    modId = id.toString();
                }
            }
        } catch (Throwable ignored) {}

        String pkg = null;
        try {
            pkg = mc.getMixinPackage();
            if (pkg != null && pkg.endsWith(".")) {
                pkg = pkg + "*";
            }
        } catch (Throwable ignored) {}

        StringBuilder sb = new StringBuilder();
        if (modId != null) {
            sb.append(modId);
            if (!configName.startsWith(modId)) {
                sb.append(" [").append(configName).append(']');
            }
        } else {
            sb.append(configName);
        }
        if (pkg != null && !pkg.isEmpty()) {
            sb.append(" (").append(pkg).append(')');
        }
        return sb.toString();
    }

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
    @Override public void preApply(String targetClass, org.objectweb.asm.tree.ClassNode classNode, String mixinClass, IMixinInfo mixinInfo) {
        if (targetClass != null) {
            LOADED_TARGETS.add(targetClass.replace('/', '.'));
        }
        if (mixinClass != null) {
            PRE_APPLIED.add(LomkaMixinConfig.canonical(mixinClass));
        }
    }
    @Override public void postApply(String targetClass, org.objectweb.asm.tree.ClassNode classNode, String mixinClass, IMixinInfo mixinInfo) {
        if (targetClass != null) {
            LOADED_TARGETS.add(targetClass.replace('/', '.'));
        }
        if (mixinClass != null) {
            APPLIED.add(LomkaMixinConfig.canonical(mixinClass));
        }
    }
}
