plugins {
    alias(libs.plugins.kotlin.jvm)
}

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

kotlin {
    jvmToolchain(17)
}

dependencies {
    // Kotlin خالص بلا أي اعتماديات Android — طبقة Domain هي مصدر الحقيقة الوحيد للمنطق
    testImplementation(libs.junit)
}
