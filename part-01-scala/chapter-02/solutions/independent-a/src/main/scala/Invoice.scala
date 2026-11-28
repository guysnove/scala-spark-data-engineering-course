// Independent exercise A (solution): an invoice calculator. VAT at 20% is used as a simple example rate.
import scala.io.StdIn
import scala.math.BigDecimal.RoundingMode

object Invoice {
  def main(args: Array[String]): Unit = {
    val vatRate = BigDecimal("0.20")
    print("Product: ");           val product  = StdIn.readLine().trim
    print("Quantity: ");          val quantity = BigDecimal(StdIn.readLine().trim)
    print("Unit price (£): ");    val price    = BigDecimal(StdIn.readLine().trim)
    print("Discount (%): ");      val discountPct = BigDecimal(StdIn.readLine().trim)

    val lineTotal = (quantity * price).setScale(2, RoundingMode.HALF_UP)
    val discount  = (lineTotal * discountPct / 100).setScale(2, RoundingMode.HALF_UP)
    val subtotal  = lineTotal - discount
    val vat       = (subtotal * vatRate).setScale(2, RoundingMode.HALF_UP)
    val total     = subtotal + vat

    val line = "-" * 40
    println(line)
    println(f"${s"$product x $quantity @ £$price"}%-28s £$lineTotal%10s")
    println(f"${s"Discount $discountPct%"}%-28s-£$discount%10s")
    println(f"${"Subtotal"}%-28s £$subtotal%10s")
    println(f"${"VAT 20%"}%-28s £$vat%10s")
    println(line)
    println(f"${"TOTAL"}%-28s £$total%10s")
  }
}
