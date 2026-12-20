plugins { kotlin("multiplatform") version "2.4.21" }

repositories { mavenCentral() }

kotlin {
    jvm()
    js { nodejs() }
}

val jvmMain = kotlin.targets.getByName("jvm").compilations.getByName("main")
tasks.register<JavaExec>("study") {
    classpath(jvmMain.output.allOutputs, jvmMain.runtimeDependencyFiles)
    mainClass.set("WindowStudyKt")
    args(file("../cases.csv"))
}
