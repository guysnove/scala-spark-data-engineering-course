// Equality: what == means for plain classes, for classes that define equals, and for case classes.
class PlainCard(val number: String)

class Card(val number: String) {
  override def equals(other: Any): Boolean = other match {
    case c: Card => c.number == number                    // equal when the numbers are equal
    case _       => false
  }
  override def hashCode: Int = number.hashCode              // equal objects MUST have equal hash codes
}

case class CaseCard(number: String)

object Equality {
  def main(args: Array[String]): Unit = {
    val p1 = new PlainCard("4000-0001"); val p2 = new PlainCard("4000-0001")
    println(s"plain:  p1 == p2 ${p1 == p2}   p1 == p1 ${p1 == p1}")
    val c1 = new Card("4000-0001"); val c2 = new Card("4000-0001")
    println(s"equals: c1 == c2 ${c1 == c2}   c1 eq c2 ${c1 eq c2}   Set size ${Set(c1, c2).size}")
    val k1 = CaseCard("4000-0001"); val k2 = CaseCard("4000-0001")
    println(s"case:   k1 == k2 ${k1 == k2}   k1 eq k2 ${k1 eq k2}   Set size ${Set(k1, k2).size}")
    println(s"plain Set size ${Set(p1, p2).size}   Map lookup ${Map(k1 -> "Amara").get(CaseCard("4000-0001"))}")
  }
}
