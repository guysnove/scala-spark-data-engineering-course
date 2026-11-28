// Independent B: a Validator type class with two instances and a generic validateAll.
object ValidatorTC {
  trait Validator[A] { def validate(a: A): List[String] }
  case class Customer(id: String, name: String, email: String)
  case class Account(number: String, opening: BigDecimal)

  implicit val customerV: Validator[Customer] = c =>
    List(if (c.name.trim.isEmpty) Some(s"${c.id}: empty name") else None, if (!c.email.contains("@")) Some(s"${c.id}: bad email '${c.email}'") else None).flatten
  implicit val accountV: Validator[Account] = a =>
    List(if (!a.number.matches("NW-\\d{4}")) Some(s"bad account number '${a.number}'") else None, if (a.opening < 0) Some(s"${a.number}: negative opening") else None).flatten

  def validateAll[A: Validator](xs: List[A]): List[String] = xs.flatMap(implicitly[Validator[A]].validate)   // [A: Validator] = "needs an instance"

  def main(args: Array[String]): Unit = {
    println(validateAll(List(Customer("C001", "Amara", "amara@example.com"), Customer("C002", " ", "ben.example.com"))))
    println(validateAll(List(Account("NW-1001", 250), Account("NW-12", -5))))
  }
}
