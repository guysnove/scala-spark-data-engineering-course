package tools

import org.scalatest.funsuite.AnyFunSuite

class AuditSpec extends AnyFunSuite {
  // the shape of a real diagnostic-log line (unityCatalog category), with synthetic values
  val line = ujson.write(ujson.Obj("time" -> "2026-12-05T06:17:41Z", "category" -> "unityCatalog",
    "identity" -> ujson.write(ujson.Obj("email" -> "a-id")),
    "properties" -> ujson.Obj("actionName" -> "getSchema",
      "requestParams" -> ujson.write(ujson.Obj("full_name_arg" -> "claims_prod.gold")),
      "response" -> ujson.write(ujson.Obj("statusCode" -> 403, "errorMessage" -> "PERMISSION_DENIED: User does not have BROWSE on Catalog 'claims_prod'. Grant it.")))))

  test("an event line becomes who, what, where, result, and the reason") {
    assert(Audit.parse(line, Map("a-id" -> "claims-analyst")) ==
      Audit.Event("2026-12-05T06:17:41Z", "claims-analyst", "unityCatalog", "getSchema", "claims_prod.gold", "403", "no BROWSE on Catalog 'claims_prod'"))
  }
  test("unknown identities are shown as they are") {
    assert(Audit.parse(line, Map.empty).who == "a-id")
  }
  test("tables are padded to the widest value") {
    assert(Cli.table(Seq("a", "bb"), Seq(Seq("xxx", "y"))) == "a    bb\n---  --\nxxx  y")
  }
}
