// Chapter 11 exercise solutions. Run "sbt runMain io.MakeSources" in ../spark-io first.
ThisBuild / scalaVersion := "2.13.18"
ThisBuild / version      := "1.0"

lazy val root = (project in file("."))
  .settings(
    name := "ch11-solutions",
    libraryDependencies ++= Seq(
      "org.apache.spark" %% "spark-sql"  % "4.2.1",
      "org.apache.spark" %% "spark-avro" % "4.2.1",        // Avro is a separate Spark module
      "com.h2database"    % "h2"         % "2.3.232"       // a small relational database with a JDBC driver
    ),
    run / fork := true,
    run / javaOptions ++= Seq("-Xmx2g") ++                               // driver memory (local mode: also the executor)
      // Spark 4 on Java 17+ needs access to some JDK internals (the same list spark-submit adds for you):
      Seq("java.lang", "java.lang.invoke", "java.lang.reflect", "java.io", "java.net", "java.nio", "java.util",
          "java.util.concurrent", "java.util.concurrent.atomic", "sun.nio.ch", "sun.nio.cs", "sun.security.action", "sun.util.calendar")
        .map(p => s"--add-opens=java.base/$p=ALL-UNNAMED"),
    run / outputStrategy := Some(StdoutOutput)
  )
