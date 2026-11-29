package dq

import org.apache.spark.sql.SparkSession
import org.scalatest.funsuite.AnyFunSuite

/** Unit tests for the framework itself: tiny hand-made inputs, known answers. They run in CI on every change. */
class ValidatorSpec extends AnyFunSuite {
  lazy val spark = SparkSession.builder().master("local[1]").appName("test").config("spark.sql.shuffle.partitions", "1").getOrCreate()
  val contract = Contract.load("contracts/claims.v1.json")

  test("thresholds: below fail -> FAIL, between -> WARN, above warn -> PASS") {
    val c = contract.checks.find(_.name == "member_id_complete").get
    assert(Validator.status(c, 0.98) == "FAIL"); assert(Validator.status(c, 0.995) == "WARN"); assert(Validator.status(c, 1.0) == "PASS")
  }
  test("schema check finds a renamed field") {
    import spark.implicits._
    val df = Seq(("CL0000001", "M00001")).toDF("claim_id", "patient_id")
    val p = Validator.schemaProblems(df, contract)
    assert(p.contains("missing required field 'member_id'")); assert(p.contains("unexpected field 'patient_id'"))
  }
  test("compatibility: a new optional field is fine, a renamed field is breaking") {
    assert(Contract.compatibility(contract, Contract.load("contracts/claims.v1.1.json"))._1)
    assert(!Contract.compatibility(contract, Contract.load("contracts/claims.v2.json"))._1)
  }
}
