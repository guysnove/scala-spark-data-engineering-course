// Chapter 12 exercise solutions. They reuse the chapter's code (Transforms, Common) and data in ../spark-transform.
ThisBuild / scalaVersion := "2.13.18"
ThisBuild / version      := "1.0"

lazy val root = (project in file("."))
  .settings(
    name := "ch12-solutions",
    Compile / unmanagedSourceDirectories += baseDirectory.value / ".." / "spark-transform" / "src" / "main" / "scala",
    Compile / unmanagedResourceDirectories += baseDirectory.value / ".." / "spark-transform" / "src" / "main" / "resources",
    libraryDependencies ++= Seq(
      "org.apache.spark" %% "spark-sql"  % "4.2.1",
      "org.scalatest"    %% "scalatest"  % "3.2.19" % Test   // unit tests for reusable transformations
    ),
    run / fork := true,
    run / javaOptions ++= Seq("-Xmx2g") ++                               // driver memory (local mode: also the executor)
      // Spark 4 on Java 17+ needs access to some JDK internals (the same list spark-submit adds for you):
      Seq("java.lang", "java.lang.invoke", "java.lang.reflect", "java.io", "java.net", "java.nio", "java.util",
          "java.util.concurrent", "java.util.concurrent.atomic", "sun.nio.ch", "sun.nio.cs", "sun.security.action", "sun.util.calendar")
        .map(p => s"--add-opens=java.base/$p=ALL-UNNAMED"),
    run / outputStrategy := Some(StdoutOutput),
    Test / fork := true,                                                 // tests start Spark too: same JVM options
    Test / javaOptions ++= (run / javaOptions).value
  )
