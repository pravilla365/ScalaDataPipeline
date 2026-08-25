# Scala Data Pipeline

Apache Spark-based ETL pipeline application written in Scala.

## Features

- Distributed data processing with Spark
- XML metadata parsing
- LDAP directory integration
- Flexible ETL job execution
- Data transformation and validation

## Requirements

- Java 21.0.6
- Gradle 9.0.0
- Apache Spark 3.5.0

## Build

```bash
./gradlew clean build
```

## Run

```bash
./gradlew run
```

## Components

- **FileProcessor**: Handles file operations and data extraction
- **DataTransformer**: Transforms and validates data using Spark SQL

## Configuration

Pipeline configuration is provided via environment variables or configuration files.

## License

MIT
