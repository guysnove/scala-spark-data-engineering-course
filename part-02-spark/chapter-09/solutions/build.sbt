// Chapter 9 exercise solutions. Package with `sbt package`, run with spark-submit (see README).
ThisBuild / scalaVersion := "2.13.18"
ThisBuild / version      := "1.0"

lazy val root = (project in file("."))
  .settings(
    name := "ch09-solutions",
    libraryDependencies += "org.apache.spark" %% "spark-sql" % "4.2.1" % "provided"
  )
