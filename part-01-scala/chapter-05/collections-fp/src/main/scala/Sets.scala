// Sets: no duplicates, fast "is it in here?", and set algebra.
object Sets {
  def main(args: Array[String]): Unit = {
    val categories = List("RENT", "GROCERIES", "TRAVEL", "GROCERIES", "RENT", "UTILITIES")
    val distinct = categories.toSet
    println(s"list ${categories.size} items, set ${distinct.size}: $distinct")
    val blocked = Set("GAMBLING", "CRYPTO")
    println(s"blocked contains CRYPTO? ${blocked.contains("CRYPTO")}; blocked(\"RENT\") ${blocked("RENT")}")
    val amaraUses = Set("RENT", "GROCERIES", "UTILITIES"); val benUses = Set("GROCERIES", "TRAVEL")
    println(s"union ${amaraUses union benUses}")
    println(s"intersect ${amaraUses intersect benUses}")
    println(s"diff ${amaraUses diff benUses}")
    println(s"add ${blocked + "LOTTERY"}; blocked is still $blocked")
  }
}
