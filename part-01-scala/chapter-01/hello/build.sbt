// Chapter 1: the smallest possible Scala project. sbt reads this file to know how to build it.
scalaVersion := "2.13.18"
name := "hello"
Compile / run / mainClass := Some("Hello")   // two programs in this project: `sbt run` starts Hello; `sbt "runMain Money"` the other
