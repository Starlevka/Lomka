@file:Suppress("unused", "DuplicatedCode")

import dev.kikugie.stonecutter.StonecutterExperimentalAPI
import java.io.File
import org.gradle.api.Project
import org.gradle.api.file.SourceDirectorySet
import org.gradle.api.plugins.JavaPluginExtension
import org.gradle.api.tasks.Copy
import org.gradle.jvm.tasks.Jar
import org.gradle.jvm.toolchain.JavaLanguageVersion
import org.gradle.language.jvm.tasks.ProcessResources
import org.gradle.kotlin.dsl.*

fun File.stripHashComments(): File {
	writeText(readText().lineSequence().filter { !it.startsWith("#") }.joinToString("\n") + "\n")
	return this
}

fun File.stripBlockComments(): File {
	writeText(Regex("/\\*.*?\\*/", setOf(RegexOption.DOT_MATCHES_ALL)).replace(readText(), ""))
	return this
}

fun File.stripTrailingJsonCommas(): File {
	val input = readText()
	val output = StringBuilder(input.length)
	var inString = false
	var escaped = false
	for (i in input.indices) {
		val c = input[i]
		if (inString) {
			output.append(c)
			if (escaped) escaped = false
			else if (c == '\\') escaped = true
			else if (c == '"') inString = false
		} else {
			if (c == '"') inString = true
			if (c == ',') {
				var next = i + 1
				while (next < input.length && input[next].isWhitespace()) next++
				if (next < input.length && (input[next] == ']' || input[next] == '}')) continue
			}
			output.append(c)
		}
	}
	writeText(output.toString())
	return this
}

private val MIXIN_SOURCE_ROOT = "lomka/starl/mixins"

private val MIXIN_ONLY_RECORDS_BELOW_1_18 = listOf(
    "lomka/starl/common/chunk/UniformPaletteCache.java",
    "lomka/starl/common/resources/ResourceEntry.java"
)
private val MIXIN_ONLY_JOML_HELPERS_BELOW_1_19 = listOf(
    "lomka/starl/common/world/collisions/BlockStepSweep.java"
)


@OptIn(StonecutterExperimentalAPI::class)
fun Project.lomkaPlatform(loader: Loader) {
	val sc = this.sc
	val (version, loaderTag) = sc.current.project.split('-', limit = 2)
	sc.properties.tags(version, loaderTag)

	configureModPlatform(loader) {
		dependencies {
			when (loader) {
				Loader.FabricO, Loader.FabricM -> {
				required("minecraft") {
					val mcMin = runCatching { prop("deps.minecraft_min") }.getOrNull() ?: sc.current.version
					val mcMax = runCatching { prop("deps.minecraft_max") }.getOrNull()
					fabricLikeVersionRange = if (mcMax != null) ">=$mcMin <=$mcMax" else ">=$mcMin"
				}
					required("fabricloader") {
						fabricLikeVersionRange = ">=${prop("deps.fabric-loader")}"
					}
				}
				else -> required("minecraft") {
					fabricLikeVersionRange = prop("deps.minecraft")
				}
			}
		}
	}

	val mainSourceSet = the<JavaPluginExtension>().sourceSets.getByName("main")
	val mainSources = mainSourceSet.java
	if (loader == Loader.FabricO || loader == Loader.FabricM) {
		mainSources.srcDir(rootProject.file("src/headers/java"))
	}
	tasks.withType<Jar>().configureEach { exclude("com/terraformersmc/modmenu/**") }

	val parsed = sc.current.parsed

	val mixinsJson = sc.process(
		rootProject.file("src/stonecutter/lomka.mixins.json5"),
		"build/processed/${sc.current.project}/mixins/lomka.mixins.json"
	).stripBlockComments().stripTrailingJsonCommas()
	stripUtf8Bom(mixinsJson)
	if (loader == Loader.Forge) {
		val text = mixinsJson.readText()
		if (!text.contains("\"refmap\"")) {
			mixinsJson.writeText(text.replaceFirst("{", "{\n  \"refmap\": \"lomka.refmap.json\","))
		}
	}
	mainSourceSet.resources.srcDir(mixinsJson.parentFile)

	tasks.named("compileJava") {
		dependsOn(rootProject.tasks.named("licenseHeaders"))
	}

	tasks.named<ProcessResources>("processResources") {
		from(rootProject.file("LICENSE"))

if (loader == Loader.Forge && parsed >= "1.19") {
			from(rootProject.file("src/main/resources/assets/${prop("mod.id")}/icon.png")) {
				into("")
				rename { "logo.png" }
			}
		}
	}

	excludeUnlistedMixins(mainSources, mixinsJson)

	if (parsed < "1.19") {
		logger.lifecycle("Excluding JOML-only helpers below 1.19: {}", MIXIN_ONLY_JOML_HELPERS_BELOW_1_19)
		mainSources.exclude(MIXIN_ONLY_JOML_HELPERS_BELOW_1_19)
	}
	if (parsed < "1.18") {
		logger.lifecycle("Excluding record/pack helpers below 1.18: {}", MIXIN_ONLY_RECORDS_BELOW_1_18)
		mainSources.exclude(MIXIN_ONLY_RECORDS_BELOW_1_18)
	}

	if (parsed < "1.20.2") {
		afterEvaluate {
			the<JavaPluginExtension>().toolchain {
				languageVersion = JavaLanguageVersion.of(17)
			}
		}
	}

	val dropDevArtifacts = tasks.register("dropDevArtifacts") {
		group = "build"
		description = "Deletes dev jars so build/libs holds only shippable artifacts"
		outputs.upToDateWhen { false }
		mustRunAfter(tasks.named(loader.sourcesJarTask))
		if (loader == Loader.Forge) {
			mustRunAfter("reobfJar")
		}
		doLast {
			val devlibs = layout.buildDirectory.dir("devlibs").get().asFile

			if (devlibs.isDirectory) {
				delete(devlibs)
				logger.lifecycle("Removed dev artifact directory: devlibs/")
			}

			layout.buildDirectory.dir("libs").get().asFile
				.listFiles { file -> file.isFile && file.name.endsWith("-dev.jar") }
				?.forEach {
					delete(it)
					logger.lifecycle("Removed dev artifact: libs/{}", it.name)
				}
		}
	}
	tasks.named(loader.jarTask) { finalizedBy(dropDevArtifacts) }
	tasks.named(loader.sourcesJarTask) { finalizedBy(dropDevArtifacts) }

	tasks.register<Copy>("buildAndCollect") {
		group = "build"
		description = "Builds mod jars and copies results to `build/libs/{project}/`"
		val binaryTask = if (loader == Loader.Forge) "reobfJar" else loader.jarTask
		from(tasks.named<Jar>(binaryTask).flatMap { it.archiveFile })
		from(tasks.named<Jar>(loader.sourcesJarTask).flatMap { it.archiveFile })
		into(rootProject.layout.buildDirectory.dir("libs/${sc.current.project}"))
	}
}

@OptIn(StonecutterExperimentalAPI::class)
fun Project.lomkaAwFile(): File {
	val sc = this.sc
	return sc.process(
		rootProject.file("src/stonecutter/lomka.ct"),
		"build/processed/${sc.current.project}/aw/${sc.current.version}.accesswidener"
	).stripHashComments().also { stripUtf8Bom(it) }
}

@OptIn(StonecutterExperimentalAPI::class)
fun Project.lomkaAtFile(): File {
	val sc = this.sc
	return sc.process(
		rootProject.file("src/stonecutter/accesstransformer.ct"),
		"build/processed/${sc.current.project}/at/META-INF/accesstransformer.cfg"
	).stripHashComments().also { stripUtf8Bom(it) }
}

private fun stripUtf8Bom(file: File) {
	val bytes = file.readBytes()
	if (bytes.size >= 3 && bytes[0] == 0xEF.toByte() && bytes[1] == 0xBB.toByte() && bytes[2] == 0xBF.toByte()) {
		file.writeBytes(bytes.copyOfRange(3, bytes.size))
	}
}

private fun Project.excludeUnlistedMixins(mainSources: SourceDirectorySet, mixinsJson: File) {
	val listed = parseMixinNames(mixinsJson)
	val srcDir = rootProject.file("src/main/java")
	val packagePattern = Regex("package\\s+([\\w.]+)\\s*;")
	val excluded = mutableListOf<String>()

	srcDir.resolve(MIXIN_SOURCE_ROOT).walkTopDown().forEach { file ->
		if (!file.isFile || file.extension != "java") return@forEach
		val pkg = packagePattern.find(file.readText())?.groupValues?.get(1) ?: return@forEach
		val configName = "$pkg.${file.nameWithoutExtension}".removePrefix("lomka.starl.mixins.")
		if (configName !in listed) {
			excluded.add(file.toRelativeString(srcDir).replace('\\', '/'))
		}
	}

	if (excluded.isNotEmpty()) {
		logger.lifecycle("Excluding mixins absent from {}: {}", mixinsJson.name, excluded)
		mainSources.exclude(excluded)
	}
}

private fun parseMixinNames(configFile: File): Set<String> {
	val pattern = Regex("\"([a-z][a-z0-9_]*(?:\\.[a-z0-9_]+)*\\.[A-Z][\\w$]*)\"")
	return pattern.findAll(configFile.readText()).map { it.groupValues[1] }.toSet()
}
