// Independent B (solution): thousands separators, recursively.
object Thousands {
  def withCommas(n: Long): String =
    if (n < 0) "-" + withCommas(-n)
    else if (n < 1000) n.toString                                  // base case: no separator needed
    else withCommas(n / 1000) + "," + f"${n % 1000}%03d"           // the rest, then the last three digits (keeping zeros)

  def main(args: Array[String]): Unit =
    for (n <- List(0L, 999L, 1000L, 1234567L, 1000000L, -45020L)) println(f"$n%10d -> ${withCommas(n)}")
}
