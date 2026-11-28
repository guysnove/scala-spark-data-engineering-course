// Chapter 9: a Spark application that we package and submit to a real (small) Spark cluster.
ThisBuild / scalaVersion := "2.13.18"
ThisBuild / version      := "1.0"

lazy val root = (project in file("."))
  .settings(
    name := "spark-internals",
    // "provided": the cluster already has Spark, so it is not packaged into our JAR
    libraryDependencies += "org.apache.spark" %% "spark-sql" % "4.2.1" % "provided"
  )
