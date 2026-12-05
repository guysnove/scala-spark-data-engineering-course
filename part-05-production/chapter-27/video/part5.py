from common import *

SM = "Masking and de-identification"

SCENES = [
vs(SM, "Masks are SQL functions", {"s1": "c_masks"}, [
  {"say": "Column masks. A mask is a SQL function that receives the real value and returns what the current reader may see. Ours all start from one condition: is the current user the owner? Only the owner, the pipeline identity, sees raw values.", "show": ["s1", "b1"]},
  {"say": "Everyone else gets a reduced value. A phone number keeps its last four digits, enough to confirm a caller, not to call them. A name becomes three stars. A birth date becomes the first of January of the same year; a ZIP code keeps three digits.", "show": ["b2"]},
  {"say": "And the row filter: a function that returns true for rows the reader may see. Restricted members are visible to the owner only. Unity Catalog applies masks and filters to every query, from every tool: SQL, notebooks, Spark jobs, BI tools. There's no back door that skips them.", "show": ["b3"]},
 ], {"b1": ("sq_owner", "who sees raw values"), "b2": ("sq_phone", "keep the last 4"), "b3": ("sq_filter", "row filter")}),
term(SM, "The same rows, as the engineer", "eng_members", [
  {"say": "The same three members as before, now read as the engineer. Names are stars. Birth dates are generalised to the year; ZIP codes to three digits. Phones keep the last four digits; emails keep the domain. The plan, which isn't personal, is untouched. The engineer can still debug a join or a count, without seeing who anyone is.", "show": ["l1"]},
 ], label=SQLLAB, width=120),
term(SM, "The row filter, by count", "owner_count", [
  {"say": "The row filter, by count. The owner sees all twenty thousand members, of whom one hundred and ninety nine are restricted.", "show": ["l1"]},
 ], label=SQLLAB, width=110),
term(SM, "…and as the engineer", "eng_count", [
  {"say": "The engineer sees nineteen thousand eight hundred and one: the restricted members simply aren't there. No error, no hint that they exist.", "show": ["l1"]},
 ], label=SQLLAB, width=110),
term(SM, "Masks inside a Spark job", "remote", [
  {"say": "One more thing we checked. Our sensitive data scanner, a Scala job, reads the masked members table on a job cluster. That worked, and the driver log shows how: each masked read was handed to Databricks' remote data filtering service, which applies the mask and the filter outside our cluster. A cluster we control can't be trusted to apply a mask on itself; so it doesn't.", "show": ["l1"]},
 ], width=110),
{"type": "compare", "section": SM, "title": "Masking, pseudonymising, de-identifying",
 "left": {"head": "Masking (what we just saw)", "color": "blue", "items": ["the stored data is unchanged", "the reader sees a reduced value", "decided at query time, per reader", "the owner still sees everything"]},
 "right": {"head": "Pseudonymising / de-identifying", "color": "green", "items": ["a new data set is produced", "identifiers replaced or removed", "safe to give to wider audiences", "can't be undone by the reader"]},
 "steps": [
  {"say": "Masking is one tool. The stored data doesn't change; each reader sees a reduced value, decided at query time. It's ideal for people inside the platform who need some access.", "show": ["L"]},
  {"say": "For wider audiences, we produce a new data set instead, where identifiers are replaced or removed before anyone sees it. That's our analysts' share. Two techniques: keyed pseudonyms for member level data, and aggregation with small cell suppression.", "show": ["R"]},
 ]},
vs(SM, "Keyed pseudonyms: HMAC-SHA256", {"s1": "c_pseudo"}, [
  {"say": "A pseudonym replaces the member I D with a code. Why not just hash it? Because our member I Ds have only twenty thousand possible values. Anyone can hash all twenty thousand and look the answer up in a second. A keyed hash, H MAC SHA two fifty six, mixes in a secret key: without the key, nobody can compute or reverse it. The same I D always gives the same pseudonym, so analysts can still follow one member across months.", "show": ["s1", "b1"]},
  {"say": "And the small cell rule. In aggregate outputs, a group of fewer than eleven people is suppressed. That's the threshold CMS uses for its public use files, and we've adopted it as our standard.", "show": ["b2"]},
 ], {"b1": ("ps_hmac", "HMAC-SHA256"), "b2": ("ps_cell", "small cells")}),
vs(SM, "The share, built by a Scala job", {"s1": "c_deid"}, [
  {"say": "The deidentify job. The key arrives as a Spark configuration value, which the job reads from a secret scope: we'll see where it's stored shortly. It's never logged.", "show": ["s1", "b1"]},
  {"say": "The member level share replaces member I D with the pseudonym. The aggregate share counts members per paid band and month, and nulls out any cell with fewer than eleven members, marking it as suppressed.", "show": ["b2", "b3"]},
 ], {"b1": ("di_key", "key from secrets"), "b2": ("di_share", "pseudonyms"), "b3": ("di_cells", "suppress < 11")}),
term(SM, "What the job reported", "deid_log", [
  {"say": "What the job reported, when it ran: sixty eight thousand three hundred and seventy member month rows, and eighteen cells in the aggregate. Zero suppressed: with twenty thousand members, every cell had at least eleven. One cell, members with no paid claims in September, had exactly eleven: right at the threshold, and kept. The rule is there for the day someone asks for a finer breakdown.", "show": ["l1"]},
 ], width=110),
term(SM, "The member-level share: pseudonyms", "deid_sample", [
  {"say": "And the member level share: member keys instead of member I Ds, with months, claims and paid amounts. The same member always has the same key.", "show": ["l1"]},
 ], label=SQLLAB, width=110),
{"type": "statement", "section": SM, "title": "A review finds our own mistake",
 "text": "The member-level share is pseudonymised, not de-identified: its codes are derived from member ids. It was classified internal, and analysts could read it.",
 "sub": "HIPAA's Safe Harbor method allows a re-identification code only if it is not derived from information about the individual (45 CFR 164.514(c)). Calling it de-identified would need an expert's determination. Its name, member_month_deid, over-promised.",
 "steps": [
  {"say": "While preparing this chapter, a review of our own design found a mistake. We had called the member level table member month deid, classified it internal, and given it to the analysts. But under HIPAA's Safe Harbor method, it is not de identified: Safe Harbor allows a re identification code only if it isn't derived from information about the individual, and ours is derived from the member I D, even if it's keyed.", "show": ["s"]},
  {"say": "So it's pseudonymised: much safer than raw I Ds, but still personal data. Calling it de identified would need an expert's determination. The name over promised, and the classification followed the name. Here's how governance as code handled the fix, step by step, for real.", "show": ["sub"]},
 ]},
term(SM, "1. Reclassify: the rules test fails", "review1", [
  {"say": "Step one: reclassify the table as confidential, in the policy. The tests run, and the rule we wrote earlier fires: the analyst can read a confidential table. The other rule tests fail too, because each one now sees this violation as well as its own. The policy refuses to compile into SQL until it's fixed.", "show": ["l1"]},
 ], label=RECLAB.replace("Azure Databricks · Runtime 18 LTS", "local · sbt"), width=124),
term(SM, "2. Narrow the access: green again", "review2", [
  {"say": "Step two: the analyst gets the aggregate table only, not the whole share schema. All eight tests pass.", "show": ["l1"]},
 ], label=RECLAB.replace("Azure Databricks · Runtime 18 LTS", "local · sbt"), width=110),
term(SM, "3. Apply, then look for drift", "review3", [
  {"say": "Step three: apply the policy. But applying only ever grants; it never takes anything away. So a drift check compares the grants the policy wants with the grants Unity Catalog actually holds. Sixteen wanted, seventeen held: one extra. The old schema wide SELECT on share, which still let the analyst read the pseudonymised table.", "show": ["l1"]},
 ], label=RECLAB.replace("Azure Databricks · Runtime 18 LTS", "SQL warehouse"), width=110),
term(SM, "4. Revoke the extra grant", "review4", [
  {"say": "Step four: fix mode revokes it, and the check now says no drift. Drift detection catches grants left over from an old policy, and grants someone made by hand. It now runs after every apply.", "show": ["l1"]},
 ], label=RECLAB.replace("Azure Databricks · Runtime 18 LTS", "SQL warehouse"), width=110),
term(SM, "The analyst, after the review", "an_deid", [
  {"say": "And the proof, as the analyst: the pseudonymised table is now refused. The aggregate share still works, as we saw. A design mistake, found by a review, fixed in code, enforced by a test, and cleaned up by drift detection.", "show": ["l1"]},
 ], label=SQLLAB, width=110),
]
