package ingest

import java.nio.file.{Files, Paths}

/** The API client on its own: a wrong token, then pagination with rate limits and a server error, then a crash and a resume. */
object ApiDemo {
  def main(args: Array[String]): Unit = {
    val api = "http://127.0.0.1:8089"
    println("-- 1. A wrong token: 401 is not retried (retrying can't fix it)")
    try new ApiClient(api, "not-the-token").get(s"$api/api/v1/products?page=1") catch { case e: Exception => println("  " + e.getMessage) }
    println("-- 2. All pages, 100 per page, with retries")
    val dir = "data/demo/api"; if (Files.exists(Paths.get(dir))) Files.list(Paths.get(dir)).forEach(Files.delete(_))
    val client = new ApiClient(api, Secrets.get("API_TOKEN"))
    try client.landAll("/api/v1/products", dir, 100, stopAfter = Some(5)) catch { case e: Exception => println("  CRASH: " + e.getMessage) }
    println(s"  landed so far: ${Files.list(Paths.get(dir)).filter(_.toString.endsWith(".json")).count()} pages; state file says last page = ${Files.readString(Paths.get(dir, "_state"))}")
    println("-- 3. Run again: resume after the last landed page")
    val (fetched, pages, total) = client.landAll("/api/v1/products", dir, 100)
    println(s"  fetched $fetched more; $pages pages in total, $total products reported by the API")
  }
}
