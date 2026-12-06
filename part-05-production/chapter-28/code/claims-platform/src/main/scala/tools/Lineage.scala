package tools

/** ops/tool.sh Lineage <catalog.schema.table> [column] : what a table (or one column) was built from and what uses it,
  * as Unity Catalog recorded automatically when jobs, notebooks and queries ran (Lineage Tracking REST API). */
object Lineage {
  def main(argv: Array[String]): Unit = {
    val table = argv(0)
    def api(path: String, body: ujson.Obj) = Cli.json("databricks", "api", "get", path, "--json", ujson.write(body))
    if (argv.length > 1) {
      val d = api("/api/2.0/lineage-tracking/column-lineage", ujson.Obj("table_name" -> table, "column_name" -> argv(1)))
      for (c <- d.obj.get("upstream_cols").map(_.arr).getOrElse(Nil))
        println(s"$table.${argv(1)}  <-  ${c("catalog_name").str}.${c("schema_name").str}.${c("table_name").str}.${c("name").str}   (recorded ${c("lineage_timestamp").str.take(16)})")
    } else {
      val d = api("/api/2.0/lineage-tracking/table-lineage", ujson.Obj("table_name" -> table, "include_entity_lineage" -> true))
      val jobNames = scala.collection.mutable.Map[Long, String]()
      def jobName(id: Long) = jobNames.getOrElseUpdate(id, scala.util.Try(Cli.databricks("jobs", "get", id.toString)("settings")("name").str).getOrElse("?"))
      for ((side, arrow) <- Seq("upstreams" -> "built from", "downstreams" -> "used by"); x <- d.obj.get(side).map(_.arr).getOrElse(Nil)) {
        val what = x.obj.get("tableInfo").map(t => s"${t("catalog_name").str}.${t("schema_name").str}.${t("name").str}").getOrElse("(no table)")
        val jobs = x.obj.get("jobInfos").map(_.arr.map(j => jobName(j("job_id").num.toLong))).getOrElse(Nil)
        val nb = x.obj.get("notebookInfos").flatMap(_.arr.headOption).map(n => s", notebook ${n("notebook_id").num.toLong}").getOrElse("")
        println(f"$arrow%-10s  $what%-36s  by ${if (jobs.isEmpty) "-" else jobs.distinct.mkString(", ")}$nb")
      }
    }
  }
}
