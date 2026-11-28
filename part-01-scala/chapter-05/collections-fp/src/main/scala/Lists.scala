// Lists: immutable, built from a head and a tail. Adding at the FRONT is cheap.
object Lists {
  def main(args: Array[String]): Unit = {
    val accounts = List("NW-1001", "NW-1002", "NW-2001")
    println(s"head ${accounts.head}, tail ${accounts.tail}, size ${accounts.size}")
    val more = "NW-3001" :: accounts                       // prepend: a NEW list, sharing the old one
    println(s"more = $more")
    println(s"accounts is unchanged: $accounts")
    val appended = accounts :+ "NW-4001"                    // append: also a new list (slower for long lists)
    println(s"appended = $appended")
    println(s"contains NW-1002? ${accounts.contains("NW-1002")}; index of NW-2001: ${accounts.indexOf("NW-2001")}")
    println(s"reverse ${accounts.reverse}; sorted ${List(5, 3, 9, 1).sorted}; take 2 ${accounts.take(2)}; drop 1 ${accounts.drop(1)}")
    println(s"List() is Nil? ${List() == Nil}; Nil.isEmpty ${Nil.isEmpty}")
  }
}
