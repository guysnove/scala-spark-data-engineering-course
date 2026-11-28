// Function composition: build a pipeline from small functions with andThen and compose.
object Compose {
  val trim: String => String = _.trim
  val upper: String => String = _.toUpperCase
  val noSpaces: String => String = _.replace(" ", "_")

  val cleanCategory: String => String = trim andThen upper andThen noSpaces       // left to right
  val sameThing: String => String = noSpaces compose upper compose trim           // right to left

  val parse: String => Option[BigDecimal] = s => s.trim.toDoubleOption.map(d => BigDecimal(d))
  val positive: Option[BigDecimal] => Option[BigDecimal] = _.filter(_ > 0)
  val parseAmount: String => Option[BigDecimal] = parse andThen positive

  def main(args: Array[String]): Unit = {
    for (raw <- List("  rent ", "Eating out", "groceries")) println(s"[$raw] -> ${cleanCategory(raw)} / ${sameThing(raw)}")
    for (raw <- List(" 72.40", "-5", "abc")) println(s"[$raw] -> ${parseAmount(raw)}")
  }
}
