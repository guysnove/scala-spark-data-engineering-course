// Scope: where a name can be seen.
object Scope {
  val bankName = "Northwind Savings"            // visible everywhere in this object

  def statementHeader(month: String): String = {
    val title = s"$bankName — statement for $month"   // title only exists inside this function
    title.toUpperCase
  }

  def main(args: Array[String]): Unit = {
    println(statementHeader("November"))
    val total = 10
    if (total > 5) {
      val message = "inside the if block"         // only visible inside these braces
      println(message)
    }
    // println(message)   // would not compile: not found: value message
    {
      val total = 99                                // a NEW total, hiding the outer one (shadowing)
      println(s"inner total = $total")
    }
    println(s"outer total = $total")
  }
}
