// Chapter 2 project: weekly payroll and expense calculator for Northwind Corner Shops.
// The pay rules below are INVENTED for this exercise. They are not real tax rules.
import scala.io.StdIn
import scala.math.BigDecimal.RoundingMode

object Payroll {
  def main(args: Array[String]): Unit = {
    // ---- 1. The company's rules (fixed values, so: val)
    val standardHours   = BigDecimal("40")     // hours per week paid at the normal rate
    val overtimeFactor  = BigDecimal("1.5")    // overtime pays one and a half times the rate
    val taxFreePerWeek  = BigDecimal("240.00") // pay below this is not taxed
    val taxRate         = BigDecimal("0.20")   // 20% on pay above the tax-free amount
    val pensionRate     = BigDecimal("0.05")   // 5% of gross pay goes to the pension
    val mileageRate     = BigDecimal("0.45")   // travel paid per mile
    val mealLimit       = BigDecimal("25.00")  // meals refunded up to this per week
    val levyThreshold   = BigDecimal("500.00") // GUIDED 4: training levy on pay above this
    val levyRate        = BigDecimal("0.02")   // GUIDED 4: 2%

    // ---- 2. Read this week's facts from the keyboard
    print("Employee name: ")
    val name = StdIn.readLine().trim
    print("Hourly rate (£): ")
    val rate = BigDecimal(StdIn.readLine().trim)
    print("Hours worked this week: ")
    val hours = BigDecimal(StdIn.readLine().trim)
    print("Miles driven for work: ")
    val miles = BigDecimal(StdIn.readLine().trim)
    print("Meal receipts (£): ")
    val meals = BigDecimal(StdIn.readLine().trim)

    // ---- 3. Calculate (no if-statements yet: min and max do the choosing)
    val normalHours   = hours.min(standardHours)
    val overtimeHours = (hours - standardHours).max(0)
    val normalPay     = normalHours * rate
    val overtimePay   = overtimeHours * rate * overtimeFactor
    val gross         = (normalPay + overtimePay).setScale(2, RoundingMode.HALF_UP)

    val taxable  = (gross - taxFreePerWeek).max(0)
    val tax      = (taxable * taxRate).setScale(2, RoundingMode.HALF_UP)
    val pension  = (gross * pensionRate).setScale(2, RoundingMode.HALF_UP)
    val levy     = ((gross - levyThreshold).max(0) * levyRate).setScale(2, RoundingMode.HALF_UP)   // GUIDED 4
    val netPay   = gross - tax - pension - levy

    val travel   = (miles * mileageRate).setScale(2, RoundingMode.HALF_UP)
    val mealsPaid = meals.min(mealLimit).setScale(2, RoundingMode.HALF_UP)   // GUIDED 4: always two decimal places
    val expenses = travel + mealsPaid
    val payment  = netPay + expenses
    val gotOvertime = overtimeHours > 0

    // ---- 4. Print the payslip. %-32s pads a label to 32 characters; %10s right-aligns an amount in 10.
    val overtimeRate = (rate * overtimeFactor).setScale(2, RoundingMode.HALF_UP)
    val line = "-" * 44
    println()
    println(line)
    println(s"PAYSLIP  $name")
    println(line)
    println(f"${s"Normal   $normalHours h x £$rate"}%-32s £${normalPay.setScale(2)}%10s")
    println(f"${s"Overtime $overtimeHours h x £$overtimeRate"}%-32s £${overtimePay.setScale(2, RoundingMode.HALF_UP)}%10s")
    println(f"${"Gross pay"}%-32s £$gross%10s")
    println(f"${s"Tax (20% above £$taxFreePerWeek)"}%-32s-£$tax%10s")
    println(f"${"Pension (5%)"}%-32s-£$pension%10s")
    println(f"${"Training levy (2% above £500)"}%-32s-£$levy%10s")
    println(f"${"Net pay"}%-32s £$netPay%10s")
    println(f"${s"Travel   $miles miles x £$mileageRate"}%-32s £$travel%10s")
    println(f"${s"Meals    up to £$mealLimit"}%-32s £$mealsPaid%10s")
    println(line)
    println(f"${"TOTAL PAYMENT"}%-32s £$payment%10s")
    println(s"Overtime this week: $gotOvertime")
  }
}
