// Chapter 6 build definition.
ThisBuild / scalaVersion := "2.13.18"   // which Scala compiler and library to use
ThisBuild / version      := "0.1.0"    // our own version number
ThisBuild / scalacOptions ++= Seq("-deprecation")

lazy val root = (project in file("."))
  .settings(
    name := "ch06-solutions",
    run / connectInput := true,           // let programs read what we type (StdIn)
    run / fork := true,                   // run each program in its own JVM, like on a server
    run / outputStrategy := Some(StdoutOutput),
    run / javaOptions += "-Dstdout.encoding=UTF-8"
  )
