import org.jreleaser.model.Active

plugins {
	java
	jacoco
	checkstyle
	`maven-publish`
	id("com.diffplug.spotless") version "7.0.4"
	id("org.sonarqube") version "6.2.0.5505"
	id("com.github.ben-manes.versions") version "0.52.0"
	id("org.jreleaser") version "1.26.0"
	id("org.gradlex.extra-java-module-info") version "1.13"
    id("com.adarshr.test-logger") version "4.0.0"
}

plugins.withType<JavaPlugin>().configureEach {
	configure<JavaPluginExtension> {
		modularity.inferModulePath.set(true)
	}
}

group = "org.junit-pioneer"
description = "JUnit Framework Extension Pack"

val experimentalJavaVersion : String? by project
val experimentalBuild: Boolean = experimentalJavaVersion?.isNotEmpty() ?: false
val releaseBuild : Boolean = project.version != "unspecified"

val targetJavaVersion = JavaVersion.VERSION_17

java {
	if (experimentalBuild) {
		toolchain {
			languageVersion.set(JavaLanguageVersion.of(experimentalJavaVersion!!))
		}
	} else {
		sourceCompatibility = targetJavaVersion
	}
	withJavadocJar()
	withSourcesJar()
}

repositories {
	mavenCentral()
}

val junitVersion : String by project
val jacksonVersion: String = "3.1.2"
val assertjVersion: String = "3.27.7"
val jimfsVersion: String = "1.3.0"
val jakartaValidationVersion: String = "3.1.0"

dependencies {
	implementation(platform("org.junit:junit-bom:$junitVersion"))

	implementation("org.junit.jupiter:junit-jupiter-api")
	implementation("org.junit.jupiter:junit-jupiter-params")
	implementation("org.junit.platform:junit-platform-launcher")
	compileOnly("tools.jackson.core:jackson-databind:$jacksonVersion")
	compileOnly("jakarta.validation:jakarta.validation-api:$jakartaValidationVersion")

	testImplementation("org.junit.jupiter:junit-jupiter-engine")
	testImplementation("org.junit.platform:junit-platform-testkit")
	testImplementation("tools.jackson.core:jackson-databind:$jacksonVersion")
	testImplementation("jakarta.validation:jakarta.validation-api:$jakartaValidationVersion")

	testImplementation("org.assertj:assertj-core:$assertjVersion")
	testImplementation("org.mockito:mockito-core:5.23.0")
	testImplementation("com.google.jimfs:jimfs:$jimfsVersion")
	testImplementation("nl.jqno.equalsverifier:equalsverifier:3.19.4")
}

spotless {
	val headerFile = file(".infra/spotless/eclipse-public-license-2.0.java")

	java {
		licenseHeaderFile(headerFile, "(package|import) ")
		importOrderFile(file(".infra/eclipse/junit-eclipse.importorder"))
		eclipse().configFile(".infra/eclipse/junit-eclipse-formatter-settings.xml")

		trimTrailingWhitespace()
		endWithNewline()
	}
}

checkstyle {
	toolVersion = "10.18.2"
	configDirectory.set(rootProject.file(".infra/checkstyle"))
}

jacoco {
	toolVersion = "0.8.12"
}

sonar {
	// If you want to use this locally a sonarLogin has to be provided, either via Username and Password
	// or via token, https://docs.sonarqube.org/latest/analysis/analysis-parameters/
	properties {
		// Default properties if somebody wants to execute it locally
		property("sonar.projectKey", "junit-pioneer_junit-pioneer") // needs to be changed
		property("sonar.organization", "junit-pioneer-xp") // needs to be changed
		property("sonar.host.url", "https://sonarcloud.io")
	}
}

publishing {
	publications {
		create<MavenPublication>("maven") {
			from(components["java"])

			// additional pom content
			pom {
				name.set(project.name)
				description.set(project.description)
				url.set("https://junit-pioneer.org/")

				licenses {
					license {
						name.set("Eclipse Public License v2.0")
						url.set("https://www.eclipse.org/legal/epl-v20.html")
					}
				}

				scm {
					url.set("https://github.com/junit-pioneer/junit-pioneer")
					connection.set("scm:git:https://github.com/junit-pioneer/junit-pioneer.git")
					developerConnection.set("scm:git:git@github.com:junit-pioneer/junit-pioneer.git")
				}

				issueManagement {
					system.set("GitHub Issues")
					url.set("https://github.com/junit-pioneer/junit-pioneer/issues")
				}

				ciManagement {
					system.set("GitHub Actions")
					url.set("https://github.com/junit-pioneer/junit-pioneer/actions")
				}

				developers {
					mapOf(
						"nipafx" to "Nicolai Parlog",
						"Bukama" to "Matthias Bünger",
						"aepfli" to "Simon Schrottner",
						"Michael1993" to "Mihály Verhás",
						"beatngu13" to "Daniel Kraus"
					).forEach {
						developer {
							id.set(it.key)
							name.set(it.value)
							url.set("https://github.com/" + it.key)
						}
					}
				}
			}
		}
	}
	repositories {
		maven {
			name = "staging"
			url = uri(layout.buildDirectory.dir("staging-deploy"))
		}
	}
}

val mavenGroupId = project.group.toString()

// JReleaser drives the whole release (see CONTRIBUTING.adoc). The release job runs:
//   ./gradlew publish                -> stages the artifacts in build/staging-deploy
//   ./gradlew jreleaserFullRelease   -> signs them + uploads/releases via the Central Portal,
//                                       then creates the Git tag + GitHub release
// Don't run `jreleaserDeploy` and `jreleaserRelease` one after the other:
// `jreleaserRelease` deploys as well, and the second upload fails as "already deployed".
jreleaser {
	gitRootSearch = true
	project {
		description = "JUnit Extension Pack"
		copyright = "JUnit Pioneer Contributors"
		license = "EPL-2.0"
		authors = listOf("JUnit Pioneer Contributors")
		links {
			homepage = "https://junit-pioneer.org/"
		}
		languages {
			java {
				groupId = mavenGroupId
				version = targetJavaVersion.majorVersion
			}
		}
	}
	release {
		github {
			// owner + repo name are detected from the git remote (gitRootSearch above)
			tagName = "v{{projectVersion}}"
			releaseName = "JUnit Pioneer {{projectVersion}}"
			// mark release candidates and milestones (e.g. 3.0.0-RC1, 3.0.0-M2) as pre-releases
			prerelease {
				pattern = ".*-(RC|M)\\d+"
			}
			// let GitHub generate the notes (merged PRs + new contributors);
			// categorize them later via .github/release.yml if desired
			releaseNotes {
				enabled = true
			}
			changelog {
				// mutually exclusive with releaseNotes
				enabled = false
			}
		}
	}
	signing {
		// JReleaser signs the staged artifacts using the in-memory PGP key passed
		// via JRELEASER_GPG_{PUBLIC_KEY,SECRET_KEY,PASSPHRASE} in the release workflow.
		active = Active.RELEASE
		pgp {
			// Maven Central requires armored (.asc) signatures
			armored = true
		}
	}
	deploy {
		maven {
			mavenCentral {
				register("sonatype") {
					active = Active.RELEASE
					url = "https://central.sonatype.com/api/v1/publisher"
					namespace = mavenGroupId
					stagingRepository(layout.buildDirectory.dir("staging-deploy").get().asFile.path)
					// Central Portal validation + publishing can take a few minutes.
					retryDelay = 20
					maxRetries = 100
				}
			}
		}
	}
}

// Within `jreleaserFullRelease`, the deploy step runs before the release step and aborts
// on failure, so the GitHub release/tag is only cut once the Central Portal upload succeeded.
tasks.named("jreleaserFullRelease") {
	dependsOn("publish")
}

extraJavaModuleInfo {
	failOnMissingModuleInfo.set(false)
	automaticModule("com.google.guava:failureaccess", "com.google.guava.failureaccess")
	automaticModule("com.google.guava:listenablefuture", "com.google.guava.listenablefuture")
	automaticModule("com.google.code.findbugs:jsr305", "com.google.code.findbugs.jsr305")
	automaticModule("com.google.j2objc:j2objc-annotations", "com.google.j2objc.annotations")
}

tasks {
	sourceSets {
		create("demo") {
			java {
				srcDir("src/demo/java")
			}
			compileClasspath += sourceSets.main.get().output
			runtimeClasspath += sourceSets.main.get().output
		}
	}
	// Adds all dependencies of main to demo sourceSet
	configurations["demoImplementation"].extendsFrom(configurations.testImplementation.get())
	// Ensures JUnit 5 engine is available to demo at runtime
	configurations["demoRuntimeOnly"].extendsFrom(configurations.testImplementation.get())


	compileJava {
		options.encoding = "UTF-8"
		options.compilerArgs.add("-Werror")
		// Do not break the build on "exports" warnings (see CONTRIBUTING.adoc for details)
		options.compilerArgs.add("-Xlint:all,-exports,-removal")

		if (project.version != "unspecified") {
			// Add version to Java modules
			options.javaModuleVersion.set(project.version.toString())
		}
	}

	// Prepares test-related JVM args
	val moduleName = "org.junitpioneer"
	// See https://docs.gradle.org/current/userguide/java_testing.html#sec:java_testing_modular_patching
	val patchModuleArg = "--patch-module=$moduleName=${compileJava.get().destinationDirectory.asFile.get().path}"
	val testJvmArgs = listOf(
			// EnvironmentVariableUtils: make java.util.Map accessible
			"--add-opens=java.base/java.util=$moduleName",
			// EnvironmentVariableUtils: make java.lang.System accessible
			"--add-opens=java.base/java.lang=$moduleName",
			patchModuleArg
	)

	compileTestJava {
		options.encoding = "UTF-8"
		options.compilerArgs.add("-Werror")
		options.compilerArgs.add(patchModuleArg)
		var xlintArg = "-Xlint:all"
		xlintArg += ",-exports,-requires-automatic,-removal"
		// missing-explicit-ctor was added in Java 16. This causes errors on test classes, which don't have one.
		if (JavaVersion.current() >= JavaVersion.VERSION_16) {
			xlintArg += ",-missing-explicit-ctor"
		}
		options.compilerArgs.add(xlintArg)
	}

	test {
		configure<JacocoTaskExtension> {
			isEnabled = !experimentalBuild
		}
		testLogging {
			setExceptionFormat("full")
		}
		useJUnitPlatform()
		filter {
			includeTestsMatching("*Tests")
		}
		// Earlier builds enabled the Security Manager - it was removed in Java 24, so we deleted it.
		// Disables Byte Buddy validation for the maximum supported class file version, since we are possibly using a
		// Java EA release.
		if (experimentalBuild)
			systemProperty("net.bytebuddy.experimental", true)
		jvmArgs(testJvmArgs)
	}

	@Suppress("UnstableApiUsage")
	testing {
		suites {
			val test by getting(JvmTestSuite::class) {
				useJUnitJupiter()
			}

			val demoTests by registering(JvmTestSuite::class) {
				dependencies {
					implementation(project(project.path))
					implementation("com.google.jimfs:jimfs:$jimfsVersion")
					implementation("tools.jackson.core:jackson-databind:$jacksonVersion")
					implementation("jakarta.validation:jakarta.validation-api:$jakartaValidationVersion")
					implementation("org.assertj:assertj-core:$assertjVersion")
				}

				sources {
					java {
						srcDir("src/demo/java")
					}
					resources {
						srcDir("src/demo/resources")
					}
				}

				targets {
					all {
						testTask.configure {
							shouldRunAfter(test)
							filter {
								includeTestsMatching("*Demo")
							}
						}
					}
				}
			}
		}
	}

	javadoc {
		if (releaseBuild) {
			javadocTool.set(project.javaToolchains.javadocToolFor {
				// create Javadoc with the minimum Java version needed for our desired features (e.g. search)
				languageVersion.set(JavaLanguageVersion.of(24))
			})
		}

		options {
			// Cast to standard doclet options, see https://github.com/gradle/gradle/issues/7038#issuecomment-448294937
			this as StandardJavadocDocletOptions

			encoding = "UTF-8"
			links = listOf("https://docs.junit.org/current/api/")

			// Set javadoc `--release` flag (affects which warnings and errors are reported)
			// (Note: Gradle adds one leading '-' to the option on its own)
			// Have to use at least Java 9 to support modular build
			addStringOption("-release", targetJavaVersion.majorVersion.toInt().toString())

			// Enable doclint, but ignore warnings for missing tags, see
			// https://docs.oracle.com/en/java/javase/17/docs/specs/man/javadoc.html#additional-options-provided-by-the-standard-doclet
			// The Gradle option methods are rather misleading, but a boolean `true` value just makes sure the flag
			// is passed to javadoc, see https://github.com/gradle/gradle/issues/2354
			addBooleanOption("Xdoclint:all,-missing", true)
		}

		shouldRunAfter(test)
	}

	jacocoTestReport {
		enabled = !experimentalBuild
		reports {
			xml.required.set(true)
			xml.outputLocation.set(layout.buildDirectory.file("reports/jacoco/report.xml"))
		}
	}

	@Suppress("UnstableApiUsage")
	check {
		// to find Javadoc errors early, let "javadoc" task run during "check"
		dependsOn(javadoc, testing.suites.named("demoTests"))
	}

	withType<Jar>().configureEach {
		from(projectDir) {
			include("LICENSE.md")
			into("META-INF")
		}
	}
}
