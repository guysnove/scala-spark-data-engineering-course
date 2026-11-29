package ingest

import com.sun.net.httpserver.{HttpExchange, HttpServer}
import java.net.InetSocketAddress
import java.util.concurrent.atomic.AtomicInteger

/** A small local REST API standing in for a vendor's product catalogue API (we can't call a real one from the course machine).
  * GET /api/v1/products?page=N&page_size=M[&updated_since=ISO]  ->  {"page":N,"total_pages":P,"total":T,"data":[...]}
  * Behaves like real APIs do: needs a Bearer token; rate-limits (every 4th request gets 429 + Retry-After);
  * and fails once (503) the first time page 7 is asked for. */
object MockApi {
  /** The catalogue. After SourceChanges has run (it leaves data/state/api_changed), every 25th product has a new price and updated_at. */
  def products: Seq[String] = { val changed = java.nio.file.Files.exists(java.nio.file.Paths.get("data/state/api_changed"))
    (1 to 1234).map { i =>
      val bump = changed && i % 25 == 0
      val updated = if (bump) "2026-11-06T15:00:00Z" else "2026-10-01T09:00:00Z"
      val price = (i * 37) % 9000 / 100.0 + 1
      s"""{"product_id":"P${f"$i%04d"}","name":"Product $i","category":"${Seq("Books", "Garden", "Kitchen", "Toys", "Sports")(i % 5)}","price":${f"${if (bump) price * 1.1 else price}%.2f"},"updated_at":"$updated"}""" } }
  def main(args: Array[String]): Unit = {
    val token = Secrets.get("API_TOKEN"); val port = args.headOption.map(_.toInt).getOrElse(8089)
    val calls = new AtomicInteger(0); val failedOnce = new java.util.concurrent.atomic.AtomicBoolean(false)
    val server = HttpServer.create(new InetSocketAddress("127.0.0.1", port), 0)
    server.createContext("/api/v1/products", (ex: HttpExchange) => {
      val q = Option(ex.getRequestURI.getQuery).getOrElse("").split("&").filter(_.contains("=")).map { kv => val Array(k, v) = kv.split("=", 2); k -> v }.toMap
      val page = q.getOrElse("page", "1").toInt; val size = math.min(q.getOrElse("page_size", "100").toInt, 100)
      val n = calls.incrementAndGet()
      def reply(code: Int, body: String, headers: (String, String)*): Unit = {
        headers.foreach { case (k, v) => ex.getResponseHeaders.add(k, v) }; ex.getResponseHeaders.add("Content-Type", "application/json")
        val b = body.getBytes("UTF-8"); ex.sendResponseHeaders(code, b.length); ex.getResponseBody.write(b); ex.close()
        println(f"request $n%3d  GET page=$page%-3d -> $code")
      }
      if (ex.getRequestHeaders.getFirst("Authorization") != s"Bearer $token") reply(401, """{"error":"invalid or missing token"}""")
      else if (n % 4 == 0) reply(429, """{"error":"rate limit exceeded"}""", "Retry-After" -> "1")
      else if (page == 7 && failedOnce.compareAndSet(false, true)) reply(503, """{"error":"service temporarily unavailable"}""")
      else {
        val ps = products; val all = q.get("updated_since").fold(ps)(since => ps.filter(_.split("\"updated_at\":\"")(1).take(20) > java.net.URLDecoder.decode(since, "UTF-8")))
        val pages = math.max(1, (all.size + size - 1) / size)
        reply(200, s"""{"page":$page,"page_size":$size,"total_pages":$pages,"total":${all.size},"data":[${all.slice((page - 1) * size, page * size).mkString(",")}]}""")
      }
    })
    server.start(); println(s"mock API listening on http://127.0.0.1:$port (token ${Secrets.redact(token)})")
  }
}
