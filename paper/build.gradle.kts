plugins {
    java
}

group = "me.stellarletter"
version = "1.1.0"
base {
    archivesName = "TinyMOTD-Paper"
}

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(25)
    }
}

repositories {
    // Paper API 26.4（对应 Minecraft 26.4；Paper 26.4 目前仍是 alpha）
    maven { url = uri("https://repo.papermc.io/repository/maven-public/") }
    mavenCentral()
}

dependencies {
    compileOnly("io.papermc.paper:paper-api:26.4.build.71-alpha")
    // Paper API 只在运行时由服务端提供；测试时需要它带的 Adventure 等类
    testImplementation("io.papermc.paper:paper-api:26.4.build.71-alpha")

    testImplementation("org.junit.jupiter:junit-jupiter:5.11.4")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher:1.11.4")
}

// 复用父工程里与 Minecraft/Fabric 无关的纯 Java 类（配置、解析、占位符、图标）。
sourceSets {
    main {
        java {
            srcDir("../src/main/java")
            exclude(
                "me/stellarletter/tinymotd/TinyMOTD.java",
                "me/stellarletter/tinymotd/TinyMOTDCommands.java",
                "me/stellarletter/tinymotd/MotdComponent.java",
                "me/stellarletter/tinymotd/mixin/**"
            )
        }
    }
}

tasks.withType<JavaCompile>().configureEach {
    options.encoding = "UTF-8"
    options.release = 25
}

tasks.test {
    useJUnitPlatform()
    testLogging {
        events("passed", "failed", "skipped")
    }
}

tasks.processResources {
    val props = mapOf("version" to project.version.toString())
    inputs.properties(props)
    filesMatching("plugin.yml") {
        expand(props)
    }
}
