// Chapter 25: an enterprise claims pipeline (bronze -> silver -> gold on Delta Lake) and its automated test suite.
ThisBuild / scalaVersion := "2.13.18"
ThisBuild / version      := "1.0"

lazy val root = (project in file("."))
  .settings(
    name := "claims-pipeline",
    libraryDependencies ++= Seq(
      "org.apache.spark" %% "spark-sql"   % "4.2.1",
      "io.delta"         %% "delta-spark" % "4.4.1",
      "org.scalatest"    %% "scalatest"   % "3.2.19" % Test
    ),
    run / fork := true,
    run / javaOptions ++= Seq("-Xmx2g", "-Duser.timezone=UTC") ++                             // driver memory (local mode: also the executor)
      // Spark 4 on Java 17+ needs access to some JDK internals (the same list spark-submit adds for you):
      Seq("java.lang", "java.lang.invoke", "java.lang.reflect", "java.io", "java.net", "java.nio", "java.util",
          "java.util.concurrent", "java.util.concurrent.atomic", "sun.nio.ch", "sun.nio.cs", "sun.security.action", "sun.util.calendar")
        .map(p => s"--add-opens=java.base/$p=ALL-UNNAMED"),
    run / outputStrategy := Some(StdoutOutput),
    // tests: one forked JVM with the same options; suites run one after another (they share a local Spark)
    Test / fork := true,
    Test / javaOptions ++= (run / javaOptions).value :+ "-Xmx1g",          // tests use tiny data: 1 GB is plenty
    Test / parallelExecution := false,
    // JUnit-style XML reports for CI, and durations in the console
    Test / testOptions += Tests.Argument(TestFrameworks.ScalaTest, "-oD", "-u", "target/test-reports")
  )
