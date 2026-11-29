// Chapter 22: Catalyst, query plans and performance engineering, measured on one machine (Spark local mode, 2 cores).
ThisBuild / scalaVersion := "2.13.18"
ThisBuild / version      := "1.0"

lazy val root = (project in file("."))
  .settings(
    name := "catalyst",
    libraryDependencies ++= Seq(
      "org.apache.spark" %% "spark-sql"  % "4.2.1",
      "org.apache.spark" %% "spark-hive" % "4.2.1"                  // a persistent catalog, so tables keep their statistics
    ),
    run / fork := true,
    run / javaOptions ++= Seq("-Xmx2g", "-Duser.timezone=UTC") ++                             // driver memory (local mode: also the executor)
      // Spark 4 on Java 17+ needs access to some JDK internals (the same list spark-submit adds; bin/run-with-heap.sh too):
      Seq("java.lang", "java.lang.invoke", "java.lang.reflect", "java.io", "java.net", "java.nio", "java.util",
          "java.util.concurrent", "java.util.concurrent.atomic", "sun.nio.ch", "sun.nio.cs", "sun.security.action", "sun.util.calendar")
        .map(p => s"--add-opens=java.base/$p=ALL-UNNAMED"),
    run / outputStrategy := Some(StdoutOutput)
  )
