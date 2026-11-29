package solutions

import org.apache.spark.sql.SparkSession
import java.io.File

object Common {
  val Src = "../spark-io/sources"; val Data = "../spark-io/data"
  val H2 = "jdbc:h2:../spark-io/sources/shop"
  def session(name: String): SparkSession = {
    val s = SparkSession.builder().appName(name).master("local[2]").getOrCreate(); s.sparkContext.setLogLevel("WARN"); s
  }
  def files(path: String): Seq[File] = {
    def all(f: File): Seq[File] = if (f.isDirectory) f.listFiles.toSeq.flatMap(all) else Seq(f)
    all(new File(path)).filterNot(f => f.getName.startsWith(".") || f.getName.startsWith("_"))
  }
}
