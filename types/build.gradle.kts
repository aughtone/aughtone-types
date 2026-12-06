import org.jetbrains.kotlin.gradle.ExperimentalKotlinGradlePluginApi
import org.jetbrains.kotlin.gradle.ExperimentalWasmDsl
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.targets.js.webpack.KotlinWebpackConfig
import org.jetbrains.kotlin.gradle.tasks.KotlinCompileCommon

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.multiplatformLibrary)
    alias(libs.plugins.kotlinSerialization)
    alias(libs.plugins.vanniktech.mavenPublish)
}

// Ships this library's agent skill in every sources jar, where a consumer's tooling reads it. The skill is
// written at src/commonMain/skills/<name>/, a directory beside the source that no sources jar picks up by
// itself, and lands at commonMain/skills/<name>/ in each: the root and every per-target jar.
tasks.withType<Zip>()
    .matching { it.name == "sourcesJar" || it.name.endsWith("SourcesJar") }
    .configureEach {
        from("src/commonMain/skills") {
            include("*/SKILL.md", "*/references/**", "*/assets/**")
            into("commonMain/skills")
        }
    }

group = libs.versions.group.get()
version = libs.versions.versionName.get()

//noinspection WrongGradleMethod
kotlin {
    jvmToolchain(17)

    jvm()

    android {
        namespace = libs.versions.namespace.get()
        compileSdk {
            version = release(libs.versions.android.compileSdk.get().toInt()) {
                minorApiLevel = libs.versions.android.compileSdkMinor.get().toInt()
            }
        }
        minSdk = libs.versions.android.minSdk.get().toInt()

        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_17)
        }
    }

    // See: https://kotlinlang.org/docs/js-project-setup.html
    js {
        browser {
            generateTypeScriptDefinitions()
            webpackTask {
                output.libraryTarget = "commonjs2"
            }
        }
        useEsModules() // Enables ES2015 modules
    }
    @OptIn(ExperimentalWasmDsl::class)
    wasmJs {
        browser {
            val rootDirPath = project.rootDir.path
            val projectDirPath = project.projectDir.path
            commonWebpackConfig {
                devServer = (devServer ?: KotlinWebpackConfig.DevServer()).apply {
                    static = (static ?: mutableListOf()).apply {
                        // Serve sources to debug inside browser
                        add(rootDirPath)
                        add(projectDirPath)
                    }
                }
            }
        }
    }
    listOf(
        iosX64(),
        iosArm64(),
        iosSimulatorArm64()
    ).forEach { iosTarget ->
        iosTarget.binaries.framework {
            baseName = "AOTypesKit"
            isStatic = true
            binaryOption(
                "bundleId",
                libs.versions.namespace.get()
            )
            binaryOption(
                "bundleShortVersionString",
                libs.versions.versionName.get()
            )
        }
    }

    // Linux has no system CLDR, so its display names come from a bundled table
    // (see docs/knowledge/research/delivering-display-names-where-the-platform-has-no-cldr.md).
    linuxX64()
    linuxArm64()

    // Native Windows. Its locale API names a locale only in the user's interface language, so it
    // takes its display names from the same bundled table as Linux, and the rest from Windows itself.
    mingwX64()

    // Native macOS, for command-line tools and native desktop apps. It shares appleMain with iOS, so it
    // takes the platform's own locale and currency data and needs no code of its own.
    macosArm64()

    // The default hierarchy, plus one source set for the targets that answer display names from the
    // bundled table: Linux and Windows. The table is large, so it must not reach commonMain, where
    // every artifact would carry it.
    @OptIn(ExperimentalKotlinGradlePluginApi::class)
    applyDefaultHierarchyTemplate {
        common {
            group("native") {
                group("bundledNames") {
                    withLinux()
                    withMingw()
                }
            }
        }
    }

    sourceSets {
        val wasmJsMain by getting {
            dependencies {
                implementation(libs.kotlin.browser)
            }
        }
        val commonMain by getting {
            dependencies {
                api(libs.kotlinx.datetime)
                api(libs.kotlinx.serialization.json)
            }
        }
        // ICU's likely-subtags data, to check the region-script table against. Test only: it never
        // reaches the published artifact.
        jvmTest.dependencies {
            implementation(libs.icu4j)
        }
        val commonTest by getting {
            dependencies {
                implementation(libs.kotlin.test)
                implementation(libs.bignum)
            }
        }
    }

    compilerOptions {
        // XXX Activate when this is resolved:
        //  https://youtrack.jetbrains.com/issue/KT-57847/Move-common-for-all-the-backends-module-name-compiler-option-to-the-KotlinCommonCompilerOptions
        // moduleName = "io.github.aughtone.types"
    }
    // XXX Remove when the above is resolved. This is a workaround.
    //  https://youtrack.jetbrains.com/issue/KT-66568/w-KLIB-resolver-The-same-uniquename...-found-in-more-than-one-library

    metadata {
        compilations.all {
            val compilationName = rootProject.name
            compileTaskProvider.configure {
                if (this is KotlinCompileCommon) {
                    moduleName = "${project.group}:${project.name}_$compilationName"
                }
            }
        }
    }
}

// The locale-snapshot parity test reads docs/reference/supported_languages.json through file I/O,
// so Gradle cannot see it. Without this the task stays UP-TO-DATE when only the snapshot changes and
// the drift it exists to catch goes unreported.
tasks.named<Test>("jvmTest") {
    inputs.file(rootProject.file("docs/reference/supported_languages.json"))
        .withPropertyName("localeSnapshot")
        .withPathSensitivity(PathSensitivity.RELATIVE)
}

mavenPublishing {
    publishToMavenCentral(automaticRelease = true)

    val hasInMemoryKey = project.hasProperty("signingInMemoryKey") ||
            project.hasProperty("signingInMemoryKeyId") ||
            project.hasProperty("signing.gnupg.keyName")

    if (hasInMemoryKey && !project.hasProperty("skip-signing")) {
        signAllPublications()
    }

    coordinates(group.toString(), "types", version.toString())

    pom {
        name = "Aught One Types"
        description = "A library of reusable types."
        inceptionYear = "2025"
        url = "https://github.com/aughtone/aughtone-types"
        licenses {
            license {
                name = "The Apache License, Version 2.0"
                url = "https://www.apache.org/licenses/LICENSE-2.0"
                distribution = "https://www.apache.org/licenses/LICENSE-2.0.txt"
            }
        }
        developers {
            developer {
                id = "bpappin"
                name = "bpappin"
                url = "https://github.com/bpappin"
            }
        }
        scm {
            url = "https://github.com/aughtone/aughtone-types"
            connection = "https://github.com/aughtone/aughtone-types.git"
            developerConnection = "git@github.com:aughtone/aughtone-types.git"
        }
    }
}
