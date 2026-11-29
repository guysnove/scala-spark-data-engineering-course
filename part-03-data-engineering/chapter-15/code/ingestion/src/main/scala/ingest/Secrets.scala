package ingest

/** Credentials come from the environment, never from code. Missing ones stop the program with a clear message. */
object Secrets {
  def get(name: String): String = sys.env.getOrElse(name, sys.error(s"$name is not set: run scripts/make-local-secrets.sh, then `source local.env`"))
  /** For logs: show that a secret is present without revealing it. */
  def redact(s: String): String = if (s.length <= 4) "****" else s.take(2) + "*" * (s.length - 4) + s.takeRight(2)
  def jdbcUrl = "jdbc:h2:" + new java.io.File("data/db/shop").getAbsolutePath
}
