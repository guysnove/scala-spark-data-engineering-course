# Chapter 5 — Knowledge check (answers at the bottom)
1. `val xs = List(1, 2, 3); val ys = 0 :: xs`. What is `xs` now? A) List(0, 1, 2, 3) B) List(1, 2, 3) C) an error D) List(0)
2. Fastest repeated "is this value present?" checks: A) List B) Vector C) Set D) Array
3. `List(1, 2, 3).map(_ * 2).filter(_ > 2)` A) List(2, 4, 6) B) List(4, 6) C) List(3) D) List(6)
4. `List("a,b", "c").map(_.split(",").toList)` A) List(a, b, c) B) List(List(a, b), List(c)) C) List(a,b, c) D) an error
5. `List[Int]().reduce(_ + _)` A) 0 B) None C) throws an exception D) doesn't compile
6. `List(3, 4).foldLeft(10)(_ - _)` A) 3 B) −17 C) 17 D) −3
7. Which is pure? A) prints and returns x B) `x * x` C) a random number D) adds to an outside total
8. `(1 to 1000000).view.map(_ * 2).take(3).toList` runs map on… A) 1,000,000 B) 3 C) 0 D) 2,000,000 elements

Answers: 1 B · 2 C · 3 B · 4 B · 5 C · 6 A · 7 B · 8 B
