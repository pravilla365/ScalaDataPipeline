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
    implementation("org.scala-lang:scala-library:2.13.12")

    // Apache Spark
    implementation("org.apache.spark:spark-core_2.13:3.4.0")
    implementation("org.apache.spark:spark-sql_2.13:3.4.0")
    implementation("org.apache.spark:spark-mllib_2.13:3.4.0")

    // Streaming & Event Processing
    implementation("org.apache.kafka:kafka-clients:3.5.1")
    implementation("org.apache.flink:flink-core:1.17.1")
    implementation("org.apache.flink:flink-streaming-java:1.17.1")

    // Scala modules
    implementation("org.scala-lang.modules:scala-xml_2.13:2.1.0")

    // JSON processing
    implementation("com.fasterxml.jackson.core:jackson-databind:2.15.3")
    implementation("com.fasterxml.jackson.module:jackson-module-scala_2.13:2.15.3")
    implementation("com.fasterxml.jackson.dataformat:jackson-dataformat-xml:2.16.1")

    // Database
    implementation("org.postgresql:postgresql:42.6.0")
    implementation("redis.clients:jedis:4.4.3")

    // PostgreSQL
    implementation("org.postgresql:postgresql:42.7.3")

    // Utilities
    implementation("commons-io:commons-io:2.11.0")
    implementation("commons-codec:commons-codec:1.15")
    implementation("log4j:log4j:1.2.17")

    // Testing
    testImplementation("org.scalatest:scalatest_2.13:3.2.16")
    testImplementation("junit:junit:4.13.2")
}

tasks.named<JavaCompile>("compileJava") {
    enabled = false
}

java.sourceCompatibility = JavaVersion.VERSION_21

application {
    mainClass.set("com.pipeline.DataPipelineApplication")
}
