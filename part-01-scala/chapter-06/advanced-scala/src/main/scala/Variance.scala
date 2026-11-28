// Variance: if a Payment is an Event, is a List[Payment] a List[Event]? It depends on how the type is declared.
object Variance {
  sealed trait Event { def id: String }
  case class Payment(id: String, amount: BigDecimal) extends Event
  case class Login(id: String, user: String) extends Event

  class Box[A](val value: A)                 // invariant: Box[Payment] is NOT a Box[Event]
  class Feed[+A](val items: List[A])         // covariant (+A): Feed[Payment] IS a Feed[Event]
  trait Sink[-A] { def write(a: A): String } // contravariant (-A): Sink[Event] IS a Sink[Payment]

  def countEvents(feed: Feed[Event]): Int = feed.items.size
  def logPayment(p: Payment, sink: Sink[Payment]): String = sink.write(p)

  def main(args: Array[String]): Unit = {
    val payments: List[Payment] = List(Payment("T1", 10), Payment("T2", 20))
    val events: List[Event] = payments                        // List is covariant: List[+A]
    println(s"a List[Payment] used as a List[Event]: ${events.size} events")
    println(s"Feed[Payment] passed as Feed[Event]: ${countEvents(new Feed(payments))}")
    val anyEventSink = new Sink[Event] { def write(e: Event) = s"logged event ${e.id}" }
    println(s"Sink[Event] used where a Sink[Payment] is needed: ${logPayment(Payment("T3", 5), anyEventSink)}")
    val box = new Box(Payment("T4", 1))
    println(s"Box holds ${box.value}")
  }
}
