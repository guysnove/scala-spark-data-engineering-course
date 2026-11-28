# Chapter 4 — Knowledge check (answers at the bottom)
1. `class Account(owner: String)`. Outside the class, `a.owner`… A) works B) doesn't compile: no `val` C) returns null D) works only in a case class
2. A Scala 2 class can… A) extend two classes B) extend one class and mix in several traits C) mix in at most one trait D) extend only traits
3. `Money(3, 40)` works without `new` because… A) Money is a case class B) the companion has `apply` C) `new` is never needed D) Money is a trait
4. `c.copy(city = "Bristol")` on a case class… A) changes c B) returns a new object; c is unchanged C) is a compile error D) copies only city
5. A match on a sealed trait forgets one case. In Scala 2, by default… A) it doesn't compile B) a warning, then a MatchError if that case arrives C) the case is ignored D) it returns None
6. `private[bank] def add(…)` can be called from… A) anywhere B) only inside AccountState C) any code in package `bank` D) only subclasses
7. A Product **has** an InterestPolicy. This is… A) inheritance B) composition C) overloading D) recursion
8. A new Rule needed one new class and one new line. Which principle? A) single responsibility only B) open for extension, closed for modification C) Liskov substitution D) don't repeat yourself

Answers: 1 B · 2 B · 3 B · 4 B · 5 B · 6 C · 7 B · 8 B
