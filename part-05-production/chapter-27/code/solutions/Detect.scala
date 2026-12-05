package gov

/** Sensitive-data detectors: pure functions over sample values, so they are unit-tested without Spark.
  * A column is flagged when most non-empty sampled values match, or when its name says what it is. */
object Detect {
  private val patterns: Seq[(String, scala.util.matching.Regex)] = Seq(
    "email"     -> """^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}$""".r,
    "phone"     -> """^\(?\d{3}\)?[-. ]?\d{3}[-. ]?\d{4}$""".r,
    "zip"       -> """^\d{5}(-\d{4})?$""".r,
    "member_id" -> """^M\d{5}$""".r,
    "ssn"       -> """^\d{3}-\d{2}-\d{4}$""".r,
    // Exercise B: Medicare Beneficiary Identifier (CMS format: 11 characters; letters S, L, O, I, B and Z are never used;
    // often shown with dashes after the 4th and 7th character, e.g. 1EG4-TE5-MK73, CMS's published example)
    "mbi"       -> """^[1-9][AC-HJKMNP-RT-Y][AC-HJKMNP-RT-Y0-9]\d-?[AC-HJKMNP-RT-Y][AC-HJKMNP-RT-Y0-9]\d-?[AC-HJKMNP-RT-Y]{2}\d{2}$""".r)
  private val names: Seq[(String, String)] = Seq(
    "first_name" -> "name", "last_name" -> "name", "full_name" -> "name", "birth" -> "birth_date", "dob" -> "birth_date",
    "address" -> "address", "ssn" -> "ssn", "email" -> "email", "phone" -> "phone", "zip" -> "zip", "member_id" -> "member_id", "mbi" -> "mbi", "medicare" -> "mbi")

  /** What a column looks like it holds, if anything sensitive. threshold: share of non-empty samples that must match. */
  def classify(column: String, samples: Seq[String], threshold: Double = 0.8): Option[String] = {
    val vals = samples.filter(v => v != null && v.trim.nonEmpty)
    val byValue = if (vals.isEmpty) None else patterns.collectFirst {
      case (kind, re) if vals.count(v => re.findFirstIn(v.trim).isDefined).toDouble / vals.size >= threshold => kind }
    byValue.orElse(names.collectFirst { case (hint, kind) if column.toLowerCase.contains(hint) => kind })
  }

  /** Verdict for one column: sensitive and tagged, sensitive but not tagged (a policy gap), or nothing to report. */
  def verdict(detected: Option[String], tagged: Boolean): String = (detected, tagged) match {
    case (Some(_), true)  => "OK (tagged)"
    case (Some(_), false) => "UNTAGGED"
    case (None, true)     => "OK (tagged by policy)"
    case (None, false)    => "-"
  }
}

/** Keyed pseudonyms: HMAC-SHA256(key, id). The same id always gives the same pseudonym (joins still work), but without
  * the key it can't be reversed or recomputed, unlike a plain hash of a 5-character id, which anyone can brute-force. */
object Pseudonym {
  def apply(key: Array[Byte], id: String): String = {
    val mac = javax.crypto.Mac.getInstance("HmacSHA256"); mac.init(new javax.crypto.spec.SecretKeySpec(key, "HmacSHA256"))
    mac.doFinal(id.getBytes("UTF-8")).take(12).map(b => f"${b & 0xff}%02x").mkString
  }
  /** Small cells: a group of fewer than this many people is suppressed in shared outputs (CMS's public-use rule of 11). */
  val MinCell = 11
}
