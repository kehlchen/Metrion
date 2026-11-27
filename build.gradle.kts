plugins {
    java
}

group = "dev.kehlchen.metrion"
version = "0.4.0"

java {
    toolchain.languageVersion.set(JavaLanguageVersion.of(25))
}

repositories {
    mavenCentral()
    maven("https://repo.papermc.io/repository/maven-public/") {
        name = "papermc"
    }
}

dependencies {
    // Exact build, never "+": a range would also match alpha/beta builds. See docs/analyse.md section 5.1.
    compileOnly("io.papermc.paper:paper-api:26.3.build.252-stable")

    testImplementation(platform("org.junit:junit-bom:5.12.2"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
    // The server bundles its own SQLite driver at runtime; tests need one on the classpath.
    testRuntimeOnly("org.xerial:sqlite-jdbc:3.49.1.0")
}

tasks {
    withType<JavaCompile>().configureEach {
        options.encoding = "UTF-8"
        options.release.set(25)
    }
    processResources {
        val props = mapOf("version" to project.version)
        inputs.properties(props)
        filesMatching("plugin.yml") { expand(props) }
    }
    test {
        useJUnitPlatform()
    }
}
