plugins {
    id("scala")
    id("java")
    id("application")
}

group = "com.pipeline"
version = "1.0.0"
java.sourceCompatibility = JavaVersion.VERSION_21

repositories {
    mavenCentral()
}

dependencies {
    implementation("org.apache.spark:spark-core_2.13:3.5.0")
    implementation("org.apache.spark:spark-sql_2.13:3.5.0")
    implementation("org.scala-lang:scala-library:2.13.12")

    // XML processing
    implementation("com.fasterxml.jackson.dataformat:jackson-dataformat-xml:2.16.1")
    implementation("org.xml.sax:sax-core:2.0.1")

    // LDAP
    implementation("org.springframework.ldap:spring-ldap-core:3.1.1")

    // Utilities
    implementation("commons-io:commons-io:2.11.0")
    implementation("log4j:log4j:1.2.17")

    testImplementation("junit:junit:4.13.2")
}

tasks.named<JavaCompile>("compileJava") {
    enabled = false
}

tasks {
    compileScala {
        scalaCompileOptions.apply {
            isDeprecationWarnings = true
            isUncheckedWarnings = true
        }
    }
}

java.sourceCompatibility = JavaVersion.VERSION_21

application {
    mainClass.set("com.pipeline.DataPipelineApplication")
}
