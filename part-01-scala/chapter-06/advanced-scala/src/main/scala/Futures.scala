// Futures: run work asynchronously (on other threads) and combine the results when they arrive.
import scala.concurrent.{Await, Future}
import scala.concurrent.ExecutionContext.Implicits.global          // the default thread pool
import scala.concurrent.duration._

object Futures {
  def fetchBranch(name: String, millis: Int): Future[Int] = Future {
    val t = Thread.currentThread.getName
    Thread.sleep(millis)                                            // stands in for slow I/O: a file, a database, an API
    if (name == "Leeds") throw new RuntimeException(s"$name feed unavailable")
    println(f"  $name%-8s done on $t")
    name.length * 10
  }

  def main(args: Array[String]): Unit = {
    val t0 = System.nanoTime()
    val cardiff = fetchBranch("Cardiff", 800)                       // both start NOW, in parallel
    val bristol = fetchBranch("Bristol", 800)
    val both: Future[Int] = for { c <- cardiff; b <- bristol } yield c + b
    println(s"combined: ${Await.result(both, 5.seconds)} after ${(System.nanoTime() - t0) / 1000000} ms (two 800 ms jobs)")

    val all = Future.sequence(List("Cardiff", "Bristol", "Swansea").map(fetchBranch(_, 300)))
    println(s"sequence: ${Await.result(all, 5.seconds)}")

    val failing = fetchBranch("Leeds", 100).recover { case e: RuntimeException => println(s"  recovered: ${e.getMessage}"); -1 }
    println(s"with recover: ${Await.result(failing, 5.seconds)}")

    val tooSlow = fetchBranch("Slowtown", 3000)
    try Await.result(tooSlow, 1.second) catch { case e: java.util.concurrent.TimeoutException => println(s"timeout: ${e.getMessage}") }
  }
}
