// Independent exercise B (solution): hours worked from one time-sheet line, using only split, toInt and arithmetic.
object TimeSheet {
  def main(args: Array[String]): Unit = {
    val line = "Amara,2026-11-23,08:45,17:15"
    val parts = line.split(",")
    val name = parts(0)
    val day  = parts(1)
    val start = parts(2).split(":")
    val end   = parts(3).split(":")
    val startMinutes = start(0).toInt * 60 + start(1).toInt   // minutes since midnight
    val endMinutes   = end(0).toInt * 60 + end(1).toInt
    val minutes = endMinutes - startMinutes
    val hours = minutes / 60.0                                  // 60.0: decimal division
    println(s"$name on $day: $minutes minutes")
    println(f"Hours worked: $hours%.2f")
    println(s"That is ${minutes / 60} h ${minutes % 60} min")
  }
}
