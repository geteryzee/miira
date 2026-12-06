plugins {
    alias(libs.plugins.kotlin.multiplatform)
}

kotlin {
    jvm()

    js {
        outputModuleName.set("ruviia-core")
        binaries.library()
        generateTypeScriptDefinitions()
        useEsModules()
        nodejs()
    }

    sourceSets {
        commonTest.dependencies {
            implementation(kotlin("test"))
        }
    }
}
