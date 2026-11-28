package fundamentals

import java.io.File
import scala.io.Source
import scala.util.Using

/** The single-machine way: one program, one thread, reading every file itself. */
object SingleMachine {
  def files(dir: String): List[File] = new File(dir).listFiles().filter(_.getName.endsWith(".csv")).sortBy(_.getName).toList

  def main(args: Array[String]): Unit = {
    val mode = args.headOption.getOrElse("stream")
    val t0 = System.nanoTime()
    val totals: Map[String, BigDecimal] = mode match {
      case "load-all" =>                                  // read EVERYTHING into memory first
        val all = files("data/transactions").flatMap(f => Using.resource(Source.fromFile(f))(_.getLines().drop(1).toList))
        println(f"loaded ${all.size}%,d lines into memory")
        all.map(_.split(",")).groupMapReduce(_(3))(a => BigDecimal(a(4)))(_ + _)
      case _ =>                                           // stream: one line at a time, one running total per category
        files("data/transactions").foldLeft(Map.empty[String, BigDecimal]) { (acc, f) =>
          Using.resource(Source.fromFile(f))(_.getLines().drop(1).foldLeft(acc) { (m, line) =>
            val a = line.split(","); m.updated(a(3), m.getOrElse(a(3), BigDecimal(0)) + BigDecimal(a(4)))
          })
        }
    }
    totals.toList.sorted.foreach { case (c, t) => println(f"  $c%-11s $t%,18.2f") }
    println(f"single machine ($mode): ${(System.nanoTime() - t0) / 1e9}%.1f s on 1 thread")
  }
}
