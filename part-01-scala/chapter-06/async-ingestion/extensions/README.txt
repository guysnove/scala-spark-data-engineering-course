Extension (shown in the video): reject transactions dated in the future.
1. Model.scala: add   case class FutureDate(file: String, line: Int, date: java.time.LocalDate) extends IngestError
2. compile: the compiler points at Report.scala (the Describe instance does not handle FutureDate)
3. Report.scala: add   case FutureDate(f, l, d) => s"$f:$l: $d is in the future"
4. Validate.scala: after the date step add   _ <- Either.cond(!date.isAfter(Validate.today), (), FutureDate(file, n, date))
   and   val today: LocalDate = LocalDate.of(2026, 11, 28)   (fixed, so the course output is repeatable)
5. data: append   SWA-0017,2026-12-02,NW-4001,PAYMENT,15.00   to branch-swansea.csv
