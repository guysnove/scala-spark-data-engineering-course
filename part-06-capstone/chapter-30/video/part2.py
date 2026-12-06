from common import *

SI = "Sources and ingestion"

SCENES = [
{"type": "table", "section": SI, "title": "Four kinds of input", "cols": ["Source", "Sent by", "Format", "In this platform"], "widths": [2.6, 2.6, 2.6, 4.6],
 "rows": [["CSV files", "clearinghouse", "comma-separated, header", "since Chapter 25"],
          ["compressed files", "clearinghouse", "CSV.gz (gzip)", "read directly; Spark decompresses"],
          ["JSON files", "provider portal", "one JSON object per line", "new: a second reader"],
          ["relational extract", "enrollment system", "Azure SQL table, over JDBC", "new: member plans, daily"],
          ["REST API, Kafka (optional)", "-", "-", "taught in Chapters 15 and 23; not used here"]],
 "steps": [
  {"say": "Four kinds of input. CSV files from the clearinghouse, as since Chapter Twenty Five; the same files compressed with gzip, which Spark reads directly; JSON files from a provider portal, one object per line; and a relational extract: member plans from an enrollment system, read over JDBC from the free Azure SQL database we created in Chapter Twenty Six.", "show": ["r1", "r2", "r3", "r4"]},
  {"say": "The prompt also lists two optional sources, a REST API and Kafka events. We built both in Chapters Fifteen and Twenty Three; the capstone doesn't use them, and we say so rather than pretend.", "show": ["r5"]},
 ]},
vs(SI, "Sources as configuration", {"s1": "c_sources"}, [
  {"say": "Each source is a line of configuration: a name, the system that sends it, a format, a folder, and a file name pattern whose first group is the claims day. Everything else, reading, tracking, validation and bronze, is generic.", "show": ["s1", "b1"]},
  {"say": "So adding a sender is adding one entry, and a test. Exercise A does exactly that.", "show": ["b2"]},
 ], {"b1": ("so_why", "why: one line per source"), "b2": ("so_all", "two senders")}),
vs(SI, "Every file: found, fingerprinted, checked", {"s1": "c_arrivals"}, [
  {"say": "Finding the day's files. We read each source's folder with Spark's binary file reader, which gives every file's path, size, time and bytes. Notice the comment: the first version used a lower level file API, and failed in the cloud. We'll see why.", "show": ["s1", "b1", "b2"]},
  {"say": "The fingerprint is a SHA two fifty six hash of the bytes, computed by Spark next to the data. Two files with the same bytes have the same fingerprint, whatever their names.", "show": ["b3"]},
 ], {"b1": ("ft_why", "why Spark's reader"), "b2": ("ft_spark", "binaryFile"), "b3": ("ft_hash", "SHA-256 fingerprint")}),
vs(SI, "Validating a file before reading its rows", {"s1": "c_validate"}, [
  {"say": "Validation, before a single row is loaded. A compressed file is decompressed and read to the very end: a file cut off during transfer fails here, instead of half loading.", "show": ["s1", "b1"]},
  {"say": "And the first line must match the contract: for CSV, the exact header; for JSON, the contract's field names. A sender who changes the format is stopped at the door.", "show": ["b2"]},
 ], {"b1": ("fv_gz", "read to the end"), "b2": ("fv_header", "the contract")}),
vs(SI, "Decide: load, duplicate, or reject", {"s1": "c_decide"}, [
  {"say": "Then the decision for each file. The rule: the same bytes under another name is a duplicate. But the same file name again is a re run of that file, and is loaded again, so a retry or a repair always works.", "show": ["s1", "b1", "b2"]},
  {"say": "And if two copies arrive in the same batch, the second is the duplicate. A small detail, the kind tests find.", "show": ["b3"]},
 ], {"b1": ("fd_rule", "the rule"), "b2": ("fd_dup", "same bytes, other name"), "b3": ("fd_batch", "two copies at once")}),
vs(SI, "Ingest: bronze, and a record of every file", {"s1": "c_ingest"}, [
  {"say": "The ingest step puts it together: find the files, decide, then read the loaded ones with their source's reader, and write bronze, replacing the whole day, so the step is idempotent.", "show": ["s1", "b1", "b2", "b3"]},
  {"say": "Every decision is recorded in a file log table: name, fingerprint, status, reason and rows. And a rejected file fails the run, on purpose, so a person looks at it.", "show": ["b4"]},
 ], {"b1": ("in_files", "find + fingerprint"), "b2": ("in_decide", "decide"), "b3": ("in_bronze", "bronze, by day"), "b4": ("in_fail", "rejected: fail loudly")}),
]
