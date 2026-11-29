package lake

import java.nio.file.{Files, Paths}
import scala.jdk.CollectionConverters._

/** A first Delta table: Parquet data files plus a transaction log (_delta_log) that says which files make up the table. */
object DeltaFirstTable {
  def main(args: Array[String]): Unit = {
    val spark = Common.session("delta-first-table")
    spark.sql("CREATE DATABASE IF NOT EXISTS demo")
    spark.sql("DROP TABLE IF EXISTS demo.orders_first")
    val where = new java.io.File("spark-warehouse/demo.db/orders_first").getAbsolutePath
    def files(): Unit = Files.walk(Paths.get(where)).iterator().asScala.filter(Files.isRegularFile(_))
      .map(p => Paths.get(where).relativize(p).toString).filterNot(_.endsWith(".crc")).toSeq.sorted
      .foreach(f => println(f"  $f%-70s ${Files.size(Paths.get(where, f))}%,9d bytes"))

    println("-- version 0: CREATE TABLE ... USING DELTA AS SELECT (the October 2026 orders)")
    spark.sql("""CREATE TABLE demo.orders_first USING DELTA AS
                |SELECT * FROM parquet.`data/history/orders` WHERE order_ts >= TIMESTAMP'2026-10-01'""".stripMargin)
    files()

    println("\n-- the first commit, 00000000000000000000.json: one JSON action per line")
    val log0 = Files.readAllLines(Paths.get(where, "_delta_log/00000000000000000000.json")).asScala
    log0.foreach { line => val kind = line.drop(2).takeWhile(_ != '"'); println(s"  [$kind] ${line.take(150)}${if (line.length > 150) "..." else ""}") }

    println("\n-- version 1: INSERT 3 rows")
    spark.sql("""INSERT INTO demo.orders_first VALUES
                |('X0000001', 'C00001', TIMESTAMP'2026-10-31 10:00:00', 'PLACED', 'WEB', 10.00, TIMESTAMP'2026-10-31 10:00:00'),
                |('X0000002', 'C00002', TIMESTAMP'2026-10-31 11:00:00', 'PLACED', 'APP', 20.00, TIMESTAMP'2026-10-31 11:00:00'),
                |('X0000003', 'C00003', TIMESTAMP'2026-10-31 12:00:00', 'PLACED', 'WEB', 30.00, TIMESTAMP'2026-10-31 12:00:00')""".stripMargin)
    println("-- version 2: DELETE the CANCELLED orders")
    spark.sql("DELETE FROM demo.orders_first WHERE status = 'CANCELLED'")
    files()
    println("\n-- 00000000000000000002.json (the DELETE): which files were removed and added")
    Files.readAllLines(Paths.get(where, "_delta_log/00000000000000000002.json")).asScala
      .foreach { line => val kind = line.drop(2).takeWhile(_ != '"'); println(s"  [$kind] ${line.take(150)}${if (line.length > 150) "..." else ""}") }

    println("\n-- the log decides what the table is")
    println(f"  read as Delta  : ${spark.table("demo.orders_first").count()}%,d rows")
    println(f"  read the folder as plain Parquet: ${spark.read.parquet(where).count()}%,d rows (old and new files mixed!)")
    spark.sql("DESCRIBE DETAIL demo.orders_first").select("format", "numFiles", "sizeInBytes", "minReaderVersion", "minWriterVersion").show(false)
    spark.sql("DESCRIBE HISTORY demo.orders_first").selectExpr("version", "operation", "operationMetrics['numOutputRows'] AS output_rows",
      "operationMetrics['numDeletedRows'] AS deleted_rows", "operationMetrics['numCopiedRows'] AS copied_rows", "operationMetrics['numRemovedFiles'] AS removed_files").show(false)
    spark.stop()
  }
}
