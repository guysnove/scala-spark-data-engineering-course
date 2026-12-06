package gov

/** Compiles the policy to Unity Catalog SQL for one environment. Every statement is idempotent: run it twice, nothing changes.
  * principals: role name -> the principal Unity Catalog knows (here a service principal's application id). */
object Sql {
  private def q(s: String) = "'" + s.replace("'", "''") + "'"
  private def p(s: String) = "`" + s + "`"

  def maskFunctions(cat: String, ownerId: String): Seq[String] = {
    val owner = s"current_user() = ${q(ownerId)}"        // only the owner (the pipeline identity) sees the raw values
    Seq(
      s"CREATE SCHEMA IF NOT EXISTS $cat.gov COMMENT 'Governance functions: masks and row filters'",
      s"CREATE OR REPLACE FUNCTION $cat.gov.mask_text(v STRING) RETURNS STRING RETURN CASE WHEN $owner THEN v ELSE '***' END",
      s"CREATE OR REPLACE FUNCTION $cat.gov.mask_birth_date(v DATE) RETURNS DATE RETURN CASE WHEN $owner THEN v ELSE date_trunc('YEAR', v) END",
      s"CREATE OR REPLACE FUNCTION $cat.gov.mask_zip(v STRING) RETURNS STRING RETURN CASE WHEN $owner THEN v ELSE concat(substr(v, 1, 3), '**') END",
      s"CREATE OR REPLACE FUNCTION $cat.gov.mask_phone(v STRING) RETURNS STRING RETURN CASE WHEN $owner THEN v ELSE concat('***-***-', right(v, 4)) END",
      s"CREATE OR REPLACE FUNCTION $cat.gov.mask_email(v STRING) RETURNS STRING RETURN CASE WHEN $owner THEN v ELSE concat('***@', substring_index(v, '@', -1)) END",
      s"CREATE OR REPLACE FUNCTION $cat.gov.hide_restricted_members(restricted BOOLEAN) RETURNS BOOLEAN RETURN $owner OR NOT restricted")
  }

  def metadata(cat: String, t: Table): Seq[String] = {
    val fq = s"$cat.${t.name}"
    Seq(s"COMMENT ON TABLE $fq IS ${q(t.comment)}",
        s"ALTER TABLE $fq SET TAGS ('classification' = ${q(t.level.tag)}, 'data_owner' = ${q(t.owner)}, 'steward' = ${q(t.steward)}, 'retention' = ${q(t.retention)})") ++
    t.cols.flatMap { c =>
      val tags = Seq("pii" -> c.pii, "phi" -> (if (c.phi) Some("true") else None)).collect { case (k, Some(v)) => s"${q(k)} = ${q(v)}" }
      Seq(s"ALTER TABLE $fq ALTER COLUMN ${c.name} COMMENT ${q(c.comment)}") ++
      (if (tags.nonEmpty) Seq(s"ALTER TABLE $fq ALTER COLUMN ${c.name} SET TAGS (${tags.mkString(", ")})") else Nil)
    }
  }

  /** Data quality rules the table itself enforces: a write that breaks one fails, whoever runs it. Plus how long
    * Delta keeps old versions (time travel) and removed files (VACUUM). Business retention is the 'retention' tag. */
  def quality(cat: String, t: Table): Seq[String] = {
    val fq = s"$cat.${t.name}"
    Seq(s"ALTER TABLE $fq SET TBLPROPERTIES ('delta.logRetentionDuration' = 'interval 30 days', 'delta.deletedFileRetentionDuration' = 'interval 7 days')") ++
    t.checks.flatMap { case (n, c) => Seq(s"ALTER TABLE $fq DROP CONSTRAINT IF EXISTS $n", s"ALTER TABLE $fq ADD CONSTRAINT $n CHECK ($c)") }
  }

  def protections(cat: String, t: Table): Seq[String] = {
    val fq = s"$cat.${t.name}"
    t.cols.flatMap(c => c.mask.map(m => s"ALTER TABLE $fq ALTER COLUMN ${c.name} SET MASK $cat.gov.$m")) ++
    t.rowFilter.toSeq.map { case (f, on) => s"ALTER TABLE $fq SET ROW FILTER $cat.gov.$f ON (${on.mkString(", ")})" }
  }

  def grants(cat: String, env: String, pol: Policy, principals: Map[String, String]): Seq[String] =
    pol.access(env).flatMap { a =>
      val who = p(principals(a.role))
      val schemas = (a.read ++ a.modify ++ a.create ++ a.volumes.map(_._1)).map(_.takeWhile(_ != '.')).distinct.sorted
      Seq(s"GRANT USE CATALOG ON CATALOG $cat TO $who") ++
      (if (a.browse) Seq(s"GRANT BROWSE ON CATALOG $cat TO $who") else Nil) ++
      schemas.map(s => s"GRANT USE SCHEMA ON SCHEMA $cat.$s TO $who") ++
      a.read.map(r => if (r.endsWith(".*")) s"GRANT SELECT ON SCHEMA $cat.${r.dropRight(2)} TO $who" else s"GRANT SELECT ON TABLE $cat.$r TO $who") ++
      a.modify.map(r => s"GRANT MODIFY ON SCHEMA $cat.${r.dropRight(2)} TO $who") ++
      a.create.map(s => s"GRANT CREATE TABLE ON SCHEMA $cat.$s TO $who") ++
      a.volumes.flatMap { case (v, privs) => privs.split(", ").map(pr => s"GRANT $pr ON VOLUME $cat.$v TO $who") }
    }

  /** role -> principal for one environment: "role@env" in the roles file wins over "role" (the pipeline identity differs per environment). */
  def principals(ids: Map[String, String], env: String): Map[String, String] =
    ClaimsPolicy.roles.map(r => r.name -> ids.getOrElse(s"${r.name}@$env", ids(r.name))).toMap

  /** Everything for one environment, in order. Tables that don't exist yet in that catalog are skipped by the caller. */
  def all(cat: String, env: String, pol: Policy, principals: Map[String, String], ownerId: String): Seq[String] =
    maskFunctions(cat, ownerId) ++ pol.tables.flatMap(metadata(cat, _)) ++ pol.tables.flatMap(quality(cat, _)) ++
    pol.tables.flatMap(protections(cat, _)) ++ grants(cat, env, pol, principals)
}

/** sbt "runMain gov.Render <catalog> <env> <roles-file>": prints the SQL, one statement per line, after checking the rules. */
object Render {
  def main(argv: Array[String]): Unit = {
    val Array(cat, env, rolesFile) = argv
    val problems = Rules.check(ClaimsPolicy.policy)
    if (problems.nonEmpty) { problems.foreach(m => System.err.println("POLICY VIOLATION: " + m)); sys.exit(2) }
    val ids = scala.io.Source.fromFile(rolesFile).getLines().filter(_.contains("=")).map(_.split("=", 2)).map(a => a(0).trim -> a(1).trim).toMap
    Sql.all(cat, env, ClaimsPolicy.policy, Sql.principals(ids, env), ids(ClaimsPolicy.Owner)).foreach(println)
  }
}

/** sbt "runMain gov.Desired <catalog> <env> <roles-file>": the grants the policy wants, one per line as
  * principal|PRIVILEGE|securable, for drift detection (ops/drift.sh compares them with what Unity Catalog holds). */
object Desired {
  def main(argv: Array[String]): Unit = {
    val Array(cat, env, rolesFile) = argv
    val ids = scala.io.Source.fromFile(rolesFile).getLines().filter(_.contains("=")).map(_.split("=", 2)).map(a => a(0).trim -> a(1).trim).toMap
    val G = """GRANT (.+) ON (CATALOG|SCHEMA|TABLE|VOLUME) (\S+) TO `(.+)`""".r
    Sql.grants(cat, env, ClaimsPolicy.policy, Sql.principals(ids, env)).foreach {
      case G(priv, kind, obj, who) => println(s"$who|$priv|$kind|$obj")
    }
  }
}
