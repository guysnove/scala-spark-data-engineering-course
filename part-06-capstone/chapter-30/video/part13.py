from common import *

SCENES = [
qz(1, "The same file was sent twice under two names. How did the platform know?", ["by the file name", "by the SHA-256 of its bytes", "by its size", "it didn't"], 1,
   "Fingerprints, not names.", "Question one. The clearinghouse sent the same file twice, under two names. How did the platform know?", "B: by the SHA two fifty six fingerprint of its bytes. The re-sent copy was marked duplicate and loaded nothing."),
qz(2, "Why does a file cut off in transfer fail before any row is loaded?", ["validation reads the whole file before loading", "Spark refuses gzip", "the monitor stops it", "bronze rejects it"], 0,
   "Check at the door.", "Question two. Why did the cut-off file fail before a single row was loaded?", "A: validation decompresses and reads the whole file first; the early end of the stream rejected it."),
qz(3, "Where is version 1 of an updated claim kept?", ["nowhere: it's overwritten", "in silver.claims", "in silver.claims_history", "in gold"], 2,
   "Never overwrite what was true.", "Question three. After claim C00000123 was updated to version nine, where is version one?", "C: in the history table. Silver holds only the latest version."),
qz(4, "How is a claim priced by plan when the member changed plan?", ["by the current plan", "by the first plan", "it's left out", "by the plan valid on the service date (SCD2, point in time)"], 3,
   "History has dates.", "Question four. A member changed plan on the seventh of November. Which plan prices their claims?", "D: the plan valid on each claim's service date, from the type two history."),
qz(5, "Run A's first failure: AZURE_QUOTA_EXCEEDED. What was it?", ["a code bug", "bad data", "a capacity limit: 4 cores, already used by QA's deployment", "a missing file"], 2,
   "Capacity is a constraint too.", "Question five. Run A first failed with quota exceeded. What was it?", "C: the subscription allows four cores in the region, and QA's deployment run was using them."),
qz(6, "Why did listing files work locally but fail on Databricks?", ["the Hadoop FileSystem API gets no Unity Catalog credentials; Spark's readers do", "the files were missing", "a firewall", "a typo"], 0,
   "Test in the real environment.", "Question six. Why did the first file listing work locally but fail in the cloud?", "A: on a Unity Catalog cluster, only Spark's readers receive storage credentials. Fixed with the binary file reader, in two point zero point one."),
qz(7, "How do we know the full reprocessing was correct?", ["the job succeeded", "someone looked", "it's idempotent", "it compared counts and totals before and after, and fails if they differ"], 3,
   "Prove it.", "Question seven. How do we know the full reprocessing was correct?", "D: the job measured every table's totals before and after, and would have failed on any difference."),
qz(8, "Which change made the biggest difference in the experiments?", ["broadcast join", "built-in expressions", "8 shuffle partitions instead of 200", "AQE skew join"], 2,
   "Measure before you tune.", "Question eight. In the performance experiments, which single change made the biggest difference?", "C: eight shuffle partitions instead of the default two hundred: nine point seven seconds down to two point one."),
]
