package apis

/** Moving between the three APIs. */
object Conversions {
  def main(args: Array[String]): Unit = {
    val spark = Common.session("conversions"); val sc = spark.sparkContext
    import spark.implicits._

    val rdd = sc.parallelize(Seq(Store("ST01", "South", "City 2"), Store("ST02", "East", "City 3")))
    val df  = rdd.toDF()                                                 // RDD of case classes -> DataFrame (schema from the class)
    val ds  = df.as[Store]                                               // DataFrame -> Dataset
    val ds2 = spark.createDataset(Seq(Store("ST03", "West", "City 4")))  // Scala collection -> Dataset
    val back: org.apache.spark.rdd.RDD[Store] = ds.rdd                   // Dataset -> RDD of objects
    val rows = df.rdd                                                    // DataFrame -> RDD[Row]

    println(s"rdd:  ${rdd.getClass.getSimpleName} ${rdd.collect().mkString(", ")}")
    println(s"df:   ${df.schema.simpleString}")
    println(s"ds:   ${ds.collect().mkString(", ")}")
    println(s"ds2.toDF(): ${ds2.toDF().collect().mkString(", ")}")
    println(s"ds.rdd: ${back.first()}   df.rdd: ${rows.first()} (a Row)")
    println(s"a DataFrame IS a Dataset[Row]: ${df.isInstanceOf[org.apache.spark.sql.Dataset[_]]}")
    spark.stop()
  }
}
