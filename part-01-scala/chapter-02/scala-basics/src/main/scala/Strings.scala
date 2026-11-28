// Working with text.
object Strings {
  def main(args: Array[String]): Unit = {
    val raw = "  amara OKAFOR  "
    val name = raw.trim                       // remove spaces at both ends
    println(s"[${raw}] has ${raw.length} characters")
    println(s"[${name}] has ${name.length} characters")
    println(name.toUpperCase)
    println(name.toLowerCase)
    println(name.contains("OKA"))             // case matters
    println(name.split(" ").toList)           // split into words
    println(name.substring(0, 5))             // characters 0 to 4
    println(name.replace("OKAFOR", "Okafor"))
    println("Line one\nLine two\tafter a tab")
    val first = "amara"
    println(first == "amara")                 // compares the text
  }
}
