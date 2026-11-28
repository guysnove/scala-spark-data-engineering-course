// Concurrency and thread safety: what happens when threads change the same variable.
import java.util.concurrent.atomic.AtomicLong
import scala.concurrent.{Await, Future}
import scala.concurrent.ExecutionContext.Implicits.global
import scala.concurrent.duration._

object ThreadSafety {
  val workers = 4; val perWorker = 5000000
  def runAll(step: () => Unit): Unit = {
    val startGate = new java.util.concurrent.CountDownLatch(1)          // hold every worker until all are ready, so they overlap
    val jobs = (1 to workers).map(_ => Future { startGate.await(); for (_ <- 1 to perWorker) step() })
    startGate.countDown()
    Await.result(Future.sequence(jobs), 60.seconds)
  }

  @volatile var unsafeTotal = 0L                            // shared, mutable, unprotected (@volatile: every thread sees the latest value)
  val atomicTotal = new AtomicLong(0)                       // shared, but updated atomically
  var lockedTotal = 0L
  private val lock = new Object

  def main(args: Array[String]): Unit = {
    println(s"expected        ${workers * perWorker}")
    runAll(() => unsafeTotal += 1)                          // read, add, write: three steps another thread can interleave
    println(s"unsafe var      $unsafeTotal")
    runAll(() => atomicTotal.incrementAndGet())
    println(s"AtomicLong      ${atomicTotal.get}")
    runAll(() => lock.synchronized { lockedTotal += 1 })    // only one thread at a time inside
    println(s"synchronized    $lockedTotal")
    // the functional alternative: no shared state at all — each job returns its own result
    val partials = (1 to workers).map(_ => Future((1 to perWorker).foldLeft(0L)((acc, _) => acc + 1)))
    println(s"no shared state ${Await.result(Future.sequence(partials), 60.seconds).sum}")
  }
}
