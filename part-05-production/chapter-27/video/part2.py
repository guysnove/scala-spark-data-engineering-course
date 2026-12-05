from common import *

SC = "Classification and privacy"

SCENES = [
{"type": "table", "section": SC, "title": "A classification standard: four levels", "cols": ["Level", "Meaning", "Examples here", "Handling"], "widths": [2.2, 3.8, 3.6, 3.8],
 "rows": [["public", "may be published", "a published report", "no restriction"],
          ["internal", "for employees; harmless if leaked", "run logs, aggregate shares", "role-based read"],
          ["confidential", "harm if leaked; business-sensitive", "member-month totals (gold)", "named roles, need to know"],
          ["restricted", "personal or health data: legal duty", "claims, members, quarantine", "masked, logged, minimum necessary"]],
 "steps": [
  {"say": "Classification: deciding how sensitive each data set is, so that everyone handles it the same way. Most companies use a short ladder like this one. Public: may be published. Internal: for employees, harmless if it leaked, like our run logs.", "show": ["r1", "r2"]},
  {"say": "Confidential: harm if it leaked; our gold table, with paid amounts per member per month. And restricted: personal or health information, where the law puts duties on us. Every claim and member table is restricted. The level then decides the handling: who may read, whether values are masked, how access is logged. Four levels is enough. With ten, nobody remembers what they mean.", "show": ["r3", "r4"]},
 ]},
{"type": "compare", "section": SC, "title": "Personal data: direct and quasi-identifiers",
 "left": {"head": "Direct identifiers", "color": "orange", "items": ["identify a person on their own", "name, phone, email, address", "member id, Medicare number, SSN", "mask or remove before sharing"]},
 "right": {"head": "Quasi-identifiers", "color": "purple", "items": ["identify a person in combination", "date of birth, ZIP code, sex", "harmless alone, revealing together", "generalise: year of birth, 3-digit ZIP"]},
 "steps": [
  {"say": "Personal data, or P I I, comes in two kinds. Direct identifiers identify a person on their own: a name, a phone number, an email address, a member I D, a Medicare or Social Security number. Before data is shared, these are masked or removed.", "show": ["L"]},
  {"say": "Quasi identifiers are the subtle ones. A date of birth, a ZIP code, sex: each is shared by thousands of people. Combined, they can point to one person. Researchers have shown this repeatedly by re identifying people in data sets that had their names removed. So quasi identifiers are generalised: a year of birth instead of a date, the first three digits of a ZIP code instead of five.", "show": ["R"]},
 ]},
{"type": "cards", "section": SC, "title": "Health data in the US: PHI and HIPAA", "cols": 2,
 "cards": [{"head": "PHI", "body": "Health information that identifies a person, held by a health plan, provider or clearinghouse, or their business associates.", "color": "blue"},
           {"head": "Minimum necessary", "body": "Use and share only the minimum PHI needed for the purpose. In data terms: least privilege, column by column.", "color": "green"},
           {"head": "De-identification", "body": "Safe Harbor: remove 18 kinds of identifier (dates to year, ZIP to 3 digits…). Or an expert's statistical determination.", "color": "orange"},
           {"head": "Our data", "body": "Synthetic: no real person. We still treat it as PHI, so the controls are the ones a real plan needs.", "color": "purple"}],
 "steps": [
  {"say": "Health data in the United States: protected health information, or P H I, under HIPAA. It's health information that identifies a person, held by a health plan like ours, a provider, or a clearinghouse, or by their business associates, such as a cloud data platform vendor.", "show": ["c1"]},
  {"say": "Two HIPAA ideas shape data platforms. Minimum necessary: use and share only the minimum P H I needed for the purpose. In data terms, that's least privilege, down to individual columns. And de identification: the Safe Harbor method removes eighteen kinds of identifier, generalising dates to the year and ZIP codes to three digits in populous areas. The other method is a statistical determination by an expert.", "show": ["c2", "c3"]},
  {"say": "Our data is synthetic, but we treat it as P H I, so that the controls are exactly the ones a real health plan would need. This is not legal advice; real programs work with privacy officers and lawyers. But the engineering is ours to get right.", "show": ["c4"]},
 ]},
term(SC, "Synthetic members, so we have something sensitive to protect", "members_log", [
  {"say": "To practise on realistic sensitive data, the chapter's first job task creates a member directory: twenty thousand synthetic members, one for every member I D in the claims. Names come from two short lists, phone numbers use the fictional five five five oh one range, and emails use example dot com, a domain reserved for examples. About one per cent are flagged restricted: think of plan employees, whose records need extra protection.", "show": ["l1"]},
 ], width=110),
term(SC, "What the owner sees: everything", "owner_members", [
  {"say": "Here are the first three members, read by the owner identity, which sees the raw values. Names, full dates of birth, five digit ZIP codes, phone numbers, emails. Restricted data, by our standard. Hold that picture: later we'll read the same rows as an engineer.", "show": ["l1"]},
 ], label=SQLLAB, width=120),
]
