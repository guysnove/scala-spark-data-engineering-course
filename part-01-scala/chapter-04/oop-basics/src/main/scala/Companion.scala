// Companion objects: a class and an object with the same name, in the same file.
class Money private (val pence: Long) {                      // private constructor: use the companion instead
  def +(other: Money): Money = new Money(pence + other.pence)
  def *(times: Int): Money = new Money(pence * times)
  override def toString: String = f"£${pence / 100}%,d.${pence % 100}%02d"
}

object Money {                                               // the companion: factory methods and shared values
  val zero: Money = new Money(0)
  def apply(pounds: Int, pence: Int = 0): Money = new Money(pounds * 100L + pence)
  def parse(text: String): Option[Money] = {
    val parts = text.trim.stripPrefix("£").split("\\.")
    if (parts.length == 2 && parts(1).length == 2 && parts(0).forall(_.isDigit) && parts(1).forall(_.isDigit))
      Some(new Money(parts(0).toLong * 100 + parts(1).toLong))
    else None
  }
}

object Companion {
  def main(args: Array[String]): Unit = {
    val coffee = Money(3, 40)                                // calls Money.apply — no "new"
    val lunch = Money(8, 95)
    println(s"coffee $coffee, lunch $lunch, total ${coffee + lunch}")
    println(s"a week of lunches: ${lunch * 5}")
    println(s"a big number: ${Money(1234567, 89)}")
    println(s"parse \"£12.50\": ${Money.parse("£12.50")}")
    println(s"parse \"12.5\":   ${Money.parse("12.5")}")
    println(s"zero: ${Money.zero}")
  }
}
