// The same ideas in Scala 3: enums, given/using, extension methods, top-level definitions, new syntax.
enum Kind:
  case Deposit, Payment, Withdrawal

case class Tx(id: String, kind: Kind, amount: BigDecimal)

trait Show[A]:
  def show(a: A): String

given Show[BigDecimal] with                                    // Scala 3's "implicit val"
  def show(a: BigDecimal): String = f"£$a%,.2f"

def render[A](a: A)(using s: Show[A]): String = s.show(a)     // Scala 3's "implicit parameter"

extension (amount: BigDecimal)                                 // Scala 3's "implicit class"
  def vat: BigDecimal = (amount * BigDecimal("0.2")).setScale(2, BigDecimal.RoundingMode.HALF_UP)

def signed(t: Tx): BigDecimal = t.kind match                   // optional braces: indentation shows the structure
  case Kind.Deposit => t.amount
  case _            => -t.amount

@main def scala3Demo(): Unit =                                 // a top-level main: no object needed
  val txs = List(Tx("T1", Kind.Deposit, 1850), Tx("T2", Kind.Payment, 1240), Tx("T3", Kind.Withdrawal, 300))
  println(s"kinds: ${Kind.values.toList}")
  println(s"net: ${render(txs.map(signed).sum)}")
  println(s"VAT on £420: ${BigDecimal(420).vat}")
  println(s"Kind.valueOf(\"Payment\") = ${Kind.valueOf("Payment")}")
