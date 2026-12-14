import org.gradle.language.jvm.tasks.ProcessResources

plugins {
	alias(libs.plugins.neoforge.moddev)
}

lomkaPlatform(Loader.NeoForge)

val atFile = lomkaAtFile()

neoForge {
	version = prop("deps.neoforge")
	accessTransformers.from(atFile)

	runs {
		create("client") {
			client()
		}
		create("server") {
			server()
		}
	}

	mods {
		create("lomka") {
			sourceSet(sourceSets["main"])
		}
	}
}

sourceSets["main"].resources.srcDir(atFile.parentFile.parentFile)

tasks.named<ProcessResources>("processResources") {
	exclude("aw/**")
}

repositories {
	mavenCentral()
}

dependencies {
    if (sc.current.parsed >= "1.21.4") {
        compileOnly("io.github.llamalad7:mixinextras-neoforge:0.5.3")
    }
	if (sc.current.parsed < "1.21.11") {
		compileOnly("org.jspecify:jspecify:1.0.0")
	}
}
