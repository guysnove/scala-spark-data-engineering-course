package cloud

import org.apache.spark.sql.types._

/** The contracts. Input: what the claims system sends (CSV, all text). Silver and gold: what downstream consumers rely on.
  * Changing these is a breaking change: the contract tests fail until consumers have agreed. */
object Schemas {
  val raw: StructType = StructType(Seq("claim_id", "version", "member_id", "service_date", "amount", "status", "updated_at")
    .map(StructField(_, StringType, nullable = true)))
  val silver: StructType = StructType(Seq(
    StructField("claim_id", StringType, nullable = false),
    StructField("version", IntegerType, nullable = false),
    StructField("member_id", StringType, nullable = false),
    StructField("service_date", DateType, nullable = false),
    StructField("amount", DecimalType(12, 2), nullable = false),
    StructField("status", StringType, nullable = false),
    StructField("updated_at", TimestampType, nullable = false),
    StructField("source_file", StringType, nullable = false)))
  val gold: StructType = StructType(Seq(
    StructField("member_id", StringType, nullable = false),
    StructField("month", StringType, nullable = false),
    StructField("claims", LongType, nullable = false),
    StructField("paid", DecimalType(22, 2), nullable = true)))
  val statuses = Seq("SUBMITTED", "APPROVED", "PAID", "DENIED")
}
