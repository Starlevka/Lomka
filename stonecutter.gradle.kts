@file:OptIn(dev.kikugie.stonecutter.StonecutterExperimentalAPI::class)

import java.util.concurrent.TimeUnit

plugins {
	alias(libs.plugins.stonecutter)
	alias(libs.plugins.fabric.loom).apply(false)
	alias(libs.plugins.fabric.loom.remap).apply(false)
}

stonecutter active file(".sc_active_version")

tasks.register("runActiveClient") {
	group = "stonecutter"
	description = "Run client of the active Stonecutter version"
	dependsOn(stonecutter.current!!.project + ":runClient")
}

tasks.register("runActiveServer") {
	group = "stonecutter"
	description = "Run server of the active Stonecutter version"
	dependsOn(stonecutter.current!!.project + ":runServer")
}

tasks.register("runClientAll") {
	group = "verification"
	description = "Run every configured client variant sequentially, stopping on the first crash"
	doLast {
		val variants = rootProject.subprojects
			.filter { it != rootProject && it.tasks.findByName("runClient") != null }
			.map { it.path.removePrefix(":") }

		if (variants.isEmpty()) {
			throw GradleException("No Stonecutter client variants found")
		}

		val timeoutSeconds = providers.gradleProperty("lomkaRunClientAllTimeoutSeconds")
			.orNull?.toLongOrNull() ?: 50L
		if (timeoutSeconds <= 0L) {
			throw GradleException("lomkaRunClientAllTimeoutSeconds must be positive")
		}

		val windows = System.getProperty("os.name").startsWith("Windows", ignoreCase = true)
		val wrapper = rootProject.layout.projectDirectory
			.file(if (windows) "gradlew.bat" else "gradlew")
			.asFile
		val dryRun = providers.gradleProperty("lomkaRunClientAllDryRun").isPresent

		fun stop(process: Process) {
			process.descendants().toList().forEach { it.destroy() }
			process.destroy()
			if (!process.waitFor(40, TimeUnit.SECONDS)) {
				process.descendants().toList().forEach { it.destroyForcibly() }
				process.destroyForcibly()
			}
		}

		variants.forEachIndexed { index, variant ->
			logger.lifecycle("[runClientAll] ${index + 1}/${variants.size}: $variant")
			val arguments = listOf("--no-daemon", "--console=plain", ":$variant:runClient")
			if (dryRun) {
				logger.lifecycle("[runClientAll] dry run: ${wrapper.absolutePath} ${arguments.joinToString(" ")}")
				return@forEachIndexed
			}

			val command = if (windows) {
				listOf("cmd.exe", "/c", wrapper.absolutePath) + arguments
			} else {
				listOf(wrapper.absolutePath) + arguments
			}
			val process = ProcessBuilder(command)
				.directory(rootProject.projectDir)
				.inheritIO()
				.start()
			var finished = false
			try {
				finished = process.waitFor(timeoutSeconds, TimeUnit.SECONDS)
				if (!finished) {
					logger.lifecycle("[runClientAll] $variant reached the ${timeoutSeconds}s limit; stopping client")
					stop(process)
				} else if (process.exitValue() != 0) {
					throw GradleException("[runClientAll] $variant crashed with exit code ${process.exitValue()}")
				} else {
					logger.lifecycle("[runClientAll] $variant exited cleanly")
				}
			} finally {
				if (!finished && process.isAlive) {
					stop(process)
				}
			}
		}
	}
}

stonecutter parameters {
	swaps["mod_version"] = "\"${properties.get<String>("mod.version")}\";"
	swaps["mod_id"] = "\"${properties.get<String>("mod.id")}\";"
	swaps["mod_name"] = "\"${properties.get<String>("mod.name")}\";"
	swaps["mod_group"] = "\"${properties.get<String>("mod.group")}\";"
	swaps["minecraft"] = "\"${current.version}\";"
	constants["release"] = properties.get<String>("mod.id") == "lomka"

	val lomkaLoader = current.project.substringAfterLast('-')
	constants["fabric"] = lomkaLoader == "fabric"
	constants["forge"] = lomkaLoader == "forge"
	constants["neoforge"] = lomkaLoader == "neoforge"

	replacements.string(current.parsed >= "1.21.11") {
		replace("ResourceLocation", "Identifier")
		replace("location()", "identifier()")
	}
	replacements.string(current.parsed < "1.21.11") {
		replace("net.minecraft.client.renderer.rendertype.RenderType", "net.minecraft.client.renderer.RenderType")
	}
	// ChunkStatus moved *into* a `status` subpackage in 1.21; below that it sits directly in
	// `world.level.chunk`, on both 1.16.5 and 1.18.2 as well as 1.19.2/1.20.1.
	replacements.string(current.parsed < "1.21") {
		replace("net.minecraft.world.level.chunk.status.ChunkStatus", "net.minecraft.world.level.chunk.ChunkStatus")
	}
	replacements.string(current.parsed < "1.21.6") {
		replace("com.mojang.blaze3d.opengl.GlStateManager", "com.mojang.blaze3d.platform.GlStateManager")
	}
	replacements.string(current.parsed >= "26.1") {
		replace("net.minecraft.client.resources.model.AtlasManager", "net.minecraft.client.resources.model.sprite.AtlasManager")
		replace("net.minecraft.client.resources.model.Material", "net.minecraft.client.resources.model.sprite.Material")
	}
	replacements.string(current.parsed >= "26.3") {
		replace("com.mojang.blaze3d.buffers.GpuBuffer", "com.mojang.renderpearl.api.buffers.GpuBuffer")
		replace("com.mojang.blaze3d.textures.GpuTexture", "com.mojang.renderpearl.api.textures.GpuTexture")
		replace("com.mojang.blaze3d.textures.GpuTextureView", "com.mojang.renderpearl.api.textures.GpuTextureView")
		replace("com.mojang.blaze3d.GpuFormat", "com.mojang.renderpearl.api.GpuFormat")
		replace("com.mojang.blaze3d.systems.CommandEncoder", "com.mojang.renderpearl.api.commands.CommandEncoder")
		replace("com.mojang.blaze3d.systems.RenderPass", "com.mojang.renderpearl.api.commands.RenderPass")
		replace("com.mojang.blaze3d.systems.GpuDevice", "com.mojang.renderpearl.api.device.GpuDevice")
		replace("com.mojang.blaze3d.opengl.GlProgram", "com.mojang.renderpearl.backend.opengl.GlProgram")
		replace("com.mojang.blaze3d.opengl.GlStateManager", "com.mojang.renderpearl.backend.opengl.GlStateManager")
		replace("com.mojang.blaze3d.opengl.Uniform", "com.mojang.renderpearl.backend.opengl.Uniform")
		replace("com.mojang.blaze3d.vulkan.VulkanDevice", "com.mojang.renderpearl.backend.vulkan.VulkanDevice")
		replace("com.mojang.blaze3d.vulkan.VulkanGpuBuffer", "com.mojang.renderpearl.backend.vulkan.VulkanGpuBuffer")
		replace("com.mojang.blaze3d.vulkan.VulkanUtils", "com.mojang.renderpearl.backend.vulkan.VulkanUtils")
	}
	replacements.string(current.parsed >= "26.3" && current.parsed < "26.4") {
		replace("com.mojang.blaze3d.vertex.VertexFormatElement", "com.mojang.renderpearl.api.vertex.VertexFormatElement")
		replace("com.mojang.blaze3d.vertex.VertexFormat", "com.mojang.renderpearl.api.vertex.VertexFormat")
	}
}

tasks.register("buildAllVariants") {
	group = "build"
	description = "Build all Stonecutter variants"
	dependsOn(stonecutter.tasks.named("buildAndCollect"))
}

stonecutter.tasks.order("buildAndCollect")

val lomkaLicenseHeader = """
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
""".trimIndent()

val lomkaJavaSources = listOf(
	layout.projectDirectory.dir("src/main/java").asFile,
	layout.projectDirectory.dir("src-legacy/main/java").asFile
)

val lomkaPreprocessorOpeners = listOf("//\$", "//?", "/*?")

tasks.register("licenseHeaders") {
	group = "build"
	description = "Adds or rewrites the Lomka license header on every Java source."
	doLast {
		var updated = 0
		lomkaJavaSources.forEach { root ->
			root.walkTopDown()
			.filter { it.isFile && it.extension == "java" }
			.forEach { file ->
				val text = file.readText(Charsets.UTF_8).replace("\r\n", "\n")
				if (text.startsWith(lomkaLicenseHeader)) return@forEach
				var rest = text
				if (rest.startsWith("/*")) {
					val end = rest.indexOf("*/")
					if (end > 0 && rest.substring(0, end).contains("SPDX-License-Identifier")) {
						rest = rest.substring(end + 2).trimStart('\n')
					}
				}
				val opener = rest.lineSequence().firstOrNull { line ->
					val trimmed = line.trim()
					lomkaPreprocessorOpeners.any { trimmed.startsWith(it) }
				}
				val gated = opener != null && opener.trim().startsWith("//")
				val body = if (gated) {
					if (rest.removePrefix(opener).trimStart('\n').startsWith(lomkaLicenseHeader)) {
						return@forEach
					}
					opener + "\n\n" + lomkaLicenseHeader + "\n\n" + rest.removePrefix(opener).trimStart('\n')
				} else {
					lomkaLicenseHeader + "\n\n" + rest
				}
				file.writeText(body, Charsets.UTF_8)
				updated++
			}
		}
		if (updated > 0) {
			println("Lomka license header written to $updated file(s)")
		}
	}
}
