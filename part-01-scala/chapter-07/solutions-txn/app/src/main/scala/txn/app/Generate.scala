package txn.app

import java.io.PrintWriter
import scala.util.{Random, Using}

/** Writes a large synthetic transaction file, for performance testing and profiling. */
object Generate {
  def main(args: Array[String]): Unit = {
    val n          = args.headOption.map(_.toInt).getOrElse(200000)
    val path       = args.lift(1).getOrElse("data/input/large.csv")
    val r          = new Random(42)
    val accounts   = Vector("NW-1001", "NW-2001", "NW-3001", "NW-4001")
    val categories = Vector("GROCERIES", "TRAVEL", "UTILITIES", "EATING_OUT", "SUBSCRIPTIONS")
    Using.resource(new PrintWriter(path, "UTF-8")) { w =>
      w.println("id,date,account,type,category,amount")
      for (i <- 1 to n) {
        val deposit = i % 10 == 0
        val amount  = if (deposit) 900 + r.nextInt(2000) else 1 + r.nextInt(6000) / 100.0
        w.println(f"L$i%07d,2026-11-${1 + r.nextInt(30)}%02d,${accounts(r.nextInt(4))},${if (deposit) "DEPOSIT"
          else "PAYMENT"},${if (deposit) "SALARY" else categories(r.nextInt(5))},$amount%.2f")
      }
    }
    println(s"wrote $n lines to $path")
  }
}
