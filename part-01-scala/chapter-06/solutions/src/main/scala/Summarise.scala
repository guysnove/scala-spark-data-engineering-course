// Guided 2: one generic function for any list of Eithers.
object Summarise {
  def summarise[E, A](results: List[Either[E, A]]): (Int, Int, List[E]) = {
    val (errors, values) = results.partitionMap(identity)
    (values.size, errors.size, errors.take(3))
  }

  def main(args: Array[String]): Unit = {
    println(summarise(List(Right(1), Left("x"), Right(2))))
    val lines = List("100", "abc", "-5", "7.5", "", "x")
    println(summarise(lines.map(FxConverter.amount)))
  }
}
