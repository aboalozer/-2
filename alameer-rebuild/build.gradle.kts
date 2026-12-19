// مخبز العامر — إعادة بناء نظيفة (com.alamer.bakery)
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.library) apply false
    alias(libs.plugins.kotlin.android) apply false
    alias(libs.plugins.kotlin.jvm) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.ksp) apply false
}

// سقف ذاكرة موحد لعمال الاختبارات (بيئة 2GB — تجنب OOM أثناء اختبارات Robolectric)
subprojects {
    tasks.withType<Test>().configureEach {
        maxHeapSize = "384m"
    }
    // javac المُشغَّل بعملية منفصلة بسقف ذاكرة صغير (بيئة 2GB لا تحتمل JVM كبيرة)
    tasks.withType<JavaCompile>().configureEach {
        options.forkOptions.memoryMaximumSize = "256m"
    }
}
