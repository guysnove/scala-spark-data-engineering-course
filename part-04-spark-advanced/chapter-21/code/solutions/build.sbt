// Chapter 21 exercise solutions. They reuse the skew project (Common, Metrics) and run in ../skew (same data).
ThisBuild / scalaVersion := "2.13.18"
ThisBuild / version      := "1.0"

lazy val root = (project in file("."))
  .settings(
    name := "ch21-solutions",
    Compile / unmanagedSourceDirectories += baseDirectory.value / ".." / "skew" / "src" / "main" / "scala",
    Compile / unmanagedResourceDirectories += baseDirectory.value / ".." / "skew" / "src" / "main" / "resources",
    run / baseDirectory := baseDirectory.value / ".." / "skew",   // run there: same data and tables
    libraryDependencies ++= Seq(
      "org.apache.spark" %% "spark-sql"   % "4.2.1"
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
