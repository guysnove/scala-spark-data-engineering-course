// Guided 2: the shapes of a notification, as a sealed trait (an ADT).
sealed trait Notification
case class Email(to: String, subject: String) extends Notification
case class Sms(number: String, text: String) extends Notification
case class Push(deviceId: String, title: String) extends Notification

object Notifications {
  def channel(n: Notification): String = n match {
    case _: Email => "email"
    case _: Sms   => "sms"
    case _: Push  => "push"
  }

  def preview(n: Notification): String = n match {
    case Email(to, subject)               => s"Email to $to: $subject"
    case Sms(number, text) if text.length > 160 => s"SMS (2 parts) to $number"
    case Sms(number, text)                => s"SMS to $number: $text"
    case Push(device, title)              => s"Push to $device: $title"
  }

  def main(args: Array[String]): Unit = {
    val all = List(Email("amara@example.com", "Your statement is ready"), Sms("07700 900123", "Payment of £49.99 declined"),
                   Sms("07700 900456", "x" * 200), Push("device-42", "Salary received"))
    for (n <- all) println(f"${channel(n)}%-6s ${preview(n)}")
  }
}
