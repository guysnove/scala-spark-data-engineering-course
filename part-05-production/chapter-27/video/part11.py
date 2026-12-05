from common import *

SK = "Case study: Anthem, 2015"

SCENES = [
{"type": "statement", "section": SK, "title": "Case study: Anthem, 2015",
 "text": "Attackers took the records of nearly 79 million people from a US health insurer's data warehouse: names, Social Security numbers, member IDs, addresses, dates of birth.",
 "sub": "The attack began with phishing emails to employees of a subsidiary (Dec 2014 – Jan 2015). In October 2018 Anthem paid HHS OCR $16 million, then the largest HIPAA settlement, and agreed to a corrective action plan.",
 "steps": [
  {"say": "A case study close to our domain. In early twenty fifteen, Anthem, one of the largest US health insurers, disclosed that attackers had taken the records of nearly seventy nine million people from its enterprise data warehouse: names, Social Security numbers, medical identification numbers, addresses, dates of birth, and more.", "show": ["s"]},
  {"say": "According to the settlement, the attack began with phishing emails to employees of a subsidiary, and ran from December twenty fourteen to January twenty fifteen. In twenty eighteen, Anthem paid the HHS Office for Civil Rights sixteen million dollars, then the largest HIPAA settlement ever, and agreed to a corrective action plan.", "show": ["sub"]},
 ]},
{"type": "table", "section": SK, "title": "What OCR alleged, and what this chapter built", "cols": ["OCR alleged Anthem failed to…", "In our platform"], "widths": [5.6, 6.8],
 "rows": [["conduct an enterprise-wide risk analysis", "classification of every table; a policy with rules; this chapter's review"],
          ["regularly review information system activity", "audit logs to a separate account; a reader script; refusals reviewed"],
          ["identify and respond to security incidents", "the scanner fails loudly; drift detection; denied access visible"],
          ["implement adequate minimum access controls", "default deny; least-privilege roles; masks; row filter; prod read-only"]],
 "steps": [
  {"say": "OCR alleged four failures. No enterprise wide risk analysis. Not regularly reviewing information system activity. Not identifying and responding to security incidents. And not implementing adequate minimum access controls to protect sensitive data.", "show": ["r1", "r2", "r3", "r4"]},
  {"say": "None of what we built would stop a phishing email. But look at the second column: classification and a reviewed policy; audit logs, kept apart and actually read; scanners and drift checks that fail loudly; and minimum access, with masks, so that one stolen identity reaches as little as possible. Governance limits how much one mistake can expose. Anthem settled without admitting liability; these were OCR's allegations, as reported in the settlement."},
 ]},
]
