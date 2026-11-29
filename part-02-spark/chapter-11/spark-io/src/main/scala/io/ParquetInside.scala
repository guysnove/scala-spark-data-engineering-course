package io

import org.apache.hadoop.conf.Configuration
import org.apache.hadoop.fs.Path
import org.apache.parquet.hadoop.ParquetFileReader
import org.apache.parquet.hadoop.util.HadoopInputFile
import scala.jdk.CollectionConverters._

/** Look inside a Parquet file: its schema, row groups, column chunks and the min/max statistics Spark uses to skip data. */
object ParquetInside {
  def main(args: Array[String]): Unit = {
    val spark = Common.session("parquet-inside")
    // Sorted by store, with small row groups (4 MB), so the statistics become useful
    spark.read.parquet("data/sales").orderBy("store").coalesce(1).write.mode("overwrite")
      .option("parquet.block.size", 4 * 1024 * 1024).parquet("out/inside")
    spark.stop()

    val file = new java.io.File("out/inside").listFiles.find(_.getName.endsWith(".parquet")).get
    val reader = ParquetFileReader.open(HadoopInputFile.fromPath(new Path(file.getPath), new Configuration()))
    val meta = reader.getFooter
    println(s"file: ${file.getName.take(20)}...  ${file.length / 1048576} MB, ${meta.getBlocks.asScala.map(_.getRowCount).sum} rows")
    println(s"schema (stored in the footer):\n${meta.getFileMetaData.getSchema.toString.trim}")
    println(s"created by: ${meta.getFileMetaData.getCreatedBy}")
    for ((rg, i) <- meta.getBlocks.asScala.zipWithIndex) {
      val cols = rg.getColumns.asScala
      val store = cols.find(_.getPath.toDotString == "store").get
      println(f"row group $i: ${rg.getRowCount}%,9d rows  store min ${store.getStatistics.minAsString}  max ${store.getStatistics.maxAsString}  " +
        cols.map(c => f"${c.getPath.toDotString}=${c.getTotalSize / 1024}%,dKB").mkString(" "))
    }
    reader.close()
  }
}
