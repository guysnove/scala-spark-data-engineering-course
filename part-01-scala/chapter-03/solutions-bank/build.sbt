// Chapter 2: the build definition for our first project.
ThisBuild / scalaVersion := "2.13.18"   // which Scala compiler and library to use
ThisBuild / version      := "0.1.0"    // our own version number

lazy val root = (project in file("."))
  .settings(
    name := "banking-rules-solutions",
    run / connectInput := true,           // let programs read what we type (StdIn)
    run / fork := true,                   // run each program in its own JVM, like on a server
    run / outputStrategy := Some(StdoutOutput),
    run / javaOptions += "-Dstdout.encoding=UTF-8"
  )
