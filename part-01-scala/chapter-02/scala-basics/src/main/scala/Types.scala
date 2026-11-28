// The basic data types, their limits, and two classic surprises.
object Types {
  def main(args: Array[String]): Unit = {
    val employees: Int        = 42                  // whole numbers, about ±2.1 billion
    val salesThisYear: Long   = 3000000000L         // whole numbers, much bigger range
    val temperature: Double   = 21.7                // approximate decimals
    val salary: BigDecimal    = BigDecimal("41250.00") // exact decimals: use for money
    val isFullTime: Boolean   = true                // true or false
    val grade: Char           = 'B'                 // one character
    val name: String          = "Amara Okafor"      // text

    println(s"Int:        $employees")
    println(s"Long:       $salesThisYear")
    println(s"Double:     $temperature")
    println(s"BigDecimal: $salary")
    println(s"Boolean:    $isFullTime")
    println(s"Char:       $grade")
    println(s"String:     $name")

    println(s"Largest Int:      ${Int.MaxValue}")
    println(s"Largest Int + 1:  ${Int.MaxValue + 1}")   // overflow: wraps around!
    println(s"7 / 2 with Ints:  ${7 / 2}")               // whole-number division
    println(s"7 / 2.0:          ${7 / 2.0}")
  }
}
