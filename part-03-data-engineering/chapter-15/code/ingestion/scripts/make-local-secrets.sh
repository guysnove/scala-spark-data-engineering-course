#!/bin/bash
# Creates local.env with random credentials for the local demo database and API. Never commit local.env (it's in .gitignore).
# In production these come from a secret store (e.g. Azure Key Vault, AWS Secrets Manager), injected as environment variables.
set -e
cd "$(dirname "$0")/.."
cat > local.env <<EOF
export DB_USER=ingest_app
export DB_PASSWORD=$(head -c 18 /dev/urandom | base64 | tr -d '/+=')
export API_TOKEN=$(head -c 24 /dev/urandom | base64 | tr -d '/+=')
EOF
chmod 600 local.env
echo "wrote local.env (DB_USER, DB_PASSWORD, API_TOKEN). Load it with: source local.env"
