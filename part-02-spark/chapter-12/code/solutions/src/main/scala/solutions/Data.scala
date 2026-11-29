package solutions

import claims.Transforms
import org.apache.spark.sql.{DataFrame, SparkSession}
import org.apache.spark.sql.functions._

object Data {
  val Dir = "../spark-transform/data"
  def claimsA(spark: SparkSession): DataFrame = spark.read.option("header", "true").csv(s"$Dir/claims_a").transform(Transforms.fromSystemA)
  def current(spark: SparkSession): DataFrame = {
    val b = spark.read.json(s"$Dir/claims_b").transform(Transforms.fromSystemB)
    claimsA(spark).unionByName(b).transform(Transforms.dropDuplicateVersions).transform(Transforms.withValidation).transform(Transforms.latestValid)
  }
}
