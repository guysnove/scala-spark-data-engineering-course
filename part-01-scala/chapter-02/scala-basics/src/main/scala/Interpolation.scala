// Putting values into text: s, f and raw interpolators.
object Interpolation {
  def main(args: Array[String]): Unit = {
    val name = "Amara"
    val hours = 37.5
    val rate = 18.5
    println(s"$name worked $hours hours")                       // s: insert values
    println(s"Pay: ${hours * rate}")                            // ${...}: insert an expression
    println(f"Pay: £${hours * rate}%.2f")                       // f: format, 2 decimal places
    println(f"$name%-10s|${hours}%6.1f|${rate}%8.2f|")          // widths: line things up
    println(raw"Folder: C:\new\temp")                          // raw: no escapes
    println(s"Folder: C:\\new\\temp")                           // the same, escaping \ with \\
  }
}
