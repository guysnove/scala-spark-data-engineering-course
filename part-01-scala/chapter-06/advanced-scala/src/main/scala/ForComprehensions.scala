// for-comprehensions: one syntax for Option, Either, List (and Future) — it becomes flatMap and map.
object ForComprehensions {
  val owners   = Map("NW-1001" -> "C001", "NW-2001" -> "C002")
  val segments = Map("C001" -> "STANDARD", "C002" -> "STUDENT")
  val limits   = Map("STANDARD" -> 200, "STUDENT" -> 100)

  def limitFor(account: String): Option[Int] = for {
    customer <- owners.get(account)
    segment  <- segments.get(customer)
    limit    <- limits.get(segment)
  } yield limit

  def limitForDesugared(account: String): Option[Int] =                // exactly what the compiler writes
    owners.get(account).flatMap(customer => segments.get(customer).flatMap(segment => limits.get(segment).map(limit => limit)))

  def main(args: Array[String]): Unit = {
    println(s"NW-1001: ${limitFor("NW-1001")} ${limitForDesugared("NW-1001")}")
    println(s"NW-9999: ${limitFor("NW-9999")} ${limitForDesugared("NW-9999")}")
    val pairs = for { acc <- List("NW-1001", "NW-2001"); month <- List("Oct", "Nov") if !(acc == "NW-2001" && month == "Oct") } yield s"$acc/$month"
    println(s"List: $pairs")
    def rateOf(ccy: String): Either[String, Int] = Map("GBP" -> 100, "EUR" -> 86).get(ccy).toRight(s"no rate for $ccy")
    println(s"Either, all Right: ${for { a <- rateOf("GBP"); b <- rateOf("EUR") } yield a + b}")
    println(s"Either stops at the first Left: ${for { a <- rateOf("GBP"); b <- rateOf("JPY"); c <- rateOf("XXX") } yield a + b + c}")
  }
}
