// val: a name for a value that never changes.  var: a variable that can change.
object Values {
  def main(args: Array[String]): Unit = {
    val hourlyRate = 18.50          // val: fixed for this program
    var hoursWorked = 7.5           // var: we will change it
    println(s"Hours so far: $hoursWorked")
    hoursWorked = hoursWorked + 2   // allowed: hoursWorked is a var
    println(s"Hours now:    $hoursWorked")
    val pay = hourlyRate * hoursWorked
    println(s"Pay:          $pay")
  }
}
