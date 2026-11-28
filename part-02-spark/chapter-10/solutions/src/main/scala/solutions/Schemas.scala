package solutions

import org.apache.spark.scheduler.{SparkListener, SparkListenerJobStart}

/** Independent C: three ways to get a schema for a CSV file, and what each costs. */
object Schemas {
  def main(args: Array[String]): Unit = {
    val spark = Common.session("schemas")
    var jobs = 0
    spark.sparkContext.addSparkListener(new SparkListener { override def onJobStart(e: SparkListenerJobStart): Unit = jobs += 1 })
    val r = spark.read.option("header", "true")
    def show(name: String)(df: => org.apache.spark.sql.DataFrame): Unit = {
      jobs = 0; val t = System.nanoTime(); val d = df; Thread.sleep(300)
      println(f"$name%-16s jobs: $jobs  ${(System.nanoTime() - t) / 1e9 - 0.3}%5.2f s  ${d.schema.fields.map(f => s"${f.name}:${f.dataType.simpleString}").mkString(", ")}")
    }
    show("no schema")(r.csv(s"${Common.Data}/sales"))
    show("inferSchema")(r.option("inferSchema", "true").csv(s"${Common.Data}/sales"))
    show("explicit schema")(r.schema(Common.SalesSchema).csv(s"${Common.Data}/sales"))
    spark.stop()
  }
}
