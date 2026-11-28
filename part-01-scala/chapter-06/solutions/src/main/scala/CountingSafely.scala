// Independent C: counting per account from several Futures — shared mutable Map vs no shared state.
import scala.collection.mutable
import scala.concurrent.{Await, Future}
import scala.concurrent.ExecutionContext.Implicits.global
import scala.concurrent.duration._

object CountingSafely {
  val accounts = Vector("NW-1001", "NW-2001", "NW-3001")
  def batch(seed: Int): Seq[String] = (0 until 200000).map(i => accounts((i * 7 + seed) % 3))

  def main(args: Array[String]): Unit = {
    val batches = (1 to 4).map(batch)
    val expected = batches.flatten.groupMapReduce(identity)(_ => 1)(_ + _)

    val shared = mutable.Map[String, Int]()                                   // NOT thread-safe
    val gate = new java.util.concurrent.CountDownLatch(1)
    val jobs = batches.map(b => Future { gate.await(); b.foreach(a => shared(a) = shared.getOrElse(a, 0) + 1) })
    gate.countDown()
    val sharedOk = scala.util.Try(Await.result(Future.sequence(jobs), 30.seconds)).isSuccess
    println(s"shared mutable Map:  ${shared.toList.sorted}  (finished: $sharedOk)")

    val partials = batches.map(b => Future(b.groupMapReduce(identity)(_ => 1)(_ + _)))         // each Future: its own Map
    val merged = Await.result(Future.sequence(partials), 30.seconds).reduce((m1, m2) => (m1.keySet ++ m2.keySet).map(k => k -> (m1.getOrElse(k, 0) + m2.getOrElse(k, 0))).toMap)
    println(s"no shared state:     ${merged.toList.sorted}")
    println(s"expected:            ${expected.toList.sorted}")
  }
}
