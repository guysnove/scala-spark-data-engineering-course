// Mutable vs immutable collections — and the bug that shared mutable data causes.
import scala.collection.mutable

object Mutability {
  def main(args: Array[String]): Unit = {
    // 1. val + immutable List: neither the name nor the list can change
    val fixed = List(1, 2, 3)
    val bigger = fixed :+ 4                                  // a new list
    println(s"immutable: fixed $fixed, bigger $bigger")

    // 2. var + immutable List: the NAME can point to a new list
    var growing = List(1, 2, 3)
    growing = growing :+ 4
    println(s"var:       growing $growing")

    // 3. val + mutable buffer: the name can't change, the CONTENTS can
    val buffer = mutable.ListBuffer(1, 2, 3)
    buffer += 4
    println(s"mutable:   buffer $buffer -> toList ${buffer.toList}")

    // 4. The aliasing bug: two names, one mutable object
    val todaysLimits = mutable.Map("NW-1001" -> 600, "NW-2001" -> 300)
    val reportCopy = todaysLimits                            // NOT a copy: the same object
    todaysLimits("NW-2001") = 0                              // someone blocks Ben's card
    println(s"report shows NW-2001 limit ${reportCopy("NW-2001")}   <- changed behind the report's back")

    val snapshot = Map("NW-1001" -> 600, "NW-2001" -> 300)   // immutable
    val blockedBen = snapshot.updated("NW-2001", 0)
    println(s"immutable snapshot still ${snapshot("NW-2001")}; new version ${blockedBen("NW-2001")}")
  }
}
