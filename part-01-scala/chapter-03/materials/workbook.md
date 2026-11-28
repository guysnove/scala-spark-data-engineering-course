# Chapter 3 Workbook — Control Flow, Functions, and Problem Solving

Video: `Chapter_03_Control_Flow_Functions_and_Problem_Solving.mp4`. Code: `code/control-flow` (one program per topic), `code/banking-rules` (the project), `code/solutions`, `code/solutions-bank`.

## Learning objectives
Computational thinking and pseudocode · if/else as expressions · pattern matching (values, guards, types, tuples, `_`) · while, for, ranges, for-yield · functions: parameters, return types, defaults, named arguments, overloading, Unit · scope and shadowing · recursion, the call stack, `@tailrec` · input validation · the VS Code debugger · decomposing a real problem.

## Syntax card
```scala
val band = if (score >= 800) "excellent" else if (score >= 670) "good" else "poor"

val kind = code match {
  case "DP"            => "deposit"
  case a if a.isEmpty  => "missing"
  case _               => "unknown"
}

while (balance < target) { balance = balance * 1.02; month += 1 }
for (i <- 1 to 3) println(i)          // 1 2 3        0 until 3  →  0 1 2
for (a <- amounts) total += a
val withFee = for (a <- amounts if a > 20) yield a + 0.50

def fee(amount: BigDecimal, minimum: BigDecimal = BigDecimal("0.50")): BigDecimal = { … last expression is the result }
fee(minimum = BigDecimal(1), amount = BigDecimal(20))     // named arguments

@tailrec def count(n: Int, acc: Int = 0): Int = if (n == 0) acc else count(n - 1, acc + 1)
```

## Debugger keys (VS Code)
| Key | Action |
|---|---|
| F9 | toggle a breakpoint on the current line |
| F5 | start debugging / continue to the next breakpoint |
| F10 | step over: run this line |
| F11 / Shift+F11 | step into a call / step out of it |
| Shift+F5 | stop |
Right-click a breakpoint → *Edit Breakpoint…* to add a condition (e.g. `kind == "WITHDRAWAL"`).

## Real results from the course machine
| Run | Result |
|---|---|
| `Decisions` | warning printed; "in credit"; score 640 → "fair"; needs review: true |
| `NoMatch` | `scala.MatchError: XX (of class java.lang.String)` at NoMatch.scala:5 |
| `Loops` | while: 5 months, balance 1104.08; list total 174.99 |
| `Functions` | interest 6.00; fee on £20 = 0.50 (minimum); fee on £400 = 6.00 |
| `Recursion` | 25! = 15511210043330985984000000; countDownSafe(1000000) works; countDown(1000000) → StackOverflowError |
| `AskAgain` | "forty" → not a number; 140 → not believable; 37.5 → accepted |
| `BankCalculator` (rules.conf) | 6 accepted, 7 rejected, fee 15.00, closing 7362.60 |
| `BankCalculator` (rules-relaxed.conf) | 8 accepted, 5 rejected, fee 15.00, closing 7392.61 |

## Troubleshooting
| You see | Cause | Fix |
|---|---|---|
| `type mismatch; found: Unit` on an if | if used as a value without else | add else |
| `MatchError` | no case fits | add `case _` |
| program never ends | while condition never becomes false | Ctrl+C; make the loop progress |
| `recursive method … needs result type` | missing return type | write it |
| `StackOverflowError` | recursion too deep | loop or `@tailrec` |
| breakpoint is a hollow circle | build not imported/compiled | save; Metals: Import build |
| `FileNotFoundException: rules.conf` | running from another folder | run sbt in the project folder |
| argument ignored by `sbt run` | missing quotes | `sbt "run rules-relaxed.conf"` |
