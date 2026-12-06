package gov

import org.scalatest.funsuite.AnyFunSuite

class DetectSpec extends AnyFunSuite {
  test("values are recognised by their shape") {
    assert(Detect.classify("contact", Seq("alex.chen.1@example.com", "sam.silva.2@example.com")) == Some("email"))
    assert(Detect.classify("c1", Seq("212-555-0142", "(415) 555-0199")) == Some("phone"))
    assert(Detect.classify("c2", Seq("02139", "94110-1234")) == Some("zip"))
    assert(Detect.classify("who", Seq("M00042", "M19999")) == Some("member_id"))
  }
  test("a few matches are not enough (80% of the non-empty samples must match)") {
    assert(Detect.classify("notes", Seq("call 212-555-0142", "ok", "ok", "M00001", "fine")) == None)
  }
  test("names and dates of birth are found by the column name; amounts are not sensitive") {
    assert(Detect.classify("last_name", Seq("Rivera", "Chen")) == Some("name"))
    assert(Detect.classify("birth_date", Seq("1971-03-04")) == Some("birth_date"))
    assert(Detect.classify("amount", Seq("120.00", "75.25")) == None)
  }
  test("empty and null samples are ignored") {
    assert(Detect.classify("x", Seq(null, "", " ")) == None)
  }
  test("verdicts") {
    assert(Detect.verdict(Some("email"), tagged = false) == "UNTAGGED")
    assert(Detect.verdict(Some("email"), tagged = true) == "OK (tagged)")
    assert(Detect.verdict(None, tagged = true) == "OK (tagged by policy)")
  }
}

class PseudonymSpec extends AnyFunSuite {
  test("HMAC-SHA256 matches RFC 4231 test case 2 (first 12 bytes)") {
    assert(Pseudonym("Jefe".getBytes("UTF-8"), "what do ya want for nothing?") == "5bdcc146bf60754e6a042426")
  }
  test("same key and id: same pseudonym; another key: another pseudonym") {
    val (k1, k2) = ("key-one".getBytes("UTF-8"), "key-two".getBytes("UTF-8"))
    assert(Pseudonym(k1, "M00042") == Pseudonym(k1, "M00042"))
    assert(Pseudonym(k1, "M00042") != Pseudonym(k2, "M00042"))
    assert(Pseudonym(k1, "M00042") != Pseudonym(k1, "M00043"))
  }
}

class MakeMembersSpec extends AnyFunSuite {
  val rows = MakeMembers.rows(20000)
  test("one row per member id M00000-M19999") {
    assert(rows.map(_._1).distinct.size == 20000 && rows.head._1 == "M00000" && rows.last._1 == "M19999")
  }
  test("only fictional contact details: 555-01xx phones, example.com emails") {
    assert(rows.forall(r => r._6.matches("""\d{3}-555-01\d{2}""") && r._7.endsWith("@example.com")))
  }
  test("about 1% restricted members, and the same data every time (seeded)") {
    val n = rows.count(_._9); assert(n > 100 && n < 300, n)
    assert(MakeMembers.rows(50) == MakeMembers.rows(50))
  }
}
