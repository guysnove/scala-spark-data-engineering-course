#!/bin/bash
# Create random local credentials for the demo database in local.env (git-ignored). In a company, these come from a
# secret store (Azure Key Vault, AWS Secrets Manager, Vault…) injected as environment variables by the scheduler.
cd "$(dirname "$0")/.." || exit 1
rnd() { head -c 24 /dev/urandom | base64 | tr -dc 'A-Za-z0-9' | head -c 16; }
printf 'export DB_USER=insurer_%s\nexport DB_PASSWORD=%s\n' "$(rnd | head -c 6)" "$(rnd)" > local.env
chmod 600 local.env
echo "wrote local.env (DB_USER, DB_PASSWORD). Load it with: source local.env"
