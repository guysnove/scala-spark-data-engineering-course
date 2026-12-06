from common import *

SK = "Case study: Change Healthcare, 2024"

SCENES = [
{"type": "statement", "section": SK, "title": "Case study: Change Healthcare, February 2024",
 "text": "A ransomware attack shut down one of the largest US claims clearinghouses. Claims and payments stopped across the country, for weeks.",
 "sub": "Reported: outages from 21 February 2024; core claims and payment systems down for about two months; data of about 192.7 million people affected (HHS breach portal). It processes about 15 billion health care transactions a year (AHA).",
 "steps": [
  {"say": "A case study close to this platform. Our claims arrive through a clearinghouse. In the United States, a few clearinghouses carry most claims. On the twenty first of February twenty twenty four, Change Healthcare, one of the largest, was hit by ransomware and shut its network down. Billing systems at doctors' offices stopped; insurance claims stopped processing, across the country.", "show": ["s"]},
  {"say": "Core claims and payment systems were down for about two months. It was later reported as the largest breach of health data in US history, affecting about a hundred ninety three million people. The American Hospital Association put Change's volume at about fifteen billion health care transactions a year.", "show": ["sub"]},
 ]},
{"type": "table", "section": SK, "title": "What a data platform can and can't do about it", "cols": ["Lesson", "In our platform"], "widths": [5.4, 7.0],
 "rows": [["a single sender is a single point of failure", "sources are configuration: a second clearinghouse is one entry"],
          ["know at once that data stopped arriving", "freshness and volume checks; ops_daily per day"],
          ["catch-up means huge late batches", "late-arriving claims land in the right month; a late-arrival alert (exercise B)"],
          ["rebuild after an outage, and prove it", "full reprocessing with before/after totals"],
          ["protect what you hold", "least privilege, masks, secrets in a vault (Chapters 27-28)"]],
 "steps": [
  {"say": "No data platform could have prevented that attack: that's security's job, and the lesson of Chapter Twenty Seven. But a platform decides how well a payer copes. One sender is a single point of failure; in ours, a second clearinghouse is one configuration entry, and the same checks apply to it.", "show": ["r1"]},
  {"say": "You need to know immediately that data has stopped: freshness and volume checks do that. When senders catch up, weeks of claims arrive late at once: late arrivals must land in the right month, and a late arrival alert tells you it's happening. After an outage you rebuild, and prove the rebuild. And you protect what you hold, with least privilege and secrets kept out of code. Everything in this right column, you built in this course.", "show": ["r2", "r3", "r4", "r5"]},
 ]},
]
