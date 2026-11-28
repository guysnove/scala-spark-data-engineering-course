package ingest

import scala.concurrent.{Await, Future}
import scala.concurrent.duration._
import scala.io.Source
import scala.util.Using

object Main {
  def main(args: Array[String]): Unit = {
    implicit val ec: scala.concurrent.ExecutionContext = scala.concurrent.ExecutionContext.global
    val dir = "data/incoming"
    val files = Using(Source.fromFile("data/manifest.txt"))(_.getLines().map(_.trim).filter(_.nonEmpty).toList).get
    println(s"Ingesting ${files.size} files in parallel: ${files.mkString(", ")}")

    val t0 = System.nanoTime()
    val all: Future[List[Either[IngestError, FileResult]]] = Future.traverse(files)(f => Reader.readFile(dir, f))
    val results = Await.result(all, 30.seconds)                       // the only place we wait: the edge of the program
    println(s"All files finished in ${(System.nanoTime() - t0) / 1000000} ms")

    val (fileErrors, fileResults) = results.partitionMap(identity)
    val (lineErrors, parsed)      = fileResults.flatMap(_.parsed).partitionMap(identity)
    val (accepted, duplicates)    = Validate.removeDuplicates(parsed)
    val errors: List[IngestError] = fileErrors ++ lineErrors ++ duplicates

    println("\nPer file")
    fileResults.foreach { r =>
      val ok = accepted.count(_.file == r.file)
      println(f"  ${r.file}%-20s ${r.lines}%3d lines  $ok%3d accepted  ${r.lines - ok}%2d rejected")
    }
    fileErrors.foreach(e => println(s"  ${Report.describe(e)}"))

    println(s"\nErrors (${errors.size})")
    errors.foreach(e => println(s"  ${Report.describe(e)}"))

    println(s"\nAccepted ${accepted.size} transactions, total by type:")
    accepted.groupMapReduce(_.kind)(_.amount)(_ + _).toList.sortBy(_._1.toString)
      .foreach { case (k, total) => println(f"  $k%-11s £$total%,10.2f") }

    new java.io.File("data/out").mkdirs()
    Report.writeLines("data/out/accepted.csv", "id,date,account,type,amount,file", accepted.map(Report.csv))
    Report.writeLines("data/out/errors.txt", s"# ${errors.size} errors", errors.map(e => Report.describe(e)))
    println("\nWrote data/out/accepted.csv and data/out/errors.txt")

    if (fileErrors.nonEmpty) {                                        // partial success: say so with the exit code
      println(s"PARTIAL: ${fileErrors.size} file(s) could not be read")
      sys.exit(2)
    }
  }
}
