package mon

import org.apache.spark.sql.SparkSession
import org.apache.spark.sql.types._

object Common {
  val bootstrap = "localhost:9092"
  val txTopic = "transactions"; val blockTopic = "card_blocks"; val dlqTopic = "transactions_dlq"
  /** A local Spark session with Delta Lake. stateStore = "rocksdb" switches the state store provider (fixed at start). */
  def session(name: String, stateStore: String = "hdfs"): SparkSession = {
    new java.io.File("data/events").mkdirs()
    val b = SparkSession.builder().appName(name).master("local[2]")
      .config("spark.sql.extensions", "io.delta.sql.DeltaSparkSessionExtension")
      .config("spark.sql.catalog.spark_catalog", "org.apache.spark.sql.delta.catalog.DeltaCatalog")
      .config("spark.sql.shuffle.partitions", "4")               // = state store partitions for every stateful operator
      .config("spark.sql.session.timeZone", "UTC")
      .config("spark.ui.showConsoleProgress", "false")
      .config("spark.eventLog.enabled", "true").config("spark.eventLog.dir", new java.io.File("data/events").getAbsolutePath)
    if (stateStore == "rocksdb")
      b.config("spark.sql.streaming.stateStore.providerClass", "org.apache.spark.sql.execution.streaming.state.RocksDBStateStoreProvider")
    val s = b.getOrCreate(); s.sparkContext.setLogLevel("ERROR"); s
  }
  val txSchema: StructType = new StructType()
    .add("txn_id", StringType).add("account_id", StringType).add("merchant", StringType).add("amount", DecimalType(10, 2))
    .add("currency", StringType).add("country", StringType).add("event_time", TimestampType)
  val blockSchema: StructType = new StructType().add("account_id", StringType).add("reason", StringType).add("blocked_at", TimestampType)
  val lake = "lake"
}
