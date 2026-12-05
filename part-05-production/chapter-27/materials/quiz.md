# Chapter 27 Quiz (answers at the end)

1. What does a new role identity get in Unity Catalog by default? (a) read access to its workspace's catalogs (b) nothing: access must be granted (c) read access to non-restricted tables (d) whatever the 'users' group has
2. Which is a quasi-identifier? (a) a member id (b) an email address (c) a date of birth (d) a phone number
3. Why a keyed HMAC rather than a plain SHA-256 of the member id? (a) HMAC is faster (b) 20,000 ids can be hashed and looked up by anyone; without the key HMAC can't (c) SHA-256 is broken (d) HMAC is reversible for the owner
4. Under HIPAA Safe Harbor, our member-level share with keyed pseudonyms is… (a) de-identified (b) pseudonymised, not de-identified: its codes derive from member ids (c) anonymous (d) public
5. The policy apply only grants. What finds a stale grant? (a) the unit tests (b) the scanner (c) a drift check comparing wanted and held grants (d) the audit logs
6. Why doesn't the members table have CHECK constraints? (a) bad practice (b) Unity Catalog doesn't support column masks together with CHECK constraints (c) constraints are slower (d) masks replace constraints
7. Where do our audit events go? (a) the data lake (b) a separate storage account, readable but not changeable by the platform team (c) cluster logs (d) system tables
8. An engineer inserts a negative amount in dev, bypassing the pipeline. What stops it? (a) quarantine (b) the CHECK constraint (c) the column mask (d) nothing

**Answers:** 1 b · 2 c · 3 b · 4 b · 5 c · 6 b · 7 b · 8 b
