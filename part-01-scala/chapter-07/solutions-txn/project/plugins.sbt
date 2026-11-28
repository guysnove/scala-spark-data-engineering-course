// sbt plugins: tools that add tasks to the build.
addSbtPlugin("org.scalameta" % "sbt-scalafmt" % "2.5.4")   // scalafmt, scalafmtCheck: code formatting
addSbtPlugin("ch.epfl.scala" % "sbt-scalafix" % "0.14.3")   // scalafix: automated refactoring and linting
addSbtPlugin("com.eed3si9n" % "sbt-assembly" % "2.3.1")     // assembly: one runnable "fat" JAR
addDependencyTreePlugin                                       // dependencyTree: see every library and where it comes from
