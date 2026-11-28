# Chapter 2 — Exercises

Try each exercise before opening `solutions.md`. Work in small steps: write a little, compile, run, repeat.

## Guided 1 — Your own project, from nothing
1. In a new terminal: `mkdir -p my-first/src/main/scala my-first/project` (PowerShell: `mkdir my-first/src/main/scala; mkdir my-first/project`).
2. Create `my-first/build.sbt` (copy the one from `scala-basics` and change the name to `"my-first"`) and `my-first/project/build.properties` containing `sbt.version=1.13.1`.
3. Create `src/main/scala/Hello.scala` that prints your name and today's date (as text).
4. File → Open Folder → `my-first`. Click **Import build**. Run it with `sbt run`.
5. Start the sbt shell with `sbt`, type `~run`, change the message and save: the program reruns. Press Ctrl+C to stop watching, then type `exit`.

## Guided 2 — Find the limits of Int
In `scala-basics`, create `Limits.scala` with a `main` method. Print:
- `val secondsPerYear = 60 * 60 * 24 * 365`
- `val millisPerYear = 1000 * 60 * 60 * 24 * 365`
**Predict** both before running. One is wrong — which, and why? Fix it with a single `L`. Hover over each value in VS Code: what type does Metals show?

## Guided 3 — Clean a messy line of text
`val raw = "  ORD-2026-000417 ;  london ;  3 "`
1. Split on `";"`. How many pieces? Trim each one.
2. Print the order id, the city with a capital first letter (`.capitalize`), and the quantity plus one (`.toInt`).
3. Print one tidy line with `f`: order id padded to 18, city to 10, quantity 3 wide, separated by `|`.

## Guided 4 — Add a rule to the payroll
New rule (invented): a **training levy of 2% of gross pay above £500**.
1. Add `levyThreshold` and `levyRate` with the other rules.
2. Calculate `levy` with `.max(0)` and `setScale(2, RoundingMode.HALF_UP)`; subtract it in `netPay`.
3. Add a payslip line. **Before running**, work out Amara's levy by hand (46 h at £18.50).
4. Fix the meals line so that £0 prints as `0.00`; re-run Ben's week (Ben Hughes · 12.60 · 22.5 · 0 · 0).

## Independent A — An invoice calculator
Read a product name, quantity, unit price and discount percentage. Print an aligned invoice: line total, discount, subtotal, VAT at 20% (use this rate for the exercise), and total — exact to the penny, rounding half-up. Test it with: `Coffee beans 1kg`, `3`, `14.99`, `10`.

## Independent B — Hours from a time-sheet line
`val line = "Amara,2026-11-23,08:45,17:15"`. Using only `split`, `toInt` and arithmetic, print the minutes worked, the hours with two decimals (8.50), and "8 h 30 min".
Hint: convert both times to minutes since midnight.
