import org.jetbrains.kotlin.gradle.dsl.JvmTarget

// Gamme's kit as Pastille uses it (kud/gamme, docs/spec.md): source only, package
// app.beansontoast.design, no user-facing strings and nothing of Pastille's, so the same files can
// move to the shared kit unchanged. AGP comes from the root build's classpath, hence no version.
plugins {
    id("com.android.library")
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "app.beansontoast.design"
    resourcePrefix = "gamme_"
    compileSdk {
        version = release(37) {
            minorApiLevel = 2
        }
    }
    defaultConfig { minSdk = 28 }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures { compose = true }
    // The same crash in Lifecycle's detector as in :app.
    lint { disable += "NullSafeMutableLiveData" }
    testOptions {
        unitTests.isIncludeAndroidResources = true
        unitTests.all {
            it.testLogging {
                events("failed")
                exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL
            }
        }
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
    }
}

// The same floors as :app, for what Robolectric and AGP's test platform resolve here.
configurations.configureEach {
    if (isCanBeResolved) {
        libs.bundles.security.floors.get().forEach {
            dependencyConstraints.add(project.dependencies.constraints.create(it))
        }
    }
}

dependencies {
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.foundation)
    implementation(libs.compose.material3)

    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.test.core)
    testImplementation(platform(libs.compose.bom))
    testImplementation(libs.compose.ui.test.junit4)
    debugImplementation(libs.compose.ui.test.manifest)
}
