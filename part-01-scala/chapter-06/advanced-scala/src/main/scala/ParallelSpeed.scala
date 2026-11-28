// Performance: does running in parallel help? Measured on this machine (it has 2 CPU cores).
import scala.concurrent.{Await, Future}
import scala.concurrent.ExecutionContext.Implicits.global
import scala.concurrent.duration._

object ParallelSpeed {
  def work(seed: Int): Long = (1 to 20000000).foldLeft(seed.toLong)((acc, i) => (acc * 31 + i) % 1000003)   // CPU-bound

  def time[A](label: String)(f: => A): A = { val t0 = System.nanoTime(); val r = f; println(f"  $label%-28s ${(System.nanoTime() - t0) / 1e6}%8.0f ms"); r }

  def main(args: Array[String]): Unit = {
    println(s"CPU cores available: ${Runtime.getRuntime.availableProcessors}")
    for (round <- 1 to 2) {
      println(s"round $round")
      val a = time("4 jobs, one after another")((1 to 4).map(work))
      val b = time("4 jobs as Futures")(Await.result(Future.sequence((1 to 4).map(i => Future(work(i)))), 60.seconds))
      if (round == 2) println(s"  same results: ${a == b}")
    }
  }
}
