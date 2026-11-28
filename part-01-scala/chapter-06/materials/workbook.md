# Chapter 6 Workbook — Advanced Scala Programming and Type-Safe Applications

Video: `Chapter_06_Advanced_Scala_Programming_and_Type_Safe_Applications.mp4`. Code: `code/advanced-scala` (one program per topic; `broken/` Invariant, MissingImplicit), `code/scala3-demo` (Scala 3.3.6), `code/async-ingestion` (the project; `extensions/README.txt` the future-date extension), `code/solutions`, `code/solutions-ingestion`.

## Learning objectives
Advanced pattern matching (sequence patterns, alternatives, regexes, extractors) · generics and bounds · variance (+A, −A) · Option, Try, Either · error modelling and safe parsing · exceptions, `finally`, `Using` · for-comprehensions (flatMap/map) · currying and partial application · implicit parameters, type classes, extension methods · Java interop and `null` · Futures, ExecutionContexts, timeouts · concurrency and thread safety · parallel performance · Scala 2 vs Scala 3.

## Syntax card
```scala
object AccountNumber { def unapply(s: String): Option[(String, Int)] = … }      // custom extractor
x match { case "DP" | "DEPOSIT" => …; case head :: rest => …; case Iso(y, m, d) => … }
def firstOr[A](xs: List[A], default: A): A        def total[A <: HasAmount](xs: List[A])
class Feed[+A]   trait Sink[-A]   class Box[A]       // co-, contra-, invariant
Try(BigDecimal(s)).toEither          opt.toRight(MyError(...))      Either.cond(ok, value, error)
for { a <- ea; b <- eb } yield a + b   // = ea.flatMap(a => eb.map(b => a + b))
def fee(rate: BigDecimal)(amount: BigDecimal)       val student = fee(BigDecimal("0.005")) _
def render[A](a: A)(implicit s: Show[A])            implicit class MoneyOps(val a: BigDecimal) extends AnyVal
import scala.concurrent.ExecutionContext.Implicits.global
Future { … }   Future.sequence(fs)   f.recover { case e => … }   Await.result(f, 5.seconds)
Using(Source.fromFile(path))(_.getLines().toList)    // closes the file, returns Try
```

## Real results from the course machine
| Run | Result |
|---|---|
| `AdvancedPatterns` | NW-3001 → "premium-range account 3001 at NW"; NW-20X1 → no match |
| `OptionTryEither` | `Try("12,50")` → Failure(NumberFormatException…); validate(-5) → Left(-5 must be positive) |
| `ErrorModel` | 2 valid; line 2 bad date, line 3 bad amount, line 4 wrong field count |
| `Invariant` (broken) | type mismatch … `class Box is invariant in type A` |
| `MissingImplicit` (broken) | `could not find implicit value for parameter s: …Show[Int]` |
| `Futures` | two 800 ms jobs combined in ≈1 s; Leeds recovered to −1; `Future timed out after [1 second]` |
| `ThreadSafety` | expected 20,000,000; unsafe var lost updates (different every run); atomic, synchronized and no-shared-state all exact |
| `ParallelSpeed` | 2 CPU cores: CPU-bound work gains at most ×2 (see the video for the measured numbers) |
| scala3-demo | net £310.00; VAT 84.00; `Kind.valueOf("Payment")` |
| async-ingestion | 4 files; Leeds missing; 8 errors; 53 accepted; `PARTIAL`; exit code 2 |
| + FutureDate | compiler: `Report.scala … match may not be exhaustive … FutureDate(_, _, _)`; then 9 errors |

## Troubleshooting
| You see | Cause | Fix |
|---|---|---|
| `could not find implicit value for parameter …` | no instance / ExecutionContext in scope | import or define it |
| `… is invariant in type A` | invariant container of a subtype | convert, or `+A` if read-only |
| `Futures timed out after [n]` | slow or stuck task | investigate; keep a timeout |
| `NoSuchElementException: None.get` | `.get` on None | `getOrElse`, `fold`, `match` |
| totals differ run to run | shared mutable state across threads | no shared state; atomics; locks |
| `NullPointerException` from Java values | `null` used directly | `Option(javaValue)` |
| `nonzero exit code returned from runner: 2` | the ingestion reported PARTIAL (by design) | read the error report |
