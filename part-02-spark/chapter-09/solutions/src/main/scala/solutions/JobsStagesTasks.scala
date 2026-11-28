package solutions

import org.apache.spark.scheduler._
import org.apache.spark.sql.SparkSession

/** Guided 1: predict, then count, the jobs, stages and tasks of three small programs. */
object JobsStagesTasks {
  def main(args: Array[String]): Unit = {
    val spark = SparkSession.builder().appName("jobs-stages-tasks").getOrCreate()
    val sc = spark.sparkContext
    var jobs, stages, tasks = 0
    sc.addSparkListener(new SparkListener {
      override def onJobStart(e: SparkListenerJobStart): Unit = jobs += 1
      override def onStageCompleted(e: SparkListenerStageCompleted): Unit = { stages += 1; tasks += e.stageInfo.numTasks }
    })
    def measure(name: String)(action: => Any): Unit = {
      jobs = 0; stages = 0; tasks = 0; action; Thread.sleep(500)
      println(f"$name%-48s jobs $jobs  stages $stages  tasks $tasks")
    }
    val nums = sc.parallelize(1 to 100, 4)
    measure("map + filter + count")                 { nums.map(_ * 2).filter(_ % 3 == 0).count() }
    measure("map + reduceByKey + collect")          { nums.map(n => (n % 5, n)).reduceByKey(_ + _).collect() }
    measure("map + reduceByKey(8) + sortByKey + collect") { nums.map(n => (n % 5, n)).reduceByKey(_ + _, 8).sortByKey().collect() }
    spark.stop()
  }
}
