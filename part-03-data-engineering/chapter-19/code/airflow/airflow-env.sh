# Source this file to use the course's local Airflow (Apache Airflow 3.3.2 in a Python 3.12 virtual environment).
#   source airflow-env.sh; airflow standalone
export AIRFLOW_HOME="${AIRFLOW_HOME:-$HOME/airflow-course}"
export AIRFLOW__CORE__DAGS_FOLDER="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/dags"
export AIRFLOW__CORE__LOAD_EXAMPLES=False
export AIRFLOW__CORE__EXECUTOR=LocalExecutor
export AIRFLOW__CORE__SIMPLE_AUTH_MANAGER_ALL_ADMINS=True      # local learning only: no login. Never in production.
export AIRFLOW__SCHEDULER__MIN_FILE_PROCESS_INTERVAL=10
export CLAIMS_JOBS_HOME="${CLAIMS_JOBS_HOME:-$(cd "$(dirname "${BASH_SOURCE[0]}")/../claims-jobs" && pwd)}"
export PATH="$HOME/airflow-env/.venv/bin:$PATH"
