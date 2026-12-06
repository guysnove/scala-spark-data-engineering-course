from common import *

SN = "Incident 2: retries and repair"

SCENES = [
{"type": "cards", "section": SN, "title": "Retry strategies", "cols": 2,
 "cards": [{"head": "Retry: for blips", "body": "A network hiccup, a busy cloud API. Try again, a little later, a few times at most.", "color": "blue"},
           {"head": "Don't retry: for causes", "body": "A missing file, bad data, a bug. Trying again gives the same answer, later.", "color": "orange"},
           {"head": "Back off", "body": "Wait longer each time, so retries don't add load to a struggling system.", "color": "green"},
           {"head": "Only if it's safe", "body": "A retry repeats the work: every write must be idempotent.", "color": "purple"}],
 "steps": [
  {"say": "Before the second incident, retries. A retry is the right answer to a blip: a network hiccup, a cloud API that was briefly busy. Try again, a little later, a few times at most.", "show": ["c1"]},
  {"say": "It's the wrong answer to a cause: a missing file, bad data, a bug. Trying again just gives the same failure, later, and costs more. Good retries also back off, waiting longer each time, so they don't pile load onto a system that's already struggling.", "show": ["c2", "c3"]},
  {"say": "And a retry is only safe if repeating the work is harmless. That's why every write in our pipeline is idempotent: bronze and quarantine replace the day, silver merges, gold is recomputed.", "show": ["c4"]},
 ]},
vs(SN, "Our retry, and the day parameter", {"s1": "c_retry"}, [
  {"say": "Our load task retries once, at least two minutes after the failed attempt, and not after a timeout. The comment you see was corrected during this incident; you'll see why.", "show": ["s1", "b1"]},
  {"say": "And the day comes from the job parameter. Remember its default.", "show": ["b2"]},
 ], {"b1": ("dy_retry", "one retry"), "b2": ("dy_dayparam", "the day, from the job parameter")}),
{"type": "statement", "section": SN, "title": "Incident 2: the plan",
 "text": "The daily run for 5 November starts. The file hasn't arrived.",
 "sub": "Run for real in claims_dev: the job was started before the file was uploaded.",
 "steps": [
  {"say": "The second incident is the most common one in data engineering: the file is late. The daily run for the fifth of November starts, and the file isn't there. We started the run before uploading the file, for real, in dev.", "show": ["s", "sub"]},
 ]},
term(SN, "Every attempt", "i2_attempts", [
  {"say": "Every attempt, from the Jobs API. The first load attempt waited four hundred and eleven seconds for its cluster, nearly seven minutes, then failed in forty six: no input files for the fifth of November.", "show": ["l1"]},
  {"say": "Then the retry. We asked for at least two minutes between attempts. It started one second later. Why? Databricks counts that interval from the start of the failed attempt, not its end, as its documentation says. The first attempt had started seven minutes earlier, so the retry was already overdue. Our comment in the job file was wrong, and is now fixed.", "show": []},
  {"say": "Of course, the retry failed too: no amount of retrying creates a file. Then the monitor ran, because it runs when all is done, and failed the run."},
 ], label=INCLAB, width=150),
term(SN, "Freshness: critical", "i2_health", [
  {"say": "Its verdict: freshness critical. The latest day loaded is the fourth; the fifth should be. The data is stale, and the people who use it should be told. The runbook for stale data: is the file in landing? No. So contact the sender, and wait.", "show": ["l1"]},
 ], label=INCLAB, width=124),
term(SN, "The file arrives: repair the run", "i2_repair1", [
  {"say": "Three minutes later, the file arrives. Instead of starting a whole new run, we repair the failed one: only the failed tasks run again, the load and the monitor. And both succeed. Green. Done?", "show": ["l1"]},
  {"say": "Look at the driver log of the repaired load: day: the fourth of November. The repair didn't use the day the run was started with. It used the job parameter's default. It loaded day four again, and the monitor checked day four, so of course everything was OK. Day five was still missing, behind a green run."},
 ], label=INCLAB, width=124),
term(SN, "Repair again, with the day", "i2_repair2", [
  {"say": "Databricks' repair accepts job parameters, and its documentation says a repair uses the job's current settings. So the second repair passes the day explicitly. Now the load's log says the fifth of November.", "show": ["l1"]},
 ], label=INCLAB, width=124),
term(SN, "Day 5, verified", "i2_final", [
  {"say": "And the health table, which tells the whole story for the fifth: freshness critical at first; then every check OK, including silver against the file. Twenty minutes and thirty two seconds from the scheduled start to verified data.", "show": ["l1"]},
 ], label=INCLAB, width=150),
{"type": "bullets", "section": SN, "title": "What incident 2 taught us", "numbered": False,
 "items": ["Retries handle blips; detection handles causes", "The retry interval counts from the failed attempt's start",
           "A green run isn't proof: verify the day, not the run", "Idempotency turned a wrong-day load into a non-event",
           "Actions: pass job_parameters on repair; remove the default day (exercise C)"],
 "steps": [
  {"say": "Lessons. Retries handle blips; detection handles causes. Read the documentation of your retry settings: the interval counted from the start surprised us.", "show": ["i1", "i2"]},
  {"say": "A green run is not proof. Verify the day, not the run: the structured log's day field and the health rows per day are what exposed it. And idempotency turned loading the wrong day into a non event: day four loaded a third time, identical.", "show": ["i3", "i4"]},
  {"say": "The actions: the runbooks now say to pass the day on every repair, and to remove the default day, so a run without one fails immediately. That's exercise C.", "show": ["i5"]},
 ]},
]
