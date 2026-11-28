# Chapter 6 — Knowledge check (answers at the bottom)
1. Which result type can carry your own error type? A) Option B) Try C) Either D) Future
2. `Right(5).map(_ + 1)` and `Left("bad").map((x: Int) => x + 1)`: A) Right(6), Left(bad) B) Right(6), Right(1) C) 6 and an exception D) Right(5), Left(bad)
3. `List[+A]` means: A) List[Payment] usable as List[Event] B) the reverse C) one type only D) mutable
4. A for-comprehension over Options becomes: A) a while loop B) flatMap calls ending with map C) try/catch D) a match per line
5. `def fee(rate: BigDecimal)(amount: BigDecimal)`. `fee(0.01)` is: A) a BigDecimal B) a function BigDecimal => BigDecimal C) a compile error D) 0.01
6. "could not find implicit value for parameter s: Show[Int]": A) Int isn't a type B) no Show[Int] instance in scope C) private method D) runtime error
7. Two 800 ms Futures started together, then combined: A) ≈800 ms B) ≈1,600 ms C) ≈400 ms D) never ends
8. Safest way for parallel tasks to produce a total: A) shared var and += B) each returns its own result, combine at the end C) public var D) Thread.sleep

Answers: 1 C · 2 A · 3 A · 4 B · 5 B · 6 B · 7 A · 8 B
