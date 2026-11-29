// Chapter 15: a reusable ingestion framework: files (CSV, JSON, compressed), a REST API, and JDBC (full, incremental, CDC).
ThisBuild / scalaVersion := "2.13.18"
ThisBuild / version      := "1.0"

lazy val root = (project in file("."))
  .settings(
    name := "ingestion",
    libraryDependencies ++= Seq(
      "org.apache.spark" %% "spark-sql"   % "4.2.1",
      "org.apache.spark" %% "spark-hive"  % "4.2.1",                // a persistent table catalog (Hive metastore, local Derby)
      "io.delta"         %% "delta-spark" % "4.4.1",                // Delta Lake for Spark 4.2
      "com.h2database"    % "h2"          % "2.3.232",              // a small relational database, reached over JDBC
      "org.scalatest"    %% "scalatest"   % "3.2.19" % Test
    ),
    run / fork := true,
    run / javaOptions ++= Seq("-Xmx2g", "-Duser.timezone=UTC") ++                             // driver memory (local mode: also the executor)
      // Spark 4 on Java 17+ needs access to some JDK internals (the same list spark-submit adds for you):
      Seq("java.lang", "java.lang.invoke", "java.lang.reflect", "java.io", "java.net", "java.nio", "java.util",
          "java.util.concurrent", "java.util.concurrent.atomic", "sun.nio.ch", "sun.nio.cs", "sun.security.action", "sun.util.calendar")
        .map(p => s"--add-opens=java.base/$p=ALL-UNNAMED"),
    run / outputStrategy := Some(StdoutOutput),
    Test / fork := true,
    Test / javaOptions ++= (run / javaOptions).value
  )
