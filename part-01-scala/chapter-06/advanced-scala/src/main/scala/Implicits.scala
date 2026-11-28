// Scala 2 implicits: implicit parameters, type classes, and extension methods.
object Implicits {
  // 1. An implicit parameter: passed automatically if a matching implicit value is in scope.
  case class RunContext(runId: String, dryRun: Boolean)
  def log(message: String)(implicit ctx: RunContext): String = s"[${ctx.runId}${if (ctx.dryRun) " DRY" else ""}] $message"

  // 2. A type class: behaviour for a type, defined OUTSIDE the type.
  trait Show[A] { def show(a: A): String }
  object Show {
    implicit val showAmount: Show[BigDecimal] = a => f"£$a%,.2f"
    implicit val showDate: Show[java.time.LocalDate] = d => d.toString.replace("-", "/")
    implicit def showList[A](implicit s: Show[A]): Show[List[A]] = xs => xs.map(s.show).mkString("[", ", ", "]")  // built from another instance
  }
  def render[A](a: A)(implicit s: Show[A]): String = s.show(a)

  // 3. An implicit class adds methods to an existing type (an "extension method").
  implicit class MoneyOps(val amount: BigDecimal) extends AnyVal {
    def vat: BigDecimal = (amount * BigDecimal("0.2")).setScale(2, BigDecimal.RoundingMode.HALF_UP)
  }

  def main(args: Array[String]): Unit = {
    implicit val ctx: RunContext = RunContext("run-0042", dryRun = true)
    println(log("ingestion started"))                                   // ctx passed automatically
    println(log("explicit context")(RunContext("manual", dryRun = false)))
    println(render(BigDecimal("1234567.5")))
    println(render(java.time.LocalDate.of(2026, 11, 28)))
    println(render(List(BigDecimal(10), BigDecimal("2500.75"))))
    println(s"VAT on £420: ${BigDecimal(420).vat}")
  }
}
