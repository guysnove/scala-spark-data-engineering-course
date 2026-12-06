from common import *

SP = "Production engineering"

SCENES = [
term(SP, "Tests, on every change", "tests", [
  {"say": "Production engineering. Sixty four tests run on every change: the pipeline's rules from Chapter Twenty Five, governance from Twenty Seven, observability from Twenty Nine, and the capstone's own.", "show": ["l1"]},
 ], label=LOCLAB, width=118),
term(SP, "The capstone's own tests", "platform_tests", [
  {"say": "The capstone's tests, each one sentence about behaviour. File names map to sources and days. Validation rejects an empty file, a wrong header, and a cut off gzip file, with the reason. A re sent file is a duplicate. Both readers produce one bronze shape. The plan history finds new and changed members. And the point in time join prices each claim by the right plan, with a broadcast join, checked in the plan itself.", "show": ["l1"]},
  {"say": "Two of these tests caught real bugs while we built them. One: an impossible date, the thirteenth month, threw a parsing error instead of our clear message."},
 ], label=LOCLAB, width=124),
term(SP, "Governance caught a mistake", "policy_caught", [
  {"say": "The other came from Chapter Twenty Seven's governance policy. I declared the new member plan tables as internal. But they contain member ids, and the policy's rules say a table with a sensitive column must be restricted. The build failed until they were. Governance as code catches the mistakes people make when they're busy.", "show": ["l1"]},
 ], label=LOCLAB, width=124),
term(SP, "Preparing each environment", "setup70", [
  {"say": "Each environment was prepared as code, by the identity that owns the tables: the new tables, one new pair of bronze columns, and read access to the secret for the pipeline's identity. In QA, one statement failed: permission denied on the bronze table.", "show": ["l1"]},
 ], label=RECLAB, width=124),
term(SP, "Drift, found and fixed", "qa_owners", [
  {"say": "Why? In QA, six tables were owned by the CI identity, not by the platform. They had been created by QA's very first automatic run in Chapter Twenty Eight. The policy says the platform owns every table; this was drift nobody had noticed. Fixed by transferring ownership, as the current owner, and the setup then passed.", "show": ["l1"]},
 ], label=SQLLAB.replace("claims_dev", "claims_qa"), width=110),
term(SP, "2.0.0 through CI: dev, then QA", "ci1", [
  {"say": "Version two point zero point zero, pushed to GitHub: built and tested, deployed to dev with all seven deployment checks, then to QA. The CI pipeline from Chapter Twenty Eight, unchanged, now pointed at the capstone's code.", "show": ["l1"]},
 ], label=GHLAB, width=118),
]
