import org.jetbrains.kotlin.gradle.tasks.KotlinCompile
import java.io.ByteArrayOutputStream

plugins {
  kotlin("jvm") version "2.5.0"
}

repositories {
  mavenCentral()
  maven { url = uri("https://jitpack.io") }
}

dependencies {
  fun klite(module: String) = "com.github.keksworks.klite:klite-$module:2.2.0"
  implementation(klite("server"))
  implementation(klite("json"))
  implementation(klite("i18n"))
  implementation(klite("jdbc"))
  implementation(klite("slf4j"))
  implementation(klite("oauth"))
  implementation(klite("email"))
  implementation(klite("ai"))
  implementation(klite("jobs"))
  implementation("org.postgresql:postgresql:42.7.15")

  testImplementation(klite("jdbc-test"))
  testImplementation("org.junit.jupiter:junit-jupiter:6.1.3")
  testRuntimeOnly("org.junit.jupiter:junit-jupiter-engine:6.1.3")
  testRuntimeOnly("org.junit.platform:junit-platform-launcher:6.1.3")
  testImplementation("ch.tutteli.atrium:atrium-fluent:1.3.0")
  testImplementation("io.mockk:mockk:1.14.13")
  testImplementation("com.codeborne:selenide:7.19.4")
}

java {
  toolchain {
    languageVersion.set(JavaLanguageVersion.of(25))
  }
}

sourceSets {
  main {
    kotlin.setSrcDirs(listOf("src"))
    resources.setSrcDirs(listOf("src", "db", "ui/i18n")).exclude("**/*.kt")
  }
  test {
    kotlin.setSrcDirs(listOf("test"))
    resources.setSrcDirs(listOf("test")).exclude("**/*.kt")
  }
}

fun Test.commonTestConfig() {
  workingDir(rootDir)
  useJUnitPlatform()
  jvmArgs("-DENV=test", "--add-opens=java.base/java.lang=ALL-UNNAMED", "-XX:-OmitStackTraceInFastThrow")
}

tasks.test {
  commonTestConfig()
  exclude("**/e2e/**")
}

tasks.register<Test>("e2eTest") {
  commonTestConfig()
  forkEvery = 1
  testClassesDirs = sourceSets.test.get().output.classesDirs
  classpath = sourceSets.test.get().runtimeClasspath
  include("**/e2e/**")
  if (project.hasProperty("ci")) {
    println("Using headless Chrome for e2e tests in CI")
    systemProperties["selenide.headless"] = "true"
    systemProperties["chromeoptions.args"] = "--headless,--no-sandbox"
    systemProperties["buildUI"] = "false"
  }
  shouldRunAfter(tasks.test)
}

tasks.check {
  dependsOn(tasks.named("e2eTest"))
}

tasks.withType<KotlinCompile> {
  compilerOptions {
    freeCompilerArgs.add("-Xcompanion-blocks")
    if (System.getProperty("user.name") != "root") finalizedBy("types.ts")
  }
}

tasks.register<Copy>("deps") {
  into("$buildDir/libs/deps")
  from(configurations.runtimeClasspath)
}

val mainClassName = "LauncherKt"

tasks.jar {
  dependsOn("deps")
  doFirst {
    manifest {
      attributes(mapOf(
        "Main-Class" to mainClassName,
        "Class-Path" to File("$buildDir/libs/deps").listFiles()?.joinToString(" ") { "deps/${it.name}"}
      ))
    }
  }
}

tasks.register<JavaExec>("run") {
  workingDir(rootDir)
  jvmArgs("--add-exports=java.base/sun.net.www=ALL-UNNAMED")
  mainClass.set(mainClassName)
  classpath = sourceSets.main.get().runtimeClasspath
}

tasks.register<JavaExec>("types.ts") {
  dependsOn("classes")
  mainClass.set("klite.json.TSGenerator")
  classpath = sourceSets.main.get().runtimeClasspath
  args("${project.buildDir}/classes/kotlin/main")
  standardOutput = ByteArrayOutputStream()
  doLast {
    project.file("ui/src/api/types.ts").writeText("""
      export type Entity<T extends Entity<T>> = {id: Id<T>}
      """.trimIndent() + "\n\n" + standardOutput.toString().replace("TSID", "Id"))
  }
}
