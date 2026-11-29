package stream

import org.apache.spark.sql.SparkSession
import org.apache.spark.sql.types._

object Common {
  val bootstrap = "localhost:9092"
  val topic = "transactions"
  def session(name: String): SparkSession = {
    new java.io.File("data/events").mkdirs()
    val s = SparkSession.builder().appName(name).master("local[2]")
      .config("spark.sql.shuffle.partitions", "4")                 // streaming aggregations keep state per shuffle partition
      .config("spark.sql.session.timeZone", "UTC")
      .config("spark.ui.showConsoleProgress", "false")
      .config("spark.eventLog.enabled", "true").config("spark.eventLog.dir", new java.io.File("data/events").getAbsolutePath)
      .getOrCreate()
    s.sparkContext.setLogLevel("ERROR"); s
  }
  /** The event contract: what a transaction event looks like as JSON on the topic. */
  val schema: StructType = new StructType()
    .add("txn_id", StringType).add("account_id", StringType).add("merchant", StringType).add("category", StringType)
    .add("amount", DecimalType(10, 2)).add("currency", StringType).add("country", StringType).add("event_time", TimestampType)
}
