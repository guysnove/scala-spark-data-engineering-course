// Guided 3: three Futures started together, each given at most one second.
import scala.concurrent.{Await, Future}
import scala.concurrent.ExecutionContext.Implicits.global
import scala.concurrent.duration._
import scala.util.Try

object TimeLimits {
  def fetch(name: String, millis: Int): Future[String] = Future { Thread.sleep(millis); s"$name ok" }

  def main(args: Array[String]): Unit = {
    val t0 = System.nanoTime()
    val jobs = List("Cardiff" -> 300, "Bristol" -> 500, "Swansea" -> 2000).map { case (n, ms) => n -> fetch(n, ms) }   // all start now
    for ((name, f) <- jobs) println(Try(Await.result(f, 1.second)).getOrElse(s"$name timed out"))
    println(s"total ${(System.nanoTime() - t0) / 1000000} ms")
  }
}
