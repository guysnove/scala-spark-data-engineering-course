package gov

import org.scalatest.funsuite.AnyFunSuite

/** Exercise B (solution): the Medicare Beneficiary Identifier detector. Synthetic values only. */
class MbiSpec extends AnyFunSuite {
  test("CMS's published example, with and without dashes") {
    assert(Detect.classify("x", Seq("1EG4-TE5-MK73", "1EG4TE5MK73")) == Some("mbi"))
  }
  test("letters CMS never uses (S, L, O, I, B, Z) don't match") {
    assert(Detect.classify("x", Seq("1SG4-TE5-MK73", "1EG4-TE5-MK7Z".dropRight(1) + "O")) == None)
  }
  test("a member id is still a member id, not an MBI") {
    assert(Detect.classify("x", Seq("M00042")) == Some("member_id"))
  }
  test("found by column name too") {
    assert(Detect.classify("medicare_id", Seq("pending")) == Some("mbi"))
  }
}
