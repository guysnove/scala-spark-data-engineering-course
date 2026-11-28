// Java interoperability: use any Java library from Scala, and convert collections at the boundary.
import java.time.{LocalDate, DayOfWeek}
import java.time.temporal.ChronoUnit
import java.util.{ArrayList => JList, HashMap => JMap}
import scala.jdk.CollectionConverters._

object JavaInterop {
  def main(args: Array[String]): Unit = {
    val d = LocalDate.of(2026, 11, 28)                                      // a Java class, used directly
    println(s"$d is a ${d.getDayOfWeek}; weekend? ${Set(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY).contains(d.getDayOfWeek)}")
    println(s"days until 2027-01-01: ${ChronoUnit.DAYS.between(d, LocalDate.of(2027, 1, 1))}")

    val javaList = new JList[String](); javaList.add("NW-1001"); javaList.add("NW-2001")   // a mutable Java list
    val scalaList: List[String] = javaList.asScala.toList                 // Java -> Scala
    println(s"Java list $javaList -> Scala ${scalaList.map(_.toLowerCase)}")
    val backToJava: java.util.List[String] = scalaList.asJava             // Scala -> Java
    println(s"back to Java: ${backToJava.getClass.getSimpleName} of size ${backToJava.size}")

    val javaMap = new JMap[String, String](); javaMap.put("NW-1001", "Amara")
    val missing: String = javaMap.get("NW-9999")                           // Java returns null for "missing"
    println(s"Java get of a missing key: $missing; wrapped in Option: ${Option(missing)}; present: ${Option(javaMap.get("NW-1001"))}")
  }
}
