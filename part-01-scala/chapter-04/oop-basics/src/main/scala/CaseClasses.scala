// Case classes: the data engineer's favourite. Immutable records with equality, copy and pattern matching built in.
class PlainCustomer(val id: String, val name: String)
case class Customer(id: String, name: String, city: String, loyal: Boolean = false)

object CaseClasses {
  def main(args: Array[String]): Unit = {
    val p1 = new PlainCustomer("C001", "Amara"); val p2 = new PlainCustomer("C001", "Amara")
    println(s"plain class:  $p1 == $p2 ? ${p1 == p2}")

    val c1 = Customer("C001", "Amara Okafor", "Cardiff")        // no "new"
    val c2 = Customer("C001", "Amara Okafor", "Cardiff")
    println(s"case class:   $c1")
    println(s"c1 == c2 ? ${c1 == c2}")                         // compared by content

    val moved = c1.copy(city = "Bristol")                      // a changed copy; c1 is unchanged
    println(s"copy:         $moved   (original still ${c1.city})")

    val described = moved match {
      case Customer(_, name, "Bristol", _)  => s"$name is in Bristol"
      case Customer(_, name, _, true)       => s"$name is a loyal customer"
      case Customer(_, name, city, _)       => s"$name lives in $city"
    }
    println(s"match:        $described")
    println(s"fields:       ${c1.productElementNames.zip(c1.productIterator).toList}")
  }
}
