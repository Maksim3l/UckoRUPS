import java.util.Properties
import javax.inject.Inject

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.google.services)
}

android {
    namespace = "si.uckoquiz.app"
    compileSdk {
        version = release(37)
    }

    sourceSets {
        getByName("main") {
            assets.srcDir("../content")
        }
    }

    defaultConfig {
        applicationId = "si.uckoquiz.app"
        minSdk = 26
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            optimization {
                enable = true
                packageScope = setOf("androidx.**", "kotlin.**", "kotlinx.**")
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    androidResources {
        // Matfab's exported project keeps its imported resources in .godot/, which the default pattern drops
        // (it ignores every name starting with a dot). Same list as Godot's own Android build template.
        ignoreAssetsPattern = "!.svn:!.git:!.gitignore:!.ds_store:!*.scc:<dir>_*:!CVS:!thumbs.db:!picasa.ini:!*~"
    }
    buildFeatures {
        compose = true
        buildConfig = true // BuildConfig.DEBUG za razvijalski način v nastavitvah
    }
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    testImplementation(libs.junit)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.auth)
    implementation(libs.firebase.firestore)
    implementation(libs.kotlinx.coroutines.play.services)
    testImplementation(libs.org.json)
    implementation(libs.androidx.work.runtime)
    implementation(libs.godot)
}

/*
 * Matfab levels run inside Učko through the Godot library (games/matfab/MatfabActivity.kt).
 * This task exports the Matfab project with Godot and puts the exported files in the APK assets;
 * Učko keeps no copy of Matfab. Paths come from local.properties:
 *   matfab.dir = folder of the Matfab repository (default: ../mat-fab next to this repository)
 *   godot.bin  = Godot 4.7 executable (default: GODOT_BIN, then `godot` on PATH)
 * Without the Matfab folder the export is skipped and the Matfab game says it is not bundled.
 */
abstract class ExportMatfabTask : DefaultTask() {
    @get:Input abstract val godot: Property<String>
    @get:Internal abstract val matfabDir: DirectoryProperty
    @get:InputFiles @get:PathSensitive(PathSensitivity.RELATIVE) abstract val matfabSources: ConfigurableFileCollection
    @get:OutputDirectory abstract val outputDir: DirectoryProperty
    @get:Inject abstract val exec: ExecOperations
    @get:Inject abstract val files: FileSystemOperations
    @get:Inject abstract val archives: ArchiveOperations

    @TaskAction
    fun export() {
        val project = matfabDir.get().asFile
        val out = outputDir.get().asFile
        files.delete { delete(out) }
        out.mkdirs()
        if (!project.resolve("project.godot").isFile) {
            logger.warn("Matfab not found at $project; the Matfab game will not be bundled.")
            return
        }
        val pack = temporaryDir.resolve("matfab.zip")
        exec.exec {
            commandLine(godot.get(), "--headless", "--path", project.absolutePath, "--export-pack", "Android", pack.absolutePath)
        }
        files.sync {
            from(archives.zipTree(pack))
            into(out)
        }
    }
}

val localProperties = Properties().apply {
    rootProject.file("local.properties").takeIf { it.isFile }?.inputStream()?.use { load(it) }
}
val matfabProjectDir = rootProject.layout.projectDirectory.dir(
    localProperties.getProperty("matfab.dir") ?: "../mat-fab"
)
val exportMatfab = tasks.register<ExportMatfabTask>("exportMatfab") {
    godot.set(localProperties.getProperty("godot.bin") ?: System.getenv("GODOT_BIN") ?: "godot")
    matfabDir.set(matfabProjectDir)
    matfabSources.from(fileTree(matfabProjectDir) {
        exclude(".godot/**", "build/**", "tests/**", ".git/**")
    })
}

// ContentValidationTest and MatfabTest check lesson level ids and the Level API version against this Matfab checkout.
tasks.withType<Test>().configureEach {
    systemProperty("matfab.dir", matfabProjectDir.asFile.absolutePath)
    inputs.files(matfabProjectDir.dir("data/levels"), matfabProjectDir.file("game/level_api.gd"))
        .withPropertyName("matfabLevelApi")
        .optional()
}

androidComponents {
    onVariants { variant ->
        variant.sources.assets?.addGeneratedSourceDirectory(exportMatfab, ExportMatfabTask::outputDir)
    }
}