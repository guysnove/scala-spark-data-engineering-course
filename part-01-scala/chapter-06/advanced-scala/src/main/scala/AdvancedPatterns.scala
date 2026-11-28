// Advanced pattern matching: sequences, alternatives, regular expressions and your own extractors.
object AdvancedPatterns {
  // A custom extractor: unapply decides whether a value matches, and what to pull out of it.
  object AccountNumber {
    def unapply(s: String): Option[(String, Int)] = s.split("-") match {
      case Array(bank, digits) if digits.forall(_.isDigit) && digits.length == 4 => Some((bank, digits.toInt))
      case _                                                                     => None
    }
  }
  val IsoDate = """(\d{4})-(\d{2})-(\d{2})""".r                // a regular expression with three groups

  def describe(fields: List[String]): String = fields match {
    case Nil                              => "empty line"
    case List(single)                     => s"one field: $single"
    case "HEADER" :: rest                 => s"header with ${rest.size} more fields"
    case id :: _ :: AccountNumber(bank, n) :: _ if n >= 3000 => s"$id: premium-range account $n at $bank"
    case id :: IsoDate(y, m, _) :: _      => s"$id: dated month $m of $y"
    case first :: second :: _ :: Nil      => s"exactly three fields, starting $first, $second"
    case _                                => s"${fields.size} fields"
  }

  def kind(code: String): String = code match {
    case "DP" | "DEPOSIT"                 => "money in"                     // alternatives
    case "WD" | "PAY" | "PAYMENT"         => "money out"
    case other                            => s"unknown ($other)"
  }

  def main(args: Array[String]): Unit = {
    val lines = List("", "solo", "HEADER,a,b,c", "T1,2026-11-02,NW-3001,50", "T2,2026-11-03,NW-1001,20", "a,b,c", "T3,bad-date,NW-1001,5,x")
    for (l <- lines) println(f"${"\"" + l + "\""}%-28s -> ${describe(if (l.isEmpty) Nil else l.split(",").toList)}")
    println(List("DP", "PAY", "XX").map(kind))
    "NW-2001" match { case AccountNumber(bank, n) => println(s"bank $bank, number $n"); case _ => println("no match") }
    "NW-20X1" match { case AccountNumber(bank, n) => println(s"bank $bank, number $n"); case _ => println("NW-20X1: no match") }
  }
}
