package gov

import org.scalatest.funsuite.AnyFunSuite

class PolicySpec extends AnyFunSuite {
  val p = ClaimsPolicy.policy
  val ids = Map("claims-engineer" -> "e-id", "claims-analyst" -> "a-id", "claims-auditor" -> "u-id")

  test("the claims policy keeps every rule") {
    assert(Rules.check(p) == Nil)
  }
  test("a direct identifier without a mask is a violation") {
    val t = p.table("silver.members")
    val bad = p.copy(tables = p.tables.map(x => if (x eq t) x.copy(cols = x.cols.map(c => if (c.name == "phone") c.copy(mask = None) else c)) else x))
    assert(Rules.check(bad) == Seq("silver.members.phone: direct identifier without a mask"))
  }
  test("giving analysts gold (member-level, confidential) is a violation") {
    val bad = p.copy(access = p.access.updated("prod", p.access("prod") :+ Access("claims-analyst", Seq("gold.member_month"))))
    assert(Rules.check(bad) == Seq("prod: claims-analyst can read confidential table gold.member_month"))
  }
  test("write access in prod is a violation: only the pipeline writes") {
    val bad = p.copy(access = p.access.updated("prod", p.access("prod") :+ Access("claims-engineer", Nil, modify = Seq("silver.*"))))
    assert(Rules.check(bad) == Seq("prod: claims-engineer can modify data (only the pipeline may)"))
  }
  test("masks and CHECK constraints on one table is a violation (a Unity Catalog limitation found on the first apply)") {
    val bad = p.copy(tables = p.tables.map(t => if (t.name == "silver.members") t.copy(checks = Seq("x" -> "birth_date >= '1900-01-01'")) else t))
    assert(Rules.check(bad) == Seq("silver.members: column masks and CHECK constraints can't be combined"))
  }
  test("analysts get the aggregate share in prod and nothing else") {
    val g = Sql.grants("claims_prod", "prod", p, ids).filter(_.endsWith("`a-id`"))
    assert(g == Seq("GRANT USE CATALOG ON CATALOG claims_prod TO `a-id`", "GRANT USE SCHEMA ON SCHEMA claims_prod.share TO `a-id`",
                    "GRANT SELECT ON TABLE claims_prod.share.paid_by_month TO `a-id`"))
  }
  test("masks and the row filter are compiled for the members table only") {
    val s = p.tables.flatMap(Sql.protections("claims_prod", _))
    assert(s.size == 7 && s.forall(_.startsWith("ALTER TABLE claims_prod.silver.members")))
    assert(s.last == "ALTER TABLE claims_prod.silver.members SET ROW FILTER claims_prod.gov.hide_restricted_members ON (restricted)")
  }
  test("quotes in comments are escaped") {
    val t = Table("x.y", "the member's table", Level.Internal, "o", "s", "1 year", Nil)
    assert(Sql.metadata("c", t).head == "COMMENT ON TABLE c.x.y IS 'the member''s table'")
  }
}
