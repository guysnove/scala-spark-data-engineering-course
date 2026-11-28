// Generics: write code once, for any type. [A] is a type parameter.
object Generics {
  case class Page[A](items: List[A], number: Int, size: Int) {       // a generic class
    def map[B](f: A => B): Page[B] = Page(items.map(f), number, size)
  }

  def firstOr[A](xs: List[A], default: A): A = xs.headOption.getOrElse(default)      // a generic function

  def paginate[A](xs: List[A], size: Int): List[Page[A]] =
    xs.grouped(size).zipWithIndex.map { case (items, i) => Page(items, i + 1, size) }.toList

  trait HasAmount { def amount: BigDecimal }
  case class Payment(merchant: String, amount: BigDecimal) extends HasAmount
  case class Refund(reason: String, amount: BigDecimal) extends HasAmount

  def total[A <: HasAmount](xs: List[A]): BigDecimal = xs.map(_.amount).sum        // an upper bound: A must be a HasAmount

  def main(args: Array[String]): Unit = {
    println(s"${firstOr(List(3, 4), 0)} ${firstOr(List[String](), "none")}")
    val pages = paginate(List("T1", "T2", "T3", "T4", "T5"), 2)
    pages.foreach(p => println(s"page ${p.number}: ${p.items}"))
    println(pages.head.map(_.toLowerCase))
    println(s"payments ${total(List(Payment("RailCo", 42), Payment("FreshMart", 18)))}; refunds ${total(List(Refund("late train", 12)))}")
  }
}
