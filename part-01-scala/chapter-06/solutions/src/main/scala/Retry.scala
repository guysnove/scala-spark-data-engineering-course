// Independent A: retry a failing Future up to n times.
import java.util.concurrent.atomic.AtomicInteger
import scala.concurrent.{Await, Future}
import scala.concurrent.ExecutionContext.Implicits.global
import scala.concurrent.duration._

object Retry {
  def retry[A](times: Int)(op: () => Future[A]): Future[A] =
    op().recoverWith { case e if times > 1 => println(s"  failed (${e.getMessage}); ${times - 1} attempts left"); retry(times - 1)(op) }

  def main(args: Array[String]): Unit = {
    val calls = new AtomicInteger(0)
    val flaky = () => Future { val n = calls.incrementAndGet(); if (n < 3) throw new RuntimeException(s"attempt $n failed"); s"succeeded on attempt $n" }
    println(Await.result(retry(5)(flaky), 5.seconds))
    calls.set(0)
    println(Await.result(retry(2)(flaky).recover { case e => s"gave up: ${e.getMessage}" }, 5.seconds))
  }
}
