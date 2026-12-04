plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.library) apply false
    alias(libs.plugins.hilt) apply false
    alias(libs.plugins.kotlin.ksp) apply false
    alias(libs.plugins.compose.compiler) apply false
    alias(libs.plugins.kotlin.serialization) apply false
}

allprojects {
    configurations.all {
        resolutionStrategy {
            force("com.google.protobuf:protobuf-javalite:4.36.2")
            force("com.github.TeamNewPipe:nanojson:c7a6c1c08d16b6d5ecded34758e6415e07be2166")
            force("org.jetbrains.kotlin:kotlin-metadata-jvm:2.4.21")
        }
        exclude(group = "com.google.protobuf", module = "protobuf-java")
    }
}
