// Pattern matching on case classes: nested patterns, binders (@), type patterns, Option and tuples.
case class Person(name: String, segment: String)
case class PayCard(number: String, holder: Person)
case class Purchase(card: PayCard, amount: BigDecimal, merchant: String)

object Patterns {
  def review(p: Purchase): String = p match {
    case Purchase(PayCard(_, Person(name, "STUDENT")), a, _) if a > 300 => s"$name: student purchase over £300"   // nested
    case Purchase(c @ PayCard(_, _), _, "CASINO")                        => s"card ${c.number.takeRight(4)}: blocked merchant"  // binder
    case Purchase(_, a, m) if a > 1000                                => s"large purchase at $m"
    case _                                                            => "ok"
  }

  def kindOf(x: Any): String = x match {                // type patterns
    case n: Int if n < 0 => s"negative Int $n"
    case n: Int          => s"Int $n"
    case s: String       => s"String of length ${s.length}"
    case p: Person       => s"a Person called ${p.name}"
    case _               => "something else"
  }

  def main(args: Array[String]): Unit = {
    val ben = Person("Ben Hughes", "STUDENT"); val chloe = Person("Chloe Martin", "PREMIUM")
    val purchases = List(Purchase(PayCard("4000-0002", ben), BigDecimal(420), "TRAVEL"), Purchase(PayCard("4000-0003", chloe), BigDecimal(50), "CASINO"),
                         Purchase(PayCard("4000-0003", chloe), BigDecimal(2400), "TRAVEL"), Purchase(PayCard("4000-0002", ben), BigDecimal(30), "GROCERIES"))
    for (p <- purchases) println(f"${p.merchant}%-10s ${p.amount}%6s  ${review(p)}")
    for (x <- List[Any](-5, 42, "NW-1001", chloe, 3.14)) println(kindOf(x))
    val lookup = Map("NW-1001" -> "Amara Okafor")
    for (acc <- List("NW-1001", "NW-9999")) lookup.get(acc) match {
      case Some(name) => println(s"$acc belongs to $name")
      case None       => println(s"$acc: no such account")
    }
    val (count, total) = (purchases.size, purchases.map(_.amount).sum)   // a tuple pattern in a val
    println(s"$count purchases, total £$total")
  }
}
