from common import *

SR = "Compute, runtimes and the build"

SCENES = [
{"type": "table", "section": SR, "title": "Databricks compute: which kind, for what", "cols": ["Compute", "Lives", "Billed (Premium)", "Use it for"], "widths": [3.0, 3.2, 2.8, 3.6],
 "rows": [["all-purpose cluster", "until you stop it (or auto-stop)", "$0.55/DBU + VMs", "notebooks, exploring, development"],
          ["job cluster (ours)", "created per job run, then gone", "$0.30/DBU + VMs", "scheduled pipelines: our JAR"],
          ["SQL warehouse, serverless", "seconds to start; auto-stops", "$0.70/DBU, VMs included", "SQL queries, dashboards, BI tools"],
          ["serverless jobs / notebooks", "managed by Databricks", "DBUs only (rate varies)", "Python/SQL tasks without cluster setup"]],
 "steps": [
  {"say": "Databricks compute comes in kinds, with different prices for the same machine. An all purpose cluster lives until you stop it: for notebooks and development, at fifty five cents a D B U on Premium, plus the virtual machines.", "show": ["r1"]},
  {"say": "A job cluster is created for one job run and deleted afterwards: thirty cents a D B U, plus machines. That's what production pipelines should use, and what our JAR runs on. Running a nightly pipeline on an all purpose cluster pays almost twice the Databricks rate for the same work.", "show": ["r2"]},
  {"say": "And serverless: SQL warehouses, which start in seconds and include the machines in a higher D B U price, and serverless jobs and notebooks. We use a serverless SQL warehouse for queries. Our compiled Scala JAR runs on classic job compute.", "show": ["r3", "r4"]},
 ]},
term(SR, "Runtimes in our workspace", "runtimes", [
  {"say": "The Databricks Runtime is the software on a cluster: a particular Spark, Scala and Java, plus Databricks' own engine and libraries. These are the runtimes offered in our workspace today. Nineteen, with Spark four point two point zero. And eighteen L T S, long term support, with Spark four point one point zero. Note: the course's local Spark is four point two point one, and none of these runtimes has it. The newest open source release is not what the cluster runs.", "show": ["l1"]},
  {"say": "We choose eighteen L T S: long term support means three years of fixes, which is what you want under a production pipeline."},
 ], width=110),
term(SR, "What is really on the cluster", "probe", [
  {"say": "Never assume: our Probe class runs as the first task of every job and prints what is really there. Runtime eighteen, Spark four point one point zero, Scala two point thirteen point sixteen, Java twenty one, Azul's build. Delta Lake is part of the runtime, so our build doesn't include it. The Microsoft SQL Server JDBC driver, version twelve point eight, is installed too.", "show": ["l1"]},
  {"say": "A D4ds v5 machine, four cores, and about seven and a half gigabytes for the driver's Java heap, of sixteen in the machine. And the job runs as our service principal, not as a person."},
 ], width=100),
{"type": "table", "section": SR, "title": "Compatibility matrix: laptop vs. cluster", "cols": ["", "Local (Chapters 1–25)", "Databricks Runtime 18 LTS", "Our cloud build"], "widths": [2.4, 3.2, 3.4, 3.4],
 "rows": [["Spark", "4.2.1", "4.1.0", "4.1.0, provided"],
          ["Scala", "2.13.18", "2.13.16", "2.13.16"],
          ["Java", "21 (OpenJDK)", "21.0.12 (Azul)", "--release 21"],
          ["Delta Lake", "delta-spark 4.4.1", "bundled (Databricks)", "not a dependency: SQL MERGE"],
          ["SQL Server JDBC", "—", "12.8 (bundled)", "not a dependency"],
          ["packaging", "sbt run", "JAR on a job cluster", "thin JAR, 52 KB"]],
 "steps": [
  {"say": "The compatibility matrix. Locally we used Spark four point two point one and Scala two point thirteen point eighteen. The cluster has Spark four point one point zero and Scala two point thirteen point sixteen. So the cloud build compiles against exactly those, with Spark marked 'provided': available when compiling, not packaged.", "show": ["r1", "r2"]},
  {"say": "Java twenty one on both sides. Delta Lake: locally a library, on Databricks part of the runtime; so the cloud code uses Delta only through SQL, MERGE INTO, and doesn't depend on the library at all. The JDBC driver is on the cluster too.", "show": ["r3", "r4", "r5"]},
  {"say": "The result: a thin JAR of fifty two kilobytes, containing only our classes. Mixing versions is the most common cause of cloud failures: a JAR built against a newer Spark can call a method the cluster doesn't have, and fail at run time with NoSuchMethodError. Scala two point thirteen patch versions are binary compatible; Spark minor versions don't promise that for every internal A P I.", "show": ["r6"]},
 ]},
vs(SR, "The cloud build file", {"s1": "c_build"}, [
  {"say": "The build file. The comment says where the versions come from, and that Probe checks them on the cluster.", "show": ["s1", "b1"]},
  {"say": "Spark SQL four point one point zero, Provided: on the compile class path, not in the JAR. The cluster supplies its own Spark; packaging ours would mean two Sparks on one class path.", "show": ["b2"]},
  {"say": "And the JAR name carries the version, so a job always points at one exact build. We went from one point zero point zero to one point zero point four during this chapter, and each is still in the volume.", "show": ["b3"]},
 ], {"b1": ("bd_runtime", "versions = the runtime"), "b2": ("bd_spark", "provided"), "b3": ("bd_jar", "versioned JAR name")}),
term(SR, "Testing against the cluster's Spark", "tests", [
  {"say": "The Chapter Twenty Five unit tests, copied in, run locally against Spark four point one point zero: the version the cluster runs. All sixteen pass.", "show": ["l1"]},
 ], label=LOCLAB, width=100),
vs(SR, "A real failure: three tests, one missing JVM flag", {"s1": "c_opens"}, [
  {"say": "But the first time, three of the sixteen failed, all on rows with dates: 'Failed to decode a row', caused by IllegalAccessException on the class sun dot util dot calendar dot ZoneInfo. It looked like a Spark four point one problem. It wasn't. On Java seventeen and later, Spark needs some of the JDK's internal packages opened, and our new build file opened only four of them. The fix is Spark's own list of module options. Databricks sets them on the cluster; locally you must set them yourself. The lesson: check the cause before blaming the version.", "show": ["s1", "b1"]},
 ], {"b1": ("bd_opens", "the JVM options Spark expects")}),
term(SR, "The JAR: only our classes", "package", [
  {"say": "Packaging. A fifty two kilobyte JAR; inside, only our classes in package cloud, and zero entries from org dot apache dot spark. If you ever see a two hundred megabyte JAR going to Databricks, something that should be provided was packaged.", "show": ["l1"]},
 ], label=LOCLAB, width=110),
]
