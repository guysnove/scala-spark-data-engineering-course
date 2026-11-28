// Sequences: Seq is the general idea; List, Vector and Range are kinds of Seq.
object Sequences {
  def describe(xs: Seq[Int]): String = s"${xs.getClass.getSimpleName}: first ${xs.head}, size ${xs.size}"

  def main(args: Array[String]): Unit = {
    val l: Seq[Int] = List(10, 20, 30)
    val v: Seq[Int] = Vector(10, 20, 30)
    val r: Seq[Int] = 1 to 5
    for (xs <- List(l, v, r)) println(describe(xs))
    val days = Vector("MON", "TUE", "WED", "THU", "FRI")
    println(s"days(3) = ${days(3)}; updated: ${days.updated(0, "Mon")}; original: $days")
    println(s"Seq(1, 2, 3) is a ${Seq(1, 2, 3).getClass.getSimpleName}")
  }
}
