// Reading files asynchronously: each file is read in a Future; a failure becomes a value, never a crash.
package ingest

import scala.concurrent.{ExecutionContext, Future}
import scala.io.Source
import scala.util.Using

object Reader {
  def readFile(dir: String, file: String)(implicit ec: ExecutionContext): Future[Either[IngestError, FileResult]] =
    Future {
      Using(Source.fromFile(s"$dir/$file", "UTF-8"))(_.getLines().toList).toEither match {   // Try -> Either
        case Left(e)      => Left(FileUnreadable(file, e.getClass.getSimpleName))
        case Right(lines) =>
          val body = lines.drop(1).zipWithIndex.map { case (text, i) => Validate.line(file, i + 2, text) }  // +2: header is line 1
          Right(FileResult(file, body.size, body))
      }
    }.recover { case e: Throwable => Left(FileUnreadable(file, e.getMessage)) }    // anything unexpected: still a value
}
