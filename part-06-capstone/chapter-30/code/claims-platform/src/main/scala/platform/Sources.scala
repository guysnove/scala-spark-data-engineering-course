package platform

/** Chapter 30: every input the platform accepts, described as data. Adding a source is adding an entry here (and a test):
  * the readers, the file tracking, the validation and bronze are generic.
  *   name     - our name for the feed
  *   system   - the system that sends it (kept on every bronze row: lineage)
  *   format   - csv (also .csv.gz: Spark decompresses by the file name) or json (one JSON object per line)
  *   prefix   - folder under the landing container
  *   file     - the file name pattern; its first group is the claims day the file belongs to */
final case class Source(name: String, system: String, format: String, prefix: String, file: String, options: Map[String, String] = Map.empty) {
  private val re = file.r
  def dayOf(fileName: String): Option[String] = fileName match { case re(day, _*) => Some(day); case _ => None }
}

object Sources {
  val all: Seq[Source] = Seq(
    Source("claims_csv", "clearinghouse", "csv", "claims", """claims_(\d{4}-\d{2}-\d{2})(_[a-z0-9]+)?\.csv(\.gz)?""", Map("header" -> "true")),
    Source("portal_json", "provider-portal", "json", "portal", """portal_(\d{4}-\d{2}-\d{2})(_[a-z0-9]+)?\.jsonl(\.gz)?"""))
  def byName(n: String): Source = all.find(_.name == n).getOrElse(sys.error(s"unknown source $n"))
}
