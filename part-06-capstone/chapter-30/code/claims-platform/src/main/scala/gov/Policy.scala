package gov

/** Governance as code: who owns each table, how sensitive each column is, who may read what, and how it is masked.
  * Reviewed like any code change, unit-tested (PolicySpec), and compiled to Unity Catalog SQL by [[Sql]].
  * All data in this course is synthetic. Classification follows a simple four-level company standard. */
sealed abstract class Level(val tag: String, val rank: Int)
object Level {
  case object Public       extends Level("public", 0)
  case object Internal     extends Level("internal", 1)
  case object Confidential extends Level("confidential", 2)
  case object Restricted   extends Level("restricted", 3)    // PHI / direct identifiers: masked for everyone but the owner
}

/** pii: "direct" identifies a person by itself (name, phone, email, member id); "quasi" identifies in combination (birth date, ZIP). */
final case class Col(name: String, comment: String, pii: Option[String] = None, phi: Boolean = false, mask: Option[String] = None)

final case class Table(name: String, comment: String, level: Level, owner: String, steward: String, retention: String,
                       cols: Seq[Col], rowFilter: Option[(String, Seq[String])] = None, checks: Seq[(String, String)] = Nil) {
  def schema: String = name.takeWhile(_ != '.')
}

/** A role is what a grant is given to. In a company it is a group synced from Entra ID; here each role has one stand-in
  * service principal (account-level groups need an account admin, which our deploy identity deliberately is not). */
final case class Role(name: String, purpose: String)

/** read: SELECT on these tables (schema.table, or schema.* for every table of the schema). browse: metadata only.
  * modify: write rows. create: CREATE TABLE in these schemas. volumes: schema.volume -> "READ" or "READ, WRITE". */
final case class Access(role: String, read: Seq[String], browse: Boolean = false, modify: Seq[String] = Nil,
                        create: Seq[String] = Nil, volumes: Seq[(String, String)] = Nil)

final case class Policy(tables: Seq[Table], roles: Seq[Role], access: Map[String, Seq[Access]]) {   // access per environment
  def table(n: String): Table = tables.find(_.name == n).getOrElse(throw new NoSuchElementException(n))
  def readable(env: String, role: String): Seq[Table] =
    access(env).filter(_.role == role).flatMap(_.read).flatMap(r => if (r.endsWith(".*")) tables.filter(_.schema == r.dropRight(2)) else Seq(table(r))).distinct
}

object ClaimsPolicy {
  val Owner = "claims-data-owner"   // the platform team; its identity also runs the pipeline
  val roles = Seq(
    Role("claims-engineer", "builds and fixes the pipeline: full access in dev, read-only in prod, sensitive columns masked"),
    Role("claims-analyst", "reporting: aggregate share only, never member-level data"),
    Role("claims-auditor", "oversight: metadata of everything, run logs and scan results, no claim or member data"),
    // Chapter 28: the environment's CI/CD identity deploys the bundle and runs the pipeline. A different principal in each
    // environment (ops/roles.txt: claims-pipeline@dev, @qa, @prod); it changes data but owns nothing.
    Role("claims-pipeline", "runs the claims pipeline in its environment (the CI/CD identity)"))

  private val memberId = Col("member_id", "Health plan member identifier", pii = Some("direct"), phi = true)
  val tables = Seq(
    Table("bronze.claims_raw", "Claim records exactly as received, one row per input line", Level.Restricted, Owner, "claims operations", "7 years",
      Seq(memberId, Col("service_date", "Date care was provided", phi = true), Col("amount", "Billed amount, as text"))),
    Table("silver.claims", "Latest valid version of each claim", Level.Restricted, Owner, "claims operations", "7 years",
      Seq(memberId, Col("service_date", "Date care was provided", phi = true), Col("amount", "Billed amount, USD"), Col("status", "SUBMITTED, APPROVED, PAID or DENIED")),
      checks = Seq("amount_not_negative" -> "amount >= 0", "status_known" -> "status IN ('SUBMITTED', 'APPROVED', 'PAID', 'DENIED')")),
    Table("silver.claims_quarantine", "Rows that broke a validation rule, with the reasons", Level.Restricted, Owner, "data quality", "90 days",
      Seq(memberId, Col("issues", "Every rule the row broke"))),
    Table("silver.members", "Synthetic member directory (no real people)", Level.Restricted, Owner, "member services", "7 years after coverage ends",
      Seq(memberId,
        Col("first_name", "Given name", pii = Some("direct"), mask = Some("mask_text")),
        Col("last_name", "Family name", pii = Some("direct"), mask = Some("mask_text")),
        Col("birth_date", "Date of birth", pii = Some("quasi"), phi = true, mask = Some("mask_birth_date")),
        Col("zip", "5-digit ZIP code", pii = Some("quasi"), mask = Some("mask_zip")),
        Col("phone", "Phone number", pii = Some("direct"), mask = Some("mask_phone")),
        Col("email", "Email address", pii = Some("direct"), mask = Some("mask_email")),
        Col("plan", "Line of business"),
        Col("restricted", "Confidential member (e.g. a plan employee): hidden by a row filter")),
      rowFilter = Some("hide_restricted_members" -> Seq("restricted"))),   // no CHECK constraints here: see Rules (masks)
    Table("gold.member_month", "Claims and paid amount per member per month", Level.Confidential, Owner, "finance analytics", "7 years",
      Seq(memberId, Col("paid", "Sum of PAID claim amounts, USD"))),
    // Reviewed in Chapter 27: pseudonymised, not de-identified (its codes are derived from member ids), so confidential.
    Table("share.member_month_deid", "Pseudonymised member-month totals, keyed by HMAC pseudonyms of member_id",
      Level.Confidential, Owner, "finance analytics", "3 years",
      Seq(Col("member_key", "HMAC-SHA256 pseudonym of member_id (key in Key Vault); not reversible without the key", pii = Some("pseudonym")),
          Col("paid", "Sum of PAID claim amounts, USD"))),
    Table("share.paid_by_month", "Members per paid band per month; cells under 11 members suppressed", Level.Internal, Owner, "finance analytics", "3 years",
      Seq(Col("members", "Number of members, null when suppressed"), Col("suppressed", "True when the cell had fewer than 11 members"))),
    Table("ops.run_log", "One row per pipeline run and day", Level.Internal, Owner, "platform", "2 years", Nil),
    Table("ops.classification_scan", "Results of the sensitive-data scanner", Level.Internal, Owner, "platform", "2 years", Nil),
    // Chapter 29: observability. Created by infra/60-observability.sql (owned by the platform); the pipeline only appends.
    Table("ops.stage_metrics", "Spark execution metrics per stage of every pipeline run", Level.Internal, Owner, "platform", "1 year", Nil),
    Table("ops.health", "Every monitoring check of every run: observed value, threshold, status", Level.Internal, Owner, "platform", "2 years", Nil),
    Table("ops.alerts", "Failed monitoring checks: what an on-call engineer is told", Level.Internal, Owner, "platform", "2 years", Nil),
    // Chapter 30: the capstone's tables. Created by infra/sql/70-capstone.sql (owned by the platform).
    Table("ops.file_log", "Every file that arrived: fingerprint, decision (LOADED, DUPLICATE, REJECTED), rows", Level.Internal, Owner, "platform", "2 years", Nil),
    Table("silver.claims_history", "Every valid version of every claim (silver.claims holds the latest)", Level.Restricted, Owner, "claims operations", "7 years", Seq(memberId)),
    Table("bronze.member_plans_raw", "Daily extracts of the enrollment system's member plans (Azure SQL), as received", Level.Restricted, Owner, "enrollment", "1 year", Seq(memberId)),
    Table("silver.member_plans", "Member plan history (SCD type 2): the plan valid on each date", Level.Restricted, Owner, "enrollment", "7 years", Seq(memberId)),
    Table("gold.paid_by_plan_month", "Claims and paid amount per plan per month, by the plan valid on the service date", Level.Internal, Owner, "finance analytics", "7 years", Nil),
    Table("gold.ops_daily", "Per load day: files, rows, quarantine rate, late arrivals, arrival lag", Level.Internal, Owner, "platform", "2 years", Nil))

  private val pipeline = Access("claims-pipeline", Seq("bronze.*", "silver.*", "gold.*", "ops.*"), modify = Seq("bronze.*", "silver.*", "gold.*", "ops.*"),
    create = Seq("bronze", "silver", "gold", "ops"), volumes = Seq("ops.artifacts" -> "READ VOLUME, WRITE VOLUME", "ops.logs" -> "READ VOLUME, WRITE VOLUME"))
  val access = Map(
    "dev" -> Seq(Access("claims-engineer", Seq("bronze.*", "silver.*", "gold.*", "share.*", "ops.*"), modify = Seq("bronze.*", "silver.*", "gold.*")),
                 Access("claims-auditor", Seq("ops.*"), browse = true), pipeline),
    "qa"   -> Seq(Access("claims-engineer", Seq("bronze.*", "silver.*", "gold.*", "ops.*")),        // QA: release candidates; read-only for people
                  Access("claims-auditor", Seq("ops.*"), browse = true), pipeline),
    "prod" -> Seq(Access("claims-engineer", Seq("silver.claims", "silver.claims_quarantine", "silver.members", "gold.*", "ops.*")),
                  Access("claims-analyst", Seq("share.paid_by_month")),   // the aggregate only (review: member-level share is confidential)
                  Access("claims-auditor", Seq("ops.*"), browse = true), pipeline))

  val policy = Policy(tables, roles, access)
}

/** The rules every policy change must keep. Returned as messages; an empty list means compliant. */
object Rules {
  def check(p: Policy): Seq[String] = {
    val directUnmasked = for {
      t <- p.tables; c <- t.cols if c.pii.contains("direct") && c.mask.isEmpty && c.name != "member_id"
    } yield s"${t.name}.${c.name}: direct identifier without a mask"
    val untagged = for { t <- p.tables; c <- t.cols if (c.pii.nonEmpty || c.phi) && t.level.rank < Level.Confidential.rank }
      yield s"${t.name}.${c.name}: sensitive column in a ${t.level.tag} table"
    val analystLeaks = for {
      env <- p.access.keys.toSeq.sorted; t <- p.readable(env, "claims-analyst") if t.level.rank >= Level.Confidential.rank
    } yield s"$env: claims-analyst can read ${t.level.tag} table ${t.name}"
    val auditorData = for { env <- p.access.keys.toSeq.sorted; t <- p.readable(env, "claims-auditor") if t.level.rank > Level.Internal.rank }
      yield s"$env: claims-auditor can read ${t.level.tag} data in ${t.name}"
    val prodWrites = p.access.getOrElse("prod", Nil).filter(a => a.modify.nonEmpty && a.role != "claims-pipeline").map(a => s"prod: ${a.role} can modify data (only the pipeline may)")
    val pipelineShare = for { env <- p.access.keys.toSeq.sorted; a <- p.access(env) if a.role == "claims-pipeline" && (a.read ++ a.modify).exists(_.startsWith("share")) }
      yield s"$env: the pipeline identity can reach the share schema (only the governance job writes it)"
    val noOwner = p.tables.filter(t => t.owner.isEmpty || t.steward.isEmpty).map(t => s"${t.name}: no owner or steward")
    // Unity Catalog refuses column masks on a table with CHECK constraints (COLUMN_MASKS_FEATURE_NOT_SUPPORTED.CHECK_CONSTRAINT,
    // found when this policy was first applied): such a table's rules must be checked by the job that writes it.
    val masksAndChecks = p.tables.filter(t => t.checks.nonEmpty && t.cols.exists(_.mask.nonEmpty)).map(t => s"${t.name}: column masks and CHECK constraints can't be combined")
    directUnmasked ++ untagged ++ analystLeaks ++ auditorData ++ prodWrites ++ noOwner ++ masksAndChecks ++ pipelineShare
  }
}
