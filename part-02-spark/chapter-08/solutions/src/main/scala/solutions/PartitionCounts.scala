package solutions

import java.io.File
import org.apache.spark.sql.SparkSession

/** Guided 1: write the same 1,000,000 rows with 4 and with 16 partitions; count the files and their sizes. */
object PartitionCounts {
  def main(args: Array[String]): Unit = {
    val spark = SparkSession.builder().appName("partition counts").master("local[2]").getOrCreate()
    for (parts <- List(4, 16)) {
      val dir = s"data/parts-$parts"
      spark.range(0, 1000000, 1, parts).selectExpr("id", "id % 6 as category").write.mode("overwrite").csv(dir)
      val files = new File(dir).listFiles().filter(_.getName.startsWith("part-"))
      println(f"$parts%2d partitions -> ${files.length}%2d files, average ${files.map(_.length).sum / files.length / 1024}%,d KB each")
    }
    spark.stop()
  }
}
