# Chapter 5 Workbook — Scala Collections and Functional Programming

Video: `Chapter_05_Scala_Collections_and_Functional_Programming.mp4`. Code: `code/collections-fp` (one program per topic; `broken/` holds two programs that fail on purpose; `LoopVersion.scala` is the start of Guided 2), `code/transaction-analytics` (the project; `extensions/` the trend report), `code/solutions`, `code/solutions-analytics`.

## Learning objectives
Arrays, Lists, Seq/Vector/Range, Sets, Maps, tuples · mutable vs immutable collections · lambdas and higher-order functions · `map`, `filter`, `flatMap`, `foreach`, `foldLeft`, `reduce`, `scanLeft`, `groupBy`, `groupMapReduce` · function composition (`andThen`, `compose`) · pure functions and referential transparency · lazy evaluation (`lazy val`, views, `LazyList`) · functional vs imperative style · collection performance.

## Syntax card
```scala
val xs = List(3, 1, 2);  0 :: xs;  xs :+ 4;  xs.head;  xs.tail;  xs.sorted
val v  = Vector("MON", "TUE");  v(1);  v.updated(0, "Mon")
val s  = Set("RENT", "TRAVEL");  s.contains("RENT");  s union t;  s intersect t;  s diff t
val m  = Map("NW-1001" -> "Amara");  m.get("NW-1001");  m.getOrElse("X", "unknown");  m + ("k" -> "v")
val (lo, hi) = (1, 9);   names.zip(balances)

val double: Int => Int = x => x * 2          // a function value
xs.map(_ * 2)            xs.filter(_ > 1)        lines.flatMap(_.split(","))
xs.foldLeft(0)(_ + _)    xs.reduceOption(_ max _)    xs.scanLeft(0)(_ + _)
ps.groupBy(_.category)   ps.groupMapReduce(_.account)(_.amount)(_ + _)
val clean = trim andThen upper                // composition
lazy val later = expensive();   (1 to 5).view.map(f).take(2).toList;   LazyList.iterate(1)(_ * 2)
```

## Real results from the course machine
| Run | Result |
|---|---|
| `Arrays` | change in place; prints as `[D@…`; `amounts(4)` → `Index 4 out of bounds for length 4` |
| `Lists` | `"NW-3001" :: accounts` makes a new list; accounts unchanged |
| `Maps` | `get NW-9999` → None; `owners("NW-9999")` → `key not found: NW-9999` |
| `Mutability` | the aliased mutable Map: "report shows NW-2001 limit 0"; immutable snapshot still 300 |
| `UpdateList` (broken) | `value update is not a member of List[Double]` — `did you mean updated?` |
| `WrongType` (broken) | `type mismatch; found: BigDecimal required: String` |
| `FoldReduce` | 250.00 → 2100.00 → 1800.00 → 560.00 → 487.60; reduce on empty → `empty.reduceLeft` |
| `GroupBy` | TRAVEL 2820.00, RENT 1240.00, GROCERIES 157.50 |
| `Lazy` | the view maps only 2 of 5 elements; LazyList: first month above £1,040 is month 10 |
| `Performance` (round 2) | prepend 50,000 to a List 2.37 ms; append to a List 13,283.67 ms; Vector append 1.54 ms; 10,000 contains: List 2,043.59 ms vs Set 0.79 ms |
| transaction-analytics | 39 lines: 33 valid, 6 rejected; RENT £8,670.00; Ben closes at £547.85 |
| + Trend | CASH −50.0%, EATING_OUT −100.0%, SUBSCRIPTIONS +15.1%, GROCERIES and UTILITIES "new" |

## Troubleshooting
| You see | Cause | Fix |
|---|---|---|
| `value update is not a member of List[…]` | assigning into an immutable List | `updated`, or Vector / Array / buffer |
| `type mismatch` after `map` | the step produces another type | check each step's type (hover in Metals) |
| `missing parameter type` | the lambda's type can't be inferred | `(x: Int) => …` |
| `UnsupportedOperationException: empty.reduceLeft` | reduce on an empty collection | `foldLeft` with a start, or `reduceOption` |
| `NoSuchElementException: key not found` | `map(key)` with a missing key | `get` / `getOrElse` |
| very slow loops | `:+` on a long List, or `contains` on a big List | Vector / ListBuffer; convert to a Set |
| a Set or Map prints in a surprising order | they have no order | `.toList.sorted` before printing |
