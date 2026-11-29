package ingest

import java.sql.DriverManager

/** The source database changes after our first extract: 50 customers updated, 30 added, 10 deleted; 500 payments refunded, 4,000 new; and 49 products change in the API. */
object SourceChanges {
  def main(args: Array[String]): Unit = {
    val c = DriverManager.getConnection(Secrets.jdbcUrl, Secrets.get("DB_USER"), Secrets.get("DB_PASSWORD")); val s = c.createStatement()
    val n = Seq(
      "UPDATE customers SET country = 'Ireland', updated_at = TIMESTAMP '2026-11-06 10:00:00' WHERE customer_id BETWEEN 'C0101' AND 'C0150'",
      "INSERT INTO customers SELECT 'C' || (2000 + x), 'Customer ' || (2000 + x), 'customer' || (2000 + x) || '@example.com', 'Poland', TIMESTAMP '2026-11-06 11:00:00' FROM SYSTEM_RANGE(1, 30)",
      "DELETE FROM customers WHERE customer_id BETWEEN 'C1991' AND 'C2000'",
      "UPDATE payments SET status = 'REFUNDED', updated_at = TIMESTAMP '2026-11-06 12:00:00' WHERE MOD(payment_id, 40) = 0",
      "INSERT INTO payments SELECT 20000 + x, 'O06' || LPAD(x, 5, '0'), 50.00, 'CAPTURED', TIMESTAMP '2026-11-06 14:00:00' FROM SYSTEM_RANGE(1, 4000)"
    ).map(s.executeUpdate)
    c.close()
    java.nio.file.Files.createDirectories(java.nio.file.Paths.get("data/state")); java.nio.file.Files.writeString(java.nio.file.Paths.get("data/state/api_changed"), "1")   // the API's catalogue changes too
    println(s"customers: ${n(0)} updated, ${n(1)} inserted, ${n(2)} deleted; payments: ${n(3)} refunded, ${n(4)} inserted")
  }
}
