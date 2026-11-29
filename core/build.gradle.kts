// Núcleo em Kotlin puro: motor de decisão, organizador de rota e leitor de texto.
// Não depende do Android, então os testes rodam rápido no computador.
plugins {
    id("org.jetbrains.kotlin.jvm")
}

kotlin {
    jvmToolchain(17)
}

dependencies {
    testImplementation("junit:junit:4.13.2")
}
