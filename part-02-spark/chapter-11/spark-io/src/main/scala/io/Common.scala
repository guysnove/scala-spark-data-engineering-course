package io

import org.apache.spark.sql.SparkSession
import java.io.File

object Common {
  def session(name: String): SparkSession = {
    val spark = SparkSession.builder().appName(name).master("local[2]").getOrCreate()
    spark.sparkContext.setLogLevel("WARN"); spark
  }
  def time[A](label: String)(body: => A): A = {
    val t0 = System.nanoTime(); val r = body
    println(f"$label%-44s ${(System.nanoTime() - t0) / 1e9}%6.2f s"); r
  }
  /** Total size of the data files in a folder (Spark's own _SUCCESS and .crc files are not counted). */
  def size(path: String): Long = {
    def files(f: File): Seq[File] = if (f.isDirectory) f.listFiles.toSeq.flatMap(files) else Seq(f)
    files(new File(path)).filterNot(f => f.getName.startsWith(".") || f.getName.startsWith("_")).map(_.length).sum
  }
  def count(path: String): Int = {
    def files(f: File): Seq[File] = if (f.isDirectory) f.listFiles.toSeq.flatMap(files) else Seq(f)
    files(new File(path)).count(f => !f.getName.startsWith(".") && !f.getName.startsWith("_"))
  }
  def mb(b: Long) = f"${b / 1048576.0}%8.1f MB"
  val H2 = "jdbc:h2:./sources/shop"                                     // a database file: sources/shop.mv.db
}
