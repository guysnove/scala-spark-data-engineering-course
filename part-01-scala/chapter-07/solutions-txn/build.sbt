// Major Project 1: a financial transaction processing application (multi-module sbt build).
ThisBuild / organization := "com.northwind.training"   // invented organisation
ThisBuild / scalaVersion := "2.13.18"
ThisBuild / version      := "1.0.0"

ThisBuild / semanticdbEnabled := true                   // needed by scalafix's semantic rules
ThisBuild / semanticdbVersion := "4.17.4"                // a SemanticDB release that supports Scala 2.13.18

lazy val commonSettings = Seq(
  scalacOptions ++= Seq("-deprecation", "-feature", "-unchecked", "-Wunused:imports"),
  scalacOptions ++= (if (sys.env.contains("CI")) Seq("-Xfatal-warnings") else Nil),   // in CI, any warning fails the build
  libraryDependencies += "org.scalatest" %% "scalatest" % "3.2.19" % Test
)

// core: pure business logic. No files, no logging, no configuration: easy to test.
lazy val core = (project in file("core"))
  .settings(commonSettings, name := "txn-core")

// app: the edges. Reads configuration and files, logs, writes reports. Depends on core.
lazy val app = (project in file("app"))
  .dependsOn(core)
  .settings(
    commonSettings,
    name := "txn-app",
    libraryDependencies ++= Seq(
      "com.typesafe"                % "config"          % "1.4.3",    // configuration files
      "com.typesafe.scala-logging" %% "scala-logging"   % "3.9.5",    // logging API for Scala
      "ch.qos.logback"              % "logback-classic" % "1.5.18",   // logging implementation
      "com.lihaoyi"                %% "ujson"           % "4.4.3"     // Independent C: JSON
    ),
    run / fork := true,
    run / baseDirectory := (ThisBuild / baseDirectory).value,       // run from the project root, where data/ is
    Compile / mainClass := Some("txn.app.Main"),
    assembly / mainClass := Some("txn.app.Main"),
    assembly / assemblyJarName := "txn-processor.jar",
    assembly / assemblyMergeStrategy := {
      case PathList("META-INF", "versions", _ @_*) => MergeStrategy.first
      case PathList("module-info.class")          => MergeStrategy.discard
      case x                                      => (assembly / assemblyMergeStrategy).value(x)
    }
  )

lazy val root = (project in file("."))
  .aggregate(core, app)                                             // sbt test / compile run on both modules
  .settings(name := "txn-processor", publish / skip := true)
