// Recursion on real data: how many files, and how many bytes, are inside a folder (and all its sub-folders)?
import java.io.File

object FolderSize {
  def countFiles(f: File): Int =
    if (f.isFile) 1                                   // base case: a file counts as one
    else {                                            // recursive case: a folder is the sum of its children
      var total = 0
      for (child <- f.listFiles()) total += countFiles(child)
      total
    }

  def totalBytes(f: File): Long =
    if (f.isFile) f.length()
    else {
      var total = 0L
      for (child <- f.listFiles()) total += totalBytes(child)
      total
    }

  def main(args: Array[String]): Unit = {
    val folder = new File(if (args.nonEmpty) args(0) else "src")
    println(s"Folder: ${folder.getPath}")
    println(s"Files:  ${countFiles(folder)}")
    println(s"Bytes:  ${totalBytes(folder)}")
  }
}
