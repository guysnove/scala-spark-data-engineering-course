package tools

/** ops/tool.sh RecordRun <run_id> <out_dir> : saves a job run as Databricks recorded it (Jobs API) with each task's
  * output, so the course can show runs that were paid for once without running them again. */
object RecordRun {
  def main(argv: Array[String]): Unit = {
    val Array(runId, out) = argv; new java.io.File(out).mkdirs()
    val fmt = java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss").withZone(java.time.ZoneId.systemDefault())
    def ms(v: ujson.Value) = fmt.format(java.time.Instant.ofEpochMilli(v.num.toLong))
    val r = Cli.databricks("jobs", "get-run", runId)
    val tasks = r("tasks").arr.sortBy(_("start_time").num).map { t =>
      val o = Cli.databricks("jobs", "get-run-output", t("run_id").num.toLong.toString)
      ujson.Obj("task" -> t("task_key"), "start" -> ms(t("start_time")), "end" -> ms(t("end_time")),
        "setup_s" -> (t.obj.get("setup_duration").map(_.num).getOrElse(0.0) / 1000).toInt, "run_s" -> (t.obj.get("execution_duration").map(_.num).getOrElse(0.0) / 1000).toInt,
        "result" -> t("state").obj.getOrElse("result_state", ujson.Null), "error" -> o.obj.getOrElse("error", ujson.Null), "logs" -> o.obj.getOrElse("logs", ujson.Null))
    }
    val rec = ujson.Obj("run_id" -> r("run_id"), "job" -> r.obj.getOrElse("run_name", ujson.Null), "start" -> ms(r("start_time")), "end" -> ms(r("end_time")),
      "result" -> r("state").obj.getOrElse("result_state", ujson.Null),
      "cluster" -> r("tasks").arr.headOption.flatMap(_.obj.get("cluster_instance")).flatMap(_.obj.get("cluster_id")).getOrElse(ujson.Null), "tasks" -> tasks)
    val f = s"$out/$runId.json"; java.nio.file.Files.writeString(java.nio.file.Path.of(f), ujson.write(rec, indent = 1))
    println(s"saved $f: ${rec("job").strOpt.getOrElse("")} ${rec("result").strOpt.getOrElse("")}")
  }
}
