// Maps: look up a value by its key.
object Maps {
  def main(args: Array[String]): Unit = {
    val owners = Map("NW-1001" -> "Amara Okafor", "NW-2001" -> "Ben Hughes", "NW-3001" -> "Chloe Martin")
    println(s"owners(\"NW-1001\") = ${owners("NW-1001")}")
    println(s"get NW-2001: ${owners.get("NW-2001")}; get NW-9999: ${owners.get("NW-9999")}")
    println(s"getOrElse: ${owners.getOrElse("NW-9999", "unknown")}")
    val updated = owners + ("NW-4001" -> "Dev Patel") - "NW-3001"
    println(s"updated ${updated.size} entries: ${updated.keys.toList.sorted}")
    println(s"owners still has ${owners.size}")
    for ((acc, name) <- owners.toList.sortBy(_._1)) println(f"  $acc%-8s $name")
    try owners("NW-9999") catch { case e: NoSuchElementException => println(s"owners(\"NW-9999\"): ${e.getMessage}") }
  }
}
