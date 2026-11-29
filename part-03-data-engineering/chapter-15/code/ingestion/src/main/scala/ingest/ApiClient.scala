package ingest

import java.net.URI
import java.net.http.{HttpClient, HttpRequest, HttpResponse}
import java.nio.file.{Files, Paths}
import java.time.Duration

/** Pages through a REST API, landing each raw page as a file. Retries what is worth retrying, and can resume after a crash. */
class ApiClient(baseUrl: String, token: String, log: String => Unit = println) {
  private val http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build()

  /** One GET with retries: 429 waits Retry-After; 5xx and network errors back off exponentially; other 4xx fail at once. */
  def get(url: String, maxAttempts: Int = 5): String = {
    var attempt = 0
    while (true) {
      attempt += 1
      val req = HttpRequest.newBuilder(URI.create(url)).header("Authorization", s"Bearer $token").timeout(Duration.ofSeconds(10)).GET().build()
      val outcome = try Right(http.send(req, HttpResponse.BodyHandlers.ofString())) catch { case e: java.io.IOException => Left(e) }
      outcome match {
        case Right(r) if r.statusCode == 200 => return r.body
        case Right(r) if r.statusCode == 429 && attempt < maxAttempts =>
          val wait = r.headers.firstValue("Retry-After").map(_.toLong).orElse(1L); log(s"  429 rate limited: waiting ${wait}s (attempt $attempt)"); Thread.sleep(wait * 1000)
        case Right(r) if r.statusCode >= 500 && attempt < maxAttempts =>
          val wait = 250L * (1L << attempt); log(s"  ${r.statusCode} server error: retrying in ${wait}ms (attempt $attempt)"); Thread.sleep(wait)
        case Left(e) if attempt < maxAttempts =>
          val wait = 250L * (1L << attempt); log(s"  network error ${e.getClass.getSimpleName}: retrying in ${wait}ms"); Thread.sleep(wait)
        case Right(r) => throw new RuntimeException(s"HTTP ${r.statusCode} for $url after $attempt attempt(s): ${r.body.take(80)}")
        case Left(e) => throw e
      }
    }
    sys.error("unreachable")
  }

  /** Lands pages into `dir` (page_0001.json, ...). A state file records the last page landed, so a re-run resumes after it.
    * Returns (pages fetched now, total pages, total records the API reported). */
  def landAll(path: String, dir: String, pageSize: Int = 100, extra: String = "", stopAfter: Option[Int] = None): (Int, Int, Int) = {
    Files.createDirectories(Paths.get(dir)); val state = Paths.get(dir, "_state")
    var page = if (Files.exists(state)) Files.readString(state).trim.toInt + 1 else 1
    if (page > 1) log(s"  resuming after page ${page - 1}")
    var totalPages = Int.MaxValue; var total = 0; var fetched = 0
    while (page <= totalPages) {
      if (stopAfter.contains(fetched)) throw new RuntimeException(s"simulated crash after $fetched pages")
      val body = get(s"$baseUrl$path?page=$page&page_size=$pageSize$extra")
      totalPages = """"total_pages":(\d+)""".r.findFirstMatchIn(body).get.group(1).toInt
      total = """"total":(\d+)""".r.findFirstMatchIn(body).get.group(1).toInt
      Files.writeString(Paths.get(dir, f"page_$page%04d.json"), body)
      Files.writeString(state, page.toString)                 // written AFTER the page: a crash never skips a page
      fetched += 1; page += 1
    }
    (fetched, totalPages, total)
  }
}
