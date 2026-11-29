package fw

import org.apache.spark.sql.SparkSession
import org.scalatest.funsuite.AnyFunSuite

/** Testable architecture: the spec, validation, mapping, transforms and rules are tested without any source system. */
class FrameworkSpec extends AnyFunSuite {
  lazy val spark = SparkSession.builder().master("local[1]").appName("test").config("spark.sql.shuffle.partitions", "1").getOrCreate()
  val env = Env.load("conf/env/dev.json")

  test("the real pipeline spec is valid") {
    assert(Validate(Spec.load("conf/pipelines/insurance.json"), env).isEmpty)
  }
  test("a broken spec reports every problem, before anything runs") {
    val p = Validate(Spec.load("conf/pipelines/broken.json"), env)
    Seq("unknown source type 'oracle'", "mode merge needs keys", "unknown type 'strng'", "invalid expression", "unknown transform 'dedup'",
        "severity must be error or warn", "must be database.table", "has no setting 'crm_url'", "dependency cycle").foreach(s => assert(p.exists(_.contains(s)), s))
  }
  test("secrets come from the environment, and are masked") {
    assert(env.resolve("${secret:PATH}").nonEmpty)
    assert(env.resolve("pw=${secret:DB_PASSWORD}", secrets = false) == "pw=***")
    assert(intercept[IllegalArgumentException](env.resolve("${secret:NOT_SET_ANYWHERE}")).getMessage.contains("is not set"))
    assert(Env.mask("s3cretPassw0rd") == "s3**********rd")
  }
  test("environments change database names, not the spec") {
    assert(env.table("silver.payments") == "dev_silver.payments" && Env.load("conf/env/test.json").table("silver.payments") == "test_silver.payments")
  }
  test("mapping converts types safely; rules split valid from quarantined; dedupe keeps the latest") {
    import spark.implicits._
    val raw = Seq(("A", "10.50", "2026-11-01"), ("A", "11.00", "2026-11-02"), ("B", "n/a", "2026-11-01")).toDF("ID", "AMT", "AT")
    val m = Mapping(raw, Seq(MapCol("id", "string", "ID"), MapCol("amount", "decimal(10,2)", "AMT"), MapCol("at", "date", "AT")))
    val d = Transforms.get("dedupe")(spark, null, m, Map("keys" -> "id", "order_by" -> "at DESC"))
    val (ok, bad) = Rules(d, Seq(Rule("amount_known", "amount IS NOT NULL", "error")))
    assert(ok.select("id", "amount").as[(String, BigDecimal)].collect().toSeq == Seq(("A", BigDecimal("11.00"))))
    assert(bad.select("id").as[String].collect().toSeq == Seq("B"))
  }
}
