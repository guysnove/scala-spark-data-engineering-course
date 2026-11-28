// Chapter 2 project: a weekly payroll and expense calculator.
ThisBuild / scalaVersion := "2.13.18"

lazy val root = (project in file("."))
  .settings(
    name := "payroll-calculator",
    run / connectInput := true,
    run / fork := true,
    run / outputStrategy := Some(StdoutOutput),
    run / javaOptions += "-Dstdout.encoding=UTF-8"   // print £ correctly on every system
  )
