// Collection performance: measured on this machine. Your numbers will differ; the RATIOS are the lesson.
object Performance {
  def time[A](label: String)(work: => A): A = {
    val t0 = System.nanoTime(); val result = work; val ms = (System.nanoTime() - t0) / 1e6
    println(f"  $label%-44s $ms%9.2f ms"); result
  }

  def main(args: Array[String]): Unit = {
    val n = 50000
    for (round <- 1 to 2) {                                    // round 1 warms up the JVM; read round 2
      println(s"round $round")
      time(s"prepend $n to a List (::)") { var l = List[Int](); for (i <- 1 to n) l = i :: l; l.size }
      time(s"append $n to a List (:+)") { var l = List[Int](); for (i <- 1 to n) l = l :+ i; l.size }
      time(s"append $n to a Vector (:+)") { var v = Vector[Int](); for (i <- 1 to n) v = v :+ i; v.size }
      val list = (1 to n).toList; val vector = (1 to n).toVector; val set = (1 to n).toSet
      time("10,000 lookups by position: List") { var s = 0L; for (i <- 1 to 10000) s += list(n - 1 - i % 100); s }
      time("10,000 lookups by position: Vector") { var s = 0L; for (i <- 1 to 10000) s += vector(n - 1 - i % 100); s }
      time("10,000 contains: List") { (1 to 10000).count(i => list.contains(n - i % 100)) }
      time("10,000 contains: Set") { (1 to 10000).count(i => set.contains(n - i % 100)) }
    }
  }
}
