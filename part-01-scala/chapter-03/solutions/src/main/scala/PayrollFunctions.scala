// Guided 3 (solution): Chapter 2's payroll, refactored into functions. Same invented rules, same results.
import scala.io.StdIn
import scala.math.BigDecimal.RoundingMode

object PayrollFunctions {
  val standardHours = BigDecimal("40"); val overtimeFactor = BigDecimal("1.5")
  val taxFreePerWeek = BigDecimal("240.00"); val taxRate = BigDecimal("0.20"); val pensionRate = BigDecimal("0.05")
  val mileageRate = BigDecimal("0.45"); val mealLimit = BigDecimal("25.00")

  def round(x: BigDecimal): BigDecimal = x.setScale(2, RoundingMode.HALF_UP)
  def grossPay(rate: BigDecimal, hours: BigDecimal): BigDecimal = {
    val normal = hours.min(standardHours) * rate
    val overtime = (hours - standardHours).max(0) * rate * overtimeFactor
    round(normal + overtime)
  }
  def tax(gross: BigDecimal): BigDecimal = round((gross - taxFreePerWeek).max(0) * taxRate)
  def pension(gross: BigDecimal): BigDecimal = round(gross * pensionRate)
  def expenses(miles: BigDecimal, meals: BigDecimal): BigDecimal = round(miles * mileageRate) + round(meals.min(mealLimit))

  def readNumber(prompt: String, max: Double): BigDecimal = {
    var result: BigDecimal = -1
    while (result < 0) {
      print(prompt)
      val text = StdIn.readLine().trim
      text.toDoubleOption match {
        case Some(x) if x >= 0 && x <= max => result = BigDecimal(text)
        case _ => println(s"  \"$text\" is not a valid number between 0 and $max. Try again.")
      }
    }
    result
  }

  def main(args: Array[String]): Unit = {
    print("Employee name: "); val name = StdIn.readLine().trim
    val rate  = readNumber("Hourly rate (£): ", 500)
    val hours = readNumber("Hours worked this week: ", 100)
    val miles = readNumber("Miles driven for work: ", 5000)
    val meals = readNumber("Meal receipts (£): ", 1000)
    val gross = grossPay(rate, hours)
    val net = gross - tax(gross) - pension(gross)
    println(s"$name: gross £$gross, tax £${tax(gross)}, pension £${pension(gross)}, net £$net, expenses £${expenses(miles, meals)}, total £${net + expenses(miles, meals)}")
  }
}
