// Guided 4: a cleaning pipeline of tiny functions, composed with andThen.
object CleanPipeline {
  val trim: String => String = _.trim
  val collapse: String => String = _.split(" ").filter(_.nonEmpty).mkString(" ")
  val upper: String => String = _.toUpperCase
  val aliases = Map("EATING OUT" -> "EATING_OUT", "SHOPPING" -> "GROCERIES")
  val alias: String => String = s => aliases.getOrElse(s, s)
  val underscores: String => String = _.replace(" ", "_")                 // the extra step, added last

  val cleanCategory: String => String = trim andThen collapse andThen upper andThen alias
  val cleanCategory2: String => String = cleanCategory andThen underscores

  def main(args: Array[String]): Unit = {
    val raw = List("  eating  out", "Shopping", "rent ", "Travel", "pet   food")
    println(s"clean:  ${raw.map(cleanCategory)}")
    println(s"clean2: ${raw.map(cleanCategory2)}")
  }
}
