.settings |
"name:        \(.name)   (version \(.tags.version))",
"timeout:     \(.timeout_seconds) s",
"health:      \(.health.rules[0] | "\(.metric) \(.op) \(.value)")",
"parameters:  \(.parameters | map("\(.name), default \(.default)") | join("; "))",
"tasks:",
(.tasks[] | "  \(.task_key | . + " " * (9 - length))\(.spark_jar_task.main_class_name | . + " " * (21 - length))after: \([.depends_on[]?.task_key] | join(",") | if . == "" then "-   " else . end)  run_if: \(.run_if | . + " " * (12 - length))max_retries: \(.max_retries // 0)  min_retry_interval_millis: \(.min_retry_interval_millis // "-")")
