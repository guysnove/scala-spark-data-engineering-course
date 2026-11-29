package etl

import org.scalatest.funsuite.AnyFunSuite

/** Unit tests for the pipeline's own logic: no Spark cluster, no data. */
class PipelineSpec extends AnyFunSuite {
  def s(n: String, deps: String*) = StepConf(n, "x", "x", "x", deps, Map.empty, Map.empty, "")

  test("levels: every step comes after the steps it depends on") {
    val lv = Config.levels(Config.load().steps)
    val pos = lv.zipWithIndex.flatMap { case (l, i) => l.map(_ -> i) }.toMap
    for (st <- Config.load().steps; d <- st.depends) assert(pos(d) < pos(st.name), s"${st.name} after $d")
    assert(lv.head.toSet == Set("bronze_dispensing", "silver_products", "silver_stores"))
  }
  test("a dependency cycle is rejected") {
    val e = intercept[RuntimeException](Config.levels(Seq(s("a", "c"), s("b", "a"), s("c", "b"))))
    assert(e.getMessage.contains("cycle"))
  }
  test("an unknown dependency is rejected") {
    assert(intercept[RuntimeException](Config.levels(Seq(s("a", "typo")))).getMessage.contains("unknown step typo"))
  }
  test("batch date ranges are inclusive") {
    assert(Pipeline.dates("2026-11-02:2026-11-05") == Seq("2026-11-02", "2026-11-03", "2026-11-04", "2026-11-05"))
  }
}
