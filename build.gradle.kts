plugins {
    java
    application
    id("org.javamodularity.moduleplugin") version "1.8.15"
    id("org.openjfx.javafxplugin") version "0.0.13"
    id("org.beryx.jlink") version "3.0.0"
}

group = "com.artmonra.dns"
version = "1.2.2"

repositories {
    mavenCentral()
}

val junitVersion = "5.12.1"

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(21)
    }
}

tasks.withType<JavaCompile> {
    options.encoding = "UTF-8"
}

application {
    mainModule.set("com.artmonra.dns.dnselectronicqueue")
    mainClass.set("com.artmonra.dns.dnselectronicqueue.Launcher")
}

javafx {
    version = "21.0.6"
    modules = listOf("javafx.controls", "javafx.fxml", "javafx.web")
}

dependencies {
    implementation("com.dlsc.formsfx:formsfx-core:11.6.0") {
        exclude(group = "org.openjfx")
    }
    implementation("org.kordamp.bootstrapfx:bootstrapfx-core:0.4.0")
    testImplementation("org.junit.jupiter:junit-jupiter-api:${junitVersion}")
    testRuntimeOnly("org.junit.jupiter:junit-jupiter-engine:${junitVersion}")
}

tasks.withType<Test> {
    useJUnitPlatform()
}

jlink {
    imageZip.set(layout.buildDirectory.file("distributions/AMR-DNS-EQ-${project.version}-${javafx.platform.classifier}.zip"))
    options.set(listOf(
        "--strip-debug",
        "--compress=2",
        "--no-header-files",
        "--no-man-pages"
        ))
    launcher {
        name = "By ArtMonRa for DNS EQ"
    }
    jpackage {
        imageName = "DNS Electronic Queue"
        installerName = "DNS Electronic Queue"
        installerType = "msi"
        appVersion = project.version.toString()
        vendor = "ArtMonRa"

        installerOptions = listOf(
            "--name", "DNS Electronic queue",
            "--win-menu",
            "--win-shortcut",
            "--win-dir-chooser",
            "--win-upgrade-uuid", "b99af877-7fce-48fa-b8e4-6d2fc8258822"
        )

        icon = layout.projectDirectory.file("src/main/resources/icon.ico").asFile.absolutePath
    }
}
