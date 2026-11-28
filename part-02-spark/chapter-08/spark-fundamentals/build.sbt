// Chapter 8: your first Apache Spark project, in Scala.
ThisBuild / scalaVersion := "2.13.18"
ThisBuild / version      := "0.1.0"

lazy val root = (project in file("."))
  .settings(
    name := "spark-fundamentals",
    libraryDependencies += "org.apache.spark" %% "spark-sql" % "4.2.1",   // Spark SQL (includes Spark Core)
    run / fork := true,                                                     // Spark runs in its own JVM
    run / javaOptions ++= Seq(
      "-Xmx1536m",                                                          // memory for the driver (and, in local mode, the executors)
      // Spark 4 on Java 17+ needs access to some JDK internals:
      "--add-opens=java.base/java.lang=ALL-UNNAMED",
      "--add-opens=java.base/java.nio=ALL-UNNAMED",
      "--add-opens=java.base/sun.nio.ch=ALL-UNNAMED",
      "--add-opens=java.base/java.util=ALL-UNNAMED"
    ),
    run / outputStrategy := Some(StdoutOutput)
  )
