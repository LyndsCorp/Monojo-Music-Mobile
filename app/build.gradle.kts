import java.awt.AlphaComposite
import java.awt.Color as AwtColor
import java.awt.Font
import java.awt.RenderingHints
import java.awt.image.BufferedImage
import javax.imageio.ImageIO

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.lyndscorp.monomusic"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.lyndscorp.monomusic"
        minSdk = 26
        targetSdk = 36
        versionCode = 1
        versionName = "1.0.0"

        vectorDrawables {
            useSupportLibrary = true
        }
    }

    buildFeatures {
        compose = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }

    sourceSets.getByName("main").res.srcDir(layout.buildDirectory.dir("generated/res/launcherIcons"))
}

// El icono fuente se coloca en app/icon.png (junto a este build.gradle.kts).
// Gradle genera las densidades clásicas y el icono adaptativo de Android 8+.
val launcherIconFile = layout.projectDirectory.file("icon.png")
val generatedLauncherIconsDir = layout.buildDirectory.dir("generated/res/launcherIcons")

val generateLauncherIcons = tasks.register("generateLauncherIcons") {
    inputs.file(launcherIconFile).optional()
    outputs.dir(generatedLauncherIconsDir)

    doLast {
        val outputRoot = generatedLauncherIconsDir.get().asFile
        outputRoot.deleteRecursively()
        outputRoot.mkdirs()

        val sourceFile = launcherIconFile.asFile
        val sourceImage = if (sourceFile.isFile) {
            ImageIO.read(sourceFile)
                ?: throw GradleException("app/icon.png no es una imagen PNG válida")
        } else {
            null
        }

        fun renderIcon(size: Int, adaptiveForeground: Boolean): BufferedImage {
            val image = BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB)
            val graphics = image.createGraphics()
            graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC)
            graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
            graphics.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY)

            if (adaptiveForeground) {
                graphics.composite = AlphaComposite.Clear
                graphics.fillRect(0, 0, size, size)
                graphics.composite = AlphaComposite.SrcOver
            } else {
                graphics.color = AwtColor(0xFF, 0xFF, 0xFF)
                graphics.fillRect(0, 0, size, size)
            }

            val maxDimension = if (adaptiveForeground) size * 2.0 / 3.0 else size.toDouble()
            if (sourceImage != null) {
                val scale = minOf(maxDimension / sourceImage.width, maxDimension / sourceImage.height)
                val drawWidth = (sourceImage.width * scale).toInt().coerceAtLeast(1)
                val drawHeight = (sourceImage.height * scale).toInt().coerceAtLeast(1)
                val left = (size - drawWidth) / 2
                val top = (size - drawHeight) / 2
                graphics.drawImage(sourceImage, left, top, drawWidth, drawHeight, null)
            } else {
                graphics.color = AwtColor(0x17, 0x15, 0x00)
                graphics.font = Font(Font.SANS_SERIF, Font.BOLD, (size * 0.66).toInt().coerceAtLeast(12))
                val mark = "♫"
                val metrics = graphics.fontMetrics
                val left = (size - metrics.stringWidth(mark)) / 2
                val top = (size - metrics.height) / 2 + metrics.ascent
                graphics.drawString(mark, left, top)
            }

            graphics.dispose()
            return image
        }

        val densityIcons = listOf(
            "mipmap-mdpi" to 48,
            "mipmap-hdpi" to 72,
            "mipmap-xhdpi" to 96,
            "mipmap-xxhdpi" to 144,
            "mipmap-xxxhdpi" to 192
        )
        densityIcons.forEach { (folder, size) ->
            val directory = outputRoot.resolve(folder).apply { mkdirs() }
            ImageIO.write(renderIcon(size, adaptiveForeground = false), "png", directory.resolve("ic_launcher.png"))
        }

        val adaptiveDirectory = outputRoot.resolve("mipmap-anydpi-v26").apply { mkdirs() }
        adaptiveDirectory.resolve("ic_launcher.xml").writeText(
            """<?xml version="1.0" encoding="utf-8"?>
<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">
    <background android:drawable="@color/monojo_icon_background" />
    <foreground android:drawable="@drawable/ic_launcher_foreground" />
</adaptive-icon>
""".trimIndent()
        )

        val foregroundDirectory = outputRoot.resolve("drawable-nodpi").apply { mkdirs() }
        ImageIO.write(
            renderIcon(432, adaptiveForeground = true),
            "png",
            foregroundDirectory.resolve("ic_launcher_foreground.png")
        )

        val valuesDirectory = outputRoot.resolve("values").apply { mkdirs() }
        valuesDirectory.resolve("launcher_icon_colors.xml").writeText(
            """<?xml version="1.0" encoding="utf-8"?>
<resources>
    <color name="monojo_icon_background">#FFFFFF</color>
</resources>
""".trimIndent()
        )
    }
}

tasks.named("preBuild").configure {
    dependsOn(generateLauncherIcons)
}

dependencies {
    implementation("androidx.core:core-ktx:1.17.0")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.9.4")
    implementation("androidx.activity:activity-compose:1.13.0")

    val composeBom = platform("androidx.compose:compose-bom:2025.11.00")
    implementation(composeBom)
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    debugImplementation("androidx.compose.ui:ui-tooling")

    implementation("androidx.media3:media3-exoplayer:1.11.1")
    implementation("androidx.media3:media3-session:1.11.1")
}
