package perf

/** Starts the Spark History Server on the event logs in data/events, so you can open the Spark UI of programs that
  * have already finished: http://localhost:18080. (With a Spark download you'd run sbin/start-history-server.sh.) */
object History {
  def main(args: Array[String]): Unit = {
    System.setProperty("spark.history.fs.logDirectory", new java.io.File("data/events").toURI.toString)  // must be absolute
    org.apache.spark.deploy.history.HistoryServer.main(Array("--properties-file", "conf/history.properties"))
  }
}
