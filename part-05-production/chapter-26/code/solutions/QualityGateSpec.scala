package cloud

import org.scalatest.funsuite.AnyFunSuite

/** Exercise A (solution): the gate, checked against the real counts of runs 1 and 2 (recorded driver logs). */
class QualityGateSpec extends AnyFunSuite {
  test("run 2, day 1 (2,926 of 300,000 quarantined) passes a 2% gate") {
    val v = QualityGate.check(300000, 2926, 0.02); assert(v.ok); assert(math.abs(v.share - 0.00975) < 1e-5)
  }
  test("run 1, day 1 (98,292 of 300,000: the generator bug) fails it") {
    val v = QualityGate.check(300000, 98292, 0.02); assert(!v.ok); assert(v.message.contains("32.76%"))
  }
  test("exactly at the limit passes; an empty day passes") {
    assert(QualityGate.check(1000, 20, 0.02).ok); assert(QualityGate.check(0, 0, 0.02).ok)
  }
  test("impossible counts are refused, not silently accepted") {
    intercept[IllegalArgumentException](QualityGate.check(10, 11, 0.02))
  }
}
