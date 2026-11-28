package txn.app

import com.typesafe.config.{Config, ConfigFactory}
import java.time.YearMonth
import scala.jdk.CollectionConverters._
import scala.util.Try
import txn.core.{RuleSettings, Segment}

final case class AppConfig(
    period: YearMonth,
    inputFile: String,
    accountsFile: String,
    outputDir: String,
    maxRejectionRate: Double,
    rules: RuleSettings
)

object AppConfig {

  /** Read and check the configuration once, at start-up. A bad setting is reported as a value, not a crash later. */
  def load(c: Config = ConfigFactory.load()): Either[String, AppConfig] = Try {
    val p                   = c.getConfig("processor"); val r = p.getConfig("rules")
    def money(path: String) = BigDecimal(r.getString(path))
    AppConfig(
      YearMonth.parse(p.getString("period")),
      p.getString("input-file"),
      p.getString("accounts-file"),
      p.getString("output-dir"),
      p.getDouble("max-rejection-rate"),
      RuleSettings(
        money("max-single-payment"),
        r.getStringList("blocked-categories").asScala.map(_.toUpperCase).toSet,
        Map(
          Segment.Standard -> money("overdraft-limits.standard"),
          Segment.Student  -> money("overdraft-limits.student"),
          Segment.Premium  -> money("overdraft-limits.premium")
        ),
        money("overdraft-fee"),
        money("max-cash-withdrawal")
      )
    )
  }.toEither.left.map(e => s"invalid configuration: ${e.getMessage}")
}
