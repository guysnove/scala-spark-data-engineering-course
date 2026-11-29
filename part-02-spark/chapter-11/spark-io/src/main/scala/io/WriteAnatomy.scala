package io

import org.apache.avro.file.DataFileReader
import org.apache.avro.generic.{GenericDatumReader, GenericRecord}
import java.io.File

/** What a write really produces on disk, and the schema hidden inside an Avro file. */
object WriteAnatomy {
  def main(args: Array[String]): Unit = {
    val spark = Common.session("write-anatomy")
    import spark.implicits._
    val orders = Seq(("O1", "2026-11-01", 10.5), ("O2", "2026-11-01", 3.0), ("O3", "2026-11-02", 7.25)).toDF("order_id", "order_date", "amount")
      .repartition(3)                                                    // 3 partitions -> 3 tasks -> 3 files
    orders.write.mode("overwrite").option("header", "true").option("compression", "gzip").csv("out/anatomy/csv")
    orders.write.mode("overwrite").format("avro").save("out/anatomy/avro")
    println("out/anatomy/csv, every file (ls -a):")
    for (f <- new File("out/anatomy/csv").listFiles.sortBy(_.getName)) println(f"  ${f.length}%5d bytes  ${f.getName}")

    val avroFile = new File("out/anatomy/avro").listFiles.find(f => f.getName.endsWith(".avro") && f.length > 300).get
    val reader = new DataFileReader[GenericRecord](avroFile, new GenericDatumReader[GenericRecord]())
    println(s"\nthe schema stored inside ${avroFile.getName.take(16)}...avro:\n${reader.getSchema.toString(true)}")
    println(s"first record: ${reader.next()}"); reader.close()
    spark.stop()
  }
}
