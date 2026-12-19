import org.jetbrains.compose.desktop.application.dsl.TargetFormat

plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.compose.multiplatform)
}

dependencies {
    implementation(compose.desktop.currentOs)
    implementation(compose.material3)
    implementation(compose.materialIconsExtended)

    implementation(projects.shared.core)
    implementation(projects.shared.network)
    implementation(projects.shared.player)
    implementation(projects.shared.radio)

    implementation(libs.kotlin.coroutines)
    implementation(libs.kotlin.coroutines.swing)
    implementation(libs.kotlin.immutable)

    implementation(libs.dbus.core)
    implementation(libs.dbus.transport.jnr)
    runtimeOnly(libs.slf4j.simple)

    testImplementation(kotlin("test"))
}

kotlin {
    jvmToolchain(libs.versions.jvm.get().toInt())
}

tasks.processResources {
    val version = project.version.toString()
    inputs.property("stylusVersion", version)
    filesMatching("stylus-version.properties") {
        expand("version" to version)
    }
}

tasks.test {
    systemProperty("stylus.version", project.version.toString())
}

compose.desktop {
    application {
        mainClass = "app.stylus.desktop.MainKt"

        nativeDistributions {
            targetFormats(TargetFormat.Deb, TargetFormat.Msi)
            packageName = "Stylus"
            packageVersion = project.version.toString()
            description = "Stylus personal music player"
            vendor = "Stylus contributors"
            copyright = "GPL-3.0"

            // dbus-java authenticates with the EXTERNAL SASL mechanism, which
            // lives in the jdk.security.auth module and is not part of the
            // default jpackage runtime image.
            modules("jdk.security.auth")

            linux {
                iconFile.set(project.file("icons/icon.png"))
            }

            windows {
                iconFile.set(project.file("icons/icon.ico"))
            }
        }
    }
}
