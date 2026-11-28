package internals

import org.apache.spark.{SparkEnv, TaskContext}
import org.apache.spark.sql.SparkSession

/** Which executor ran each task, and when: the task scheduler at work, drawn as a timeline. */
object Scheduling {
  def main(args: Array[String]): Unit = {
    val tasks = args.headOption.map(_.toInt).getOrElse(8)
    val spark = SparkSession.builder().appName(s"scheduling $tasks tasks").getOrCreate()
    val sc = spark.sparkContext
    sc.parallelize(1 to 2, 2).count()                                  // warm up: wait for the executors to register

    val t0 = System.currentTimeMillis()
    val runs = sc.parallelize(1 to tasks, tasks).mapPartitions { _ =>
      val start = System.currentTimeMillis()
      Thread.sleep(2000)                                               // each task "works" for 2 seconds
      Iterator((TaskContext.getPartitionId(), SparkEnv.get.executorId, start, System.currentTimeMillis()))
    }.collect()
    val total = (System.currentTimeMillis() - t0) / 1000.0

    val slots = runs.map(_._2).distinct.length                         // executors that ran tasks (1 core each here)
    println(f"$tasks tasks on $slots executor(s) with 1 core each: $total%.1f s")
    for ((exec, rs) <- runs.groupBy(_._2).toSeq.sortBy(_._1)) {          // one line per executor, one block per task
      val line = Array.fill(((runs.map(_._4).max - t0) / 250).toInt + 1)(' ')
      for ((p, _, s, e) <- rs; i <- ((s - t0) / 250).toInt until ((e - t0) / 250).toInt) line(i) = ('0' + p % 10).toChar
      println(f"executor $exec%-3s |${line.mkString}|")
    }
    println("           each character = 0.25 s; the digit is the partition number")
    spark.stop()
  }
}
