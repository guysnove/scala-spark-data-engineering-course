// The cloud build: compiled for the cluster, not for the laptop.
// Databricks Runtime 18 LTS ships Spark 4.1.0, Scala 2.13 and JDK 21 (see docs/compatibility.md, checked by cloud.Probe on the cluster).
// Spark is "provided": the cluster already has it, so it must NOT be packaged into the JAR.
ThisBuild / scalaVersion := "2.13.16"
ThisBuild / organization := "course"
ThisBuild / version      := "1.3.0"

val sparkVersion = "4.1.0"   // = Databricks Runtime 18 LTS. Locally the course uses 4.2.1; the cluster decides.

lazy val root = (project in file("."))
  .settings(
    name := "claims-platform",
    libraryDependencies ++= Seq(
      "org.apache.spark" %% "spark-sql" % sparkVersion % Provided,
      "com.lihaoyi" %% "ujson" % "4.4.3",           // JSON for the ops tools (tools package); not used on clusters
  "org.scalatest"    %% "scalatest" % "3.2.19"     % Test
    ),
    javacOptions ++= Seq("--release", "21"),
    scalacOptions ++= Seq("-release:21", "-deprecation"),
    // Provided dependencies are still needed to run tests and `sbt run` locally:
    Compile / run := Defaults.runTask(Compile / fullClasspath, Compile / run / mainClass, Compile / run / runner).evaluated,
    Test / fork := true,
    // Spark on Java 17+ needs these modules opened (the list Spark's own launcher uses). Databricks sets them on the
    // cluster; a local JVM must set them itself. Missing sun.util.calendar breaks every Date/Timestamp collect().
    Test / javaOptions ++= Seq("-Xmx1g") ++ Seq("java.lang", "java.lang.invoke", "java.lang.reflect", "java.io", "java.net", "java.nio",
      "java.util", "java.util.concurrent", "java.util.concurrent.atomic", "sun.nio.ch", "sun.nio.cs", "sun.security.action", "sun.util.calendar")
      .map(p => s"--add-opens=java.base/$p=ALL-UNNAMED"),
    Test / parallelExecution := false,
    // a thin JAR: only our classes. Its name carries the version, so a job always points at an exact build.
    Compile / packageBin / artifactPath := target.value / s"claims-platform-${version.value}.jar"
  )
