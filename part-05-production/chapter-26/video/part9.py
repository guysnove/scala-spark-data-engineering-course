from common import *

SC = "Case study: a cloud misconfiguration"

SCENES = [
{"type": "statement", "section": SC, "title": "Case study: Capital One, 2019",
 "text": "Data on about 100 million people in the US and 6 million in Canada was taken from a bank's cloud storage through a misconfigured web application firewall.",
 "sub": "In 2020 the OCC fined the bank $80 million for “failure to establish effective risk assessment processes prior to migrating significant information technology operations to the public cloud environment”, and for not correcting the deficiencies in time. (OCC news release 2020-101; mechanism as reported by the press.)",
 "steps": [
  {"say": "A case study about cloud access, and why this chapter was so careful with identities. In twenty nineteen, Capital One disclosed that personal information of about a hundred million people in the United States, and six million in Canada, had been taken from its cloud storage. According to press reports, the attacker exploited a misconfigured web application firewall to reach the bank's files.", "show": ["s"]},
  {"say": "In twenty twenty, the US bank regulator, the O C C, fined the bank eighty million dollars, for failing to establish effective risk assessment processes before migrating significant technology operations to the public cloud, and for not correcting the deficiencies in a timely manner. The cloud provider's infrastructure was not the failure: the configuration was the bank's responsibility. That's shared responsibility, at full scale.", "show": ["sub"]},
 ]},
{"type": "cards", "section": SC, "title": "What this chapter did about it", "cols": 2,
 "cards": [{"head": "Identities, not keys", "body": "A managed identity reads the lake; no storage key exists in code, config or logs. A leaked file grants nothing.", "color": "blue"},
           {"head": "Least privilege, narrow scope", "body": "Roles on one storage account, not the subscription. The robot account can touch one resource group.", "color": "green"},
           {"head": "Governed names, not paths", "body": "Unity Catalog decides who reads which table; jobs use catalog.schema.table, never raw storage paths.", "color": "orange"},
           {"head": "Secrets stay secret", "body": "Passwords in a secret scope, redacted in logs; local credentials git-ignored. GitHub's push protection caught one slip.", "color": "purple"}],
 "steps": [
  {"say": "What this chapter did about that kind of risk. Identities, not keys: a managed identity reads the lake, and no storage key exists anywhere in our code, configuration or logs. And least privilege on a narrow scope: roles on one storage account, and a deployment identity limited to one resource group.", "show": ["c1", "c2"]},
  {"say": "Governed names, not paths: Unity Catalog decides who may read which table. And secrets stay secret: the SQL password lives in a secret scope and is redacted in logs. One honest note: while preparing this course, a commit once included a local Azure sign in cache; GitHub's secret scanning refused the push, and the folder is now ignored. Layers of protection exist because people make mistakes. Chapter Twenty Seven goes deeper into governance and security.", "show": ["c3", "c4"]},
 ]},
]
