// What happens when no case matches.
object NoMatch {
  def main(args: Array[String]): Unit = {
    val code = "XX"
    val description = code match {
      case "DP" => "deposit"
      case "WD" => "withdrawal"
    }
    println(description)
  }
}
