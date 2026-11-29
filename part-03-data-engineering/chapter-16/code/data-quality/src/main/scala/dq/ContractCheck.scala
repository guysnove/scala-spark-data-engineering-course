package dq

/** Schema compatibility: can consumers of v1 accept the next version? Run in CI whenever a contract file changes. */
object ContractCheck {
  def main(args: Array[String]): Unit = {
    val v1 = Contract.load("contracts/claims.v1.json")
    println(s"${v1.name} v${v1.version}: ${v1.fields.size} fields, ${v1.rules.size} rules, ${v1.checks.size} checks; owner ${v1.owner}; key ${v1.primaryKey.mkString(",")}")
    for (next <- Seq("contracts/claims.v1.1.json", "contracts/claims.v2.json")) {
      val c = Contract.load(next); val (ok, reasons) = Contract.compatibility(v1, c)
      println(s"\nv${v1.version} -> v${c.version}: ${if (ok) "COMPATIBLE" else "NOT COMPATIBLE"}")
      reasons.foreach(r => println("  " + r))
    }
  }
}
