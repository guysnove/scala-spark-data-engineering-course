from common import *

SM = "Monitoring the pipeline"

SCENES = [
vs(SM, "The monitor runs after every load", {"s1": "c_daily"}, [
  {"say": "The job definition, in the bundle. After the load, a monitor task. The key line is run if: all done. By default, a task runs only if the task before it succeeded. Ours runs whatever happened, because a failed load is exactly when we most need the monitor.", "show": ["s1", "b1"]},
  {"say": "A new daily job loads one day per run, the way production would. It has a time limit of one hour, and a health rule: Databricks marks a run unhealthy after twenty minutes.", "show": ["b2"]},
  {"say": "And the day is a job parameter. Notice it has a default value. Remember that; it will matter later.", "show": ["b3"]},
 ], {"b1": ("dy_monitor", "run even after a failure"), "b2": ("dy_health", "time limit + health rule"), "b3": ("dy_param", "a default day")}),
vs(SM, "What the monitor writes, and when it fails", {"s1": "c_monitor"}, [
  {"say": "The monitor itself. It computes a profile of each day from the run log and the raw rows, runs every check, and writes every result to ops dot health. Failed checks also go to ops dot alerts.", "show": ["s1", "b1"]},
  {"say": "Then, if any critical check failed, it throws an exception. That fails the task, which fails the run. And a failed run is visible everywhere: the Jobs page, the run history, the Jobs API, and any notification you connect to it. In this course we don't send notifications to a person; in a company, this is where the on call engineer's phone rings.", "show": ["b2"]},
 ], {"b1": ("mn_write", "every check, every run"), "b2": ("mn_fail", "critical → the run fails")}),
term(SM, "Deployed as 1.4.0, through the same checks", "deploy140", [
  {"say": "Version one point four point zero, deployed to dev with Chapter Twenty Eight's script, as dev's own CI identity, from a clean copy of the project: one job created, the daily job; one changed. The pipeline job ran days one to three, then the new monitor, and all seven deployment checks passed.", "show": ["l1"]},
 ], label=RECLAB, width=124),
term(SM, "The first day the monitor judged", "health3", [
  {"say": "And the monitor's verdict on day three, from the health table. Freshness: the day is loaded. Reconciliation: every row read was either loaded or quarantined. One percent quarantined. Three hundred thousand rows, as usual. A mean claim amount of twelve hundred and fifty dollars, as usual. And twenty six seconds, well within the limit. All OK.", "show": ["l1"]},
 ], label=SQLLAB, width=124),
term(SM, "The daily job, as deployed", "dailyjob", [
  {"say": "The daily job as Databricks stores it, version one point four point one by now. The timeout, the health rule, the day parameter with its default. The load task retries once, with a minimum interval of two minutes. The monitor runs if all done.", "show": ["l1"]},
 ], width=110),
term(SM, "A dashboard, created as code", "dashboard", [
  {"say": "For people, a dashboard. It's created by a small script from four SQL queries kept in the repository: the runs, the latest health of every check, the alerts, and where the time goes. So the dashboard is versioned like everything else, and can be recreated in any environment. It lives in the workspace's Shared folder.", "show": ["l1"]},
 ], width=124),
term(SM, "The dashboard's runs, today", "dash_runs", [
  {"say": "Its first query, run now, at the end of the day: five days loaded, about one percent quarantined each. And look at the load times. Days one to three, from the deployment run: fifty, thirty, twenty six seconds. Days four and five, from the daily job: fifty four and fifty five. Keep that in mind.", "show": ["l1"]},
 ], label=SQLLAB, width=118),
term(SM, "Lineage: every claim knows its file", "lineage", [
  {"say": "Lineage, at the row level. Every claim in silver carries the file its latest version came from. So we can ask: how many claims, and what mean amount, came from each day's file? This simple column turned out to be the key to the first incident. And at the table level, Unity Catalog records which tables were read to write each table, as we saw in Chapter Twenty Seven.", "show": ["l1"]},
 ], label=SQLLAB, width=124),
]
