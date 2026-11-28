// Pattern matching: choosing by the shape or value of something.
object Matching {
  def main(args: Array[String]): Unit = {
    // 1. matching values
    val code = "WD"
    val description = code match {
      case "DP" => "deposit"
      case "WD" => "withdrawal"
      case "TR" => "transfer"
      case _    => "unknown"          // _ matches anything else
    }
    println(s"$code means $description")

    // 2. several values in one case, and a guard (if) on a case
    val amount = 2500
    val size = amount match {
      case 0                 => "nothing"
      case a if a < 0        => "negative: invalid"
      case a if a <= 1000    => "small"
      case a if a <= 10000   => "medium"
      case _                 => "large"
    }
    println(s"$amount is $size")

    // 3. matching on type
    val values: List[Any] = List(42, "42", 42.0, true)
    for (v <- values) {
      val kind = v match {
        case i: Int     => s"an Int, doubled: ${i * 2}"
        case s: String  => s"a String of length ${s.length}"
        case d: Double  => s"a Double: $d"
        case other      => s"something else: $other"
      }
      println(kind)
    }

    // 4. a tuple: matching two things at once
    val dayAndType = ("SAT", "WD")
    val rule = dayAndType match {
      case ("SAT" | "SUN", "WD") => "weekend withdrawal: lower limit"
      case (_, "WD")             => "weekday withdrawal: normal limit"
      case _                     => "no special rule"
    }
    println(rule)
  }
}
