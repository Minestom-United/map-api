plugins {
    `java-library`
    alias(libs.plugins.publish)
}

group = "dev.minestom-united"
version = "1.0.0-SNAPSHOT"
description = "The Minestom Map API (Framebuffer and friends), restored as a standalone library"

repositories {
    mavenCentral()
}

dependencies {
    // MapDataPacket appears in the public API (preparePacket), so Minestom is an api dependency.
    api(libs.minestom)
    api(libs.jetbrainsAnnotations)
    implementation(libs.slf4j)

    testImplementation(platform(libs.junit.bom))
    testImplementation(libs.junit.jupiter)
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

java {
    toolchain.languageVersion = JavaLanguageVersion.of(25)
    withSourcesJar()
    // No withJavadocJar(): with the vanniktech publish plugin that makes
    // publishToMavenLocal fail Gradle's implicit-dependency validation
    // (generateMetadataFileForMavenPublication -> plainJavadocJar).
    // Matches Minestom-United's other libraries (codec, invoke), sources jar only.
}

tasks.test {
    useJUnitPlatform()
}

val isSnapshot = version.toString().endsWith("-SNAPSHOT")

mavenPublishing {
    publishToMavenCentral()
    signAllPublications()

    pom {
        name = project.name
        description = project.description
        url = "https://github.com/Minestom-United/map-api"

        licenses {
            license {
                name = "MIT"
                url = "https://github.com/Minestom-United/map-api/blob/main/LICENSE"
            }
        }

        developers {
            developer {
                id = "Foxikle"
                url = "https://github.com/Foxikle"
            }

            developer {
                id = "TropicalShadow"
                url = "https://github.com/TropicalShadow"
            }

            developer {
                id = "Webhead1104"
                url = "https://github.com/Webhead1104"
            }
        }

        issueManagement {
            system = "Github"
            url = "https://github.com/Minestom-United/map-api/issues"
        }

        scm {
            url = "https://github.com/Minestom-United/map-api"
            connection = "scm:git:git://github.com/Minestom-United/map-api.git"
            developerConnection = "scm:git:git@github.com:Minestom-United/map-api.git"
        }
    }
}

publishing {
    repositories {
        maven {
            name = "MinestomUnitedRepository"
            url = uri(
                if (isSnapshot)
                    "https://repo.minestom-united.dev/snapshots"
                else "https://repo.minestom-united.dev/releases"
            )
            credentials {
                username = providers.gradleProperty("MinestomUnitedRepositoryUsername")
                    .orElse(providers.environmentVariable("REPO_USERNAME")).orNull
                password = providers.gradleProperty("MinestomUnitedRepositoryPassword")
                    .orElse(providers.environmentVariable("REPO_PASSWORD")).orNull
            }
        }
    }
}
