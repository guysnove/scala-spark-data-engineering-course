// Chapter 23: a single-node Apache Kafka broker (KRaft mode, no ZooKeeper), run from the official Maven artifacts.
// In production you'd run a managed service or a cluster of brokers; this is for learning on one machine.
ThisBuild / scalaVersion := "2.13.18"

lazy val root = (project in file("."))
  .settings(
    name := "kafka-broker",
    libraryDependencies ++= Seq(
      "org.apache.kafka" %% "kafka"       % "4.4.0",                // the broker (and controller)
      "org.apache.kafka"  % "kafka-tools" % "4.4.0",                // the command-line tools: topics, consumer groups...
      "org.apache.logging.log4j" % "log4j-slf4j2-impl" % "2.25.5"  // logging for the broker (Log4j 2)
    )
  )
