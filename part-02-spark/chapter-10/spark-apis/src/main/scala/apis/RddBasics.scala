package apis

/** Creating RDDs, transformations and actions. */
object RddBasics {
  def main(args: Array[String]): Unit = {
    val spark = Common.session("rdd-basics"); val sc = spark.sparkContext

    // 1. Creating RDDs
    val nums  = sc.parallelize(1 to 10, 3)                              // from a Scala collection
    val lines = sc.textFile("data/stores")                              // from files: one element per line
    val rows  = spark.read.option("header", "true").csv("data/stores").rdd   // from a DataFrame: RDD[Row]
    println(s"nums: ${nums.getNumPartitions} partitions ${nums.glom().collect().map(_.mkString("[", ",", "]")).mkString(" ")}")
    println(s"lines: ${lines.count()} lines, first: ${lines.first()}")
    println(s"rows: ${rows.count()} rows, first: ${rows.first()}")

    // 2. Transformations (lazy): each returns a new RDD
    val squares = nums.map(n => n * n)
    val evens   = squares.filter(_ % 2 == 0)
    val words   = sc.parallelize(Seq("to be or", "not to be"))
    val flat    = words.flatMap(_.split(" "))
    println(s"squares ${squares.collect().mkString(",")} | evens ${evens.collect().mkString(",")}")
    println(s"flatMap ${flat.collect().mkString(",")} | distinct ${flat.distinct().collect().sorted.mkString(",")}")
    println(s"union ${sc.parallelize(Seq(1, 2)).union(sc.parallelize(Seq(2, 3))).collect().mkString(",")}" +
      s" | intersection ${sc.parallelize(Seq(1, 2, 3)).intersection(sc.parallelize(Seq(2, 3, 4))).collect().sorted.mkString(",")}")

    // 3. Actions: return values to the driver (or write)
    println(s"count ${nums.count()} | first ${nums.first()} | take(3) ${nums.take(3).mkString(",")} | top(3) ${nums.top(3).mkString(",")}")
    println(s"reduce(_ + _) ${nums.reduce(_ + _)} | fold(0)(_ + _) ${nums.fold(0)(_ + _)} | max ${nums.max()}")
    val (sum, n) = nums.aggregate((0, 0))((acc, x) => (acc._1 + x, acc._2 + 1), (a, b) => (a._1 + b._1, a._2 + b._2))
    println(s"aggregate: sum $sum, count $n, mean ${sum.toDouble / n}")
    println(s"countByValue ${flat.countByValue().toSeq.sortBy(_._1).mkString(", ")}")
    spark.stop()
  }
}
