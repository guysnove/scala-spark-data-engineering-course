package solutions

/** Independent A: time just to READ a dataset once, at 500 MB/s per machine (a calculation, not a measurement). */
object Estimate {
  def main(args: Array[String]): Unit = {
    val mbPerSecond = 500.0
    println(f"${"data"}%8s ${"machines"}%9s ${"read time"}%14s")
    for (tb <- List(1, 10, 100); machines <- List(1, 10, 100, 1000)) {
      val seconds = tb * 1000000.0 / (mbPerSecond * machines)
      val text = if (seconds >= 86400) f"${seconds / 86400}%.1f days" else if (seconds >= 3600) f"${seconds / 3600}%.1f hours" else if (seconds >= 60) f"${seconds / 60}%.1f minutes" else f"$seconds%.1f seconds"
      println(f"${s"$tb TB"}%8s $machines%9d $text%14s")
    }
  }
}
