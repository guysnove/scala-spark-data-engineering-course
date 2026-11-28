# Chapter 4 Workbook — Object-Oriented Programming with Scala

Video: `Chapter_04_Object_Oriented_Programming_with_Scala.mp4`. Code: `code/oop-basics` (one program per topic, including the extra topics `Equality`, `Patterns`, `Objects`, `Stackable`; `broken/` holds the two programs that fail on purpose), `code/bank-system` (the project; `extensions/` holds the two extensions), `code/solutions`, `code/solutions-bank`.

## Learning objectives
Classes, objects, constructors and `val` fields · encapsulation with `private`, `private[pkg]` and `require` · inheritance, abstract classes, `override`, polymorphism · traits and mixing in several (`extends A with B`) · objects and companion objects, `apply` factories, private constructors · case classes: equality, `copy`, `toString`, pattern matching · sealed traits and algebraic data types; exhaustiveness warnings · composition over inheritance · design principles: single responsibility, open/closed, program to an interface, make invalid states impossible.

## Syntax card
```scala
class BankAccount(val owner: String, val number: String, opening: BigDecimal) {
  private var balance = opening                       // hidden state
  def deposit(amount: BigDecimal): Unit = {
    require(amount > 0, s"deposit must be positive, got $amount")
    balance += amount
  }
  override def toString = s"$number ($owner): £$balance"
}

abstract class Account(val number: String) { def kind: String }        // must be extended
class CurrentAccount(n: String) extends Account(n) { def kind = "current" }

trait Named { def name: String; def label: String = name.toUpperCase }
class Branch(val name: String) extends Named with Auditable             // one class, many traits

class Money private (val pence: Long)                                  // private constructor
object Money { def apply(pounds: Int, pence: Int) = new Money(pounds * 100L + pence) }   // companion

case class Customer(id: String, name: String, city: String, loyal: Boolean = false)
c.copy(city = "Bristol")        c1 == c2  // by content

sealed trait Transaction { def amount: BigDecimal }
case class Deposit(amount: BigDecimal, source: String) extends Transaction
def effect(t: Transaction) = t match { case Deposit(a, _) => a; case Withdrawal(a, _) => -a /* … every case */ }
```

## Which tool when?
| You need | Use |
|---|---|
| a record of data | case class |
| one of a fixed set of shapes | sealed trait + case classes / case objects |
| a capability several classes share | trait |
| a shared base with constructor parameters and state | abstract class |
| exactly one instance; utilities; `main` | object |
| factories and shared values for a class | companion object |
| varying behaviour inside an object | composition: a field whose type is a trait |

## Real results from the course machine
| Run | Result |
|---|---|
| `Classes` | NW-1001 £350.00; Ben withdraws £60 → false, £25 → true; `deposit(-5)` refused: "requirement failed: deposit must be positive, got -5" |
| `PrivateAccess` (broken) | `variable balance in class BankAccount cannot be accessed as a member of BankAccount` |
| `Inheritance` | current NW-2001 £−150.00 (accepted); savings NW-2002 £953.17 after interest; savings with £100 refuses £250 |
| `Traits` | `CARDIFF BAY: List(opened at 09:00, cash delivered)`; FlatFee 1.00; PercentFee 2.50 |
| `Companion` | total £12.35; a week £44.75; £1,234,567.89; parse "£12.50" → Some; "12.5" → None |
| `CaseClasses` | plain objects `==` false; case class `==` true; copy to Bristol, original unchanged |
| `Equality` | plain `p1 == p2` false; with equals/hashCode true, `eq` false, Set size 1; case class the same with no code; plain Set size 2 |
| `Patterns` | nested pattern flags Ben's £420; binder shows card 0003; type patterns; Option: NW-9999 → no such account; 4 purchases, £2900 |
| `Objects` | `main starts` printed before `(BankConfig is being created now)`; NW-1001, NW-1002 |
| `Stackable` (optional) | fee on £10 = £0.50 (minimum), £100 = £2.00, £1000 = £5.00 (cap) |
| `Sealed` | balance 250 → 2100 → 1700 → 1200 → 1185.00 |
| `MissingCase` (broken) | warning `match may not be exhaustive … Fee(_, _)`; at run time `scala.MatchError: Fee(15.00,overdraft)` |
| `Composition` | Saver £3.33 / £26.67; Saver Plus £1.67 / £33.33 per month on £1,000 / £8,000 |
| bank-system | 9 accepted (2 with a £15 fee), 5 rejected; NW-1001 −135.00 · NW-1002 3400.00 · NW-2001 −75.00 · NW-3001 2800.00 |
| + StudentPaymentCap(300) | Ben's £420 rejected; his groceries accepted; NW-2001 ends at 330.00 |
| + StandingOrder | `Ledger.scala:48:11: match may not be exhaustive … StandingOrder(_, _, _, _)`; one new case → clean compile |

## Troubleshooting
| You see | Cause | Fix |
|---|---|---|
| `… cannot be accessed as a member of …` | the field is private | use a public method |
| `value x is not a member of …` | constructor parameter without `val` | add `val` (case classes do this automatically) |
| `class X needs to be abstract, since method m … is not defined` | an abstract member is missing | implement it |
| `method m needs 'override' modifier` | replacing a concrete method | write `override` |
| `illegal inheritance from sealed trait` | subtype in a different file | move it into the sealed trait's file |
| `match may not be exhaustive` | a case is missing | add it; consider `-Xfatal-warnings` |
| `MatchError` at run time | the warning above was ignored | add the case |
| `not found: type Customer` | missing `package` line or import | `package bank` / `import bank._` |
