// Chapter 1: the retail pipeline demo. Spark and Delta Lake versions: see course-manifest/compatibility-matrix.md
ThisBuild / scalaVersion := "2.13.18"
lazy val root = (project in file(".")).settings(
  name := "retail-pipeline",
  libraryDependencies ++= Seq(
    "org.apache.spark" %% "spark-sql" % "4.2.1",
    "io.delta" %% "delta-spark" % "4.4.1"
  ),
  fork := true,                                   // run Spark in its own JVM, with the options below
  run / javaOptions ++= Seq("-Xmx3g",
    "--add-opens=java.base/sun.nio.ch=ALL-UNNAMED", "--add-opens=java.base/java.nio=ALL-UNNAMED",
    "--add-opens=java.base/java.lang=ALL-UNNAMED", "--add-opens=java.base/java.util=ALL-UNNAMED",
    "--add-opens=java.base/sun.util.calendar=ALL-UNNAMED"),
  run / outputStrategy := Some(StdoutOutput),     // print the program's output as it is
  run / connectInput := true
)
