# Chapter 3 — Knowledge check (answers at the bottom)
1. `val x = if (n > 0) "pos"` — what is wrong? A) nothing B) no else: not a String C) if can't be used with val D) n must be a var
2. A match has no matching case at run time. A) returns null B) returns the last case C) MatchError D) skipped
3. How many times does `for (i <- 1 until 5)` run? A) 5 B) 4 C) 6 D) 1
4. Without `return`, a function's result is… A) Unit B) the first expression C) the last expression D) null
5. `def f(a: Int, b: Int = 10) = a + b`. What is `f(b = 1, a = 5)`? A) 15 B) 6 C) 11 D) compile error
6. Two methods named `describe`, one taking Int, one String: A) recursion B) shadowing C) overloading D) pattern matching
7. Which won't overflow the stack for n = 1,000,000? A) last action `n + f(n - 1)` B) `@tailrec` with the call as the last action C) any D) none
8. Paused in the debugger: which key runs one line and pauses again? A) F5 B) F9 C) F10 D) Shift+F5

Answers: 1 B · 2 C · 3 B · 4 C · 5 B · 6 C · 7 B · 8 C
