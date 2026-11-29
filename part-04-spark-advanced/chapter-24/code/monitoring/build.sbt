// Chapter 24 (Major Project 3): a reliable real-time transaction monitoring system on Kafka, Spark Structured Streaming
// (Scala API) and Delta Lake.
ThisBuild / scalaVersion := "2.13.18"
ThisBuild / version      := "1.0"

lazy val root = (project in file("."))
  .settings(
    name := "monitoring",
    libraryDependencies ++= Seq(
      "org.apache.spark" %% "spark-sql"            % "4.2.1",
      "org.apache.spark" %% "spark-sql-kafka-0-10" % "4.2.1",
      "org.apache.kafka"  % "kafka-clients"        % "3.9.2",
      "io.delta"         %% "delta-spark"          % "4.4.1"     // idempotent MERGE sinks, exactly-once streaming writes
    ),
    run / fork := true,
    run / javaOptions ++= Seq("-Xmx2g", "-Duser.timezone=UTC") ++                             // driver memory (local mode: also the executor)
      // Spark 4 on Java 17+ needs access to some JDK internals (the same list spark-submit adds for you):
      Seq("java.lang", "java.lang.invoke", "java.lang.reflect", "java.io", "java.net", "java.nio", "java.util",
          "java.util.concurrent", "java.util.concurrent.atomic", "sun.nio.ch", "sun.nio.cs", "sun.security.action", "sun.util.calendar")
        .map(p => s"--add-opens=java.base/$p=ALL-UNNAMED"),
    run / outputStrategy := Some(StdoutOutput)
  )
