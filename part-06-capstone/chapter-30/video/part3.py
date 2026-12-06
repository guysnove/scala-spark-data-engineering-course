from common import *

SL = "Bronze, silver and gold"

SCENES = [
{"type": "table", "section": SL, "title": "The layers, and their tables", "cols": ["Layer", "Table", "What it holds"], "widths": [1.6, 4.0, 6.8],
 "rows": [["bronze", "claims_raw", "every row as received, all text; source system, file, fingerprint, load day"],
          ["bronze", "member_plans_raw", "each day's extract of the enrollment system, as received"],
          ["silver", "claims", "valid claims, latest version only (merged)"],
          ["silver", "claims_history", "every valid version of every claim"],
          ["silver", "claims_quarantine", "invalid rows, with every rule they broke"],
          ["silver", "member_plans", "plan history: valid from, valid to, current"],
          ["gold", "member_month, paid_by_plan_month, ops_daily", "reports: by member, by plan, and how each day went"],
          ["ops", "file_log, run_log, health, alerts, stage_metrics", "the platform's own records"]],
 "steps": [
  {"say": "The layers. Bronze keeps everything as received, as text, with lineage: which system, which file, which fingerprint, which day. If anything goes wrong later, bronze is where we rebuild from.", "show": ["r1", "r2"]},
  {"say": "Silver holds clean data: the latest version of each valid claim; a new history table with every version; the quarantine of invalid rows, with their reasons; and members' plans with their history.", "show": ["r3", "r4", "r5", "r6"]},
  {"say": "Gold holds the reports: per member, per plan, and an operations table, one row per day. And the ops schema keeps the platform's own records, from Chapters Twenty Eight and Twenty Nine, plus the new file log.", "show": ["r7", "r8"]},
 ]},
vs(SL, "History: every version of every claim", {"s1": "c_history"}, [
  {"say": "Silver's merge keeps only the latest version of a claim. That's what reports want, but it forgets. So after the merge, every valid version is also merged into a history table, matched on the claim, its version and its update time, and only inserted, never updated. A re run inserts nothing new. That's historical data management at its simplest: never overwrite what was true.", "show": ["s1", "b1"]},
 ], {"b1": ("hi_merge", "insert-only history")}),
term(SL, "The enrollment system, in Azure SQL", "seed1", [
  {"say": "The third source needs a system to extract from. A small tool plays the part of the enrollment system: it writes twenty thousand synthetic member plans into the Azure SQL database, over JDBC, with the password from Databricks' secret scope, never in the code. The database is on the free offer and was paused; it woke up on the first connection.", "show": ["l1"]},
 ], label=RECLAB, width=124),
vs(SL, "Plan history: a slowly changing dimension", {"s1": "c_scd2"}, [
  {"say": "The enrollment system only knows each member's current plan. We keep the history ourselves, as a slowly changing dimension, type two. Each day, we compare the extract with our open rows: a member we've never seen is NEW; a different plan is CHANGED.", "show": ["s1", "b1"]},
  {"say": "Then two statements. Close the open row of every changed member, ending the day before the change. And open a new row for every new or changed plan, valid until further notice. Nothing is ever deleted: on any date, we know which plan was valid.", "show": ["b2"]},
 ], {"b1": ("en_changes", "NEW or CHANGED"), "b2": ("en_merge", "close, then open")}),
vs(SL, "Gold: the plan valid on the service date", {"s1": "c_pit"}, [
  {"say": "And that's what gold uses. Paid by plan by month prices each claim by the plan valid on its service date: a point in time join. Equality on the member, so Spark can use a hash join, and the date range as a condition. The plan table is small, so it's broadcast to every task: no shuffle of the claims at all. We'll measure what that's worth.", "show": ["s1", "b1"]},
 ], {"b1": ("go_pit", "point in time, broadcast")}),
]
