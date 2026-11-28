// Independent C: how does contains scale? Real timings; your numbers will differ.
object MeasureContains {
  def time(work: => Int): Double = { val t0 = System.nanoTime(); work; (System.nanoTime() - t0) / 1e6 }

  def main(args: Array[String]): Unit = {
    for (round <- 1 to 2; n <- List(1000, 10000, 100000)) {
      val l = (1 to n).toList; val v = (1 to n).toVector; val s = (1 to n).toSet
      def lookups(c: Int => Boolean) = (1 to 10000).count(i => c(n - i % 1000))
      val (tl, tv, ts) = (time(lookups(l.contains)), time(lookups(v.contains)), time(lookups(s.contains)))
      if (round == 2) println(f"n = $n%7d   List $tl%9.2f ms   Vector $tv%9.2f ms   Set $ts%6.2f ms")
    }
  }
}
