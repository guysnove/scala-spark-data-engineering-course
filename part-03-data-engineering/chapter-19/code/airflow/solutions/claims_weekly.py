"""Independent A: data-aware scheduling with Assets (Airflow 3). The weekly summary runs when the daily report has been
updated, not at a fixed time. Put this file in dags/, and add outlets=[REPORTS] to the daily DAG's report task."""
from datetime import datetime

from airflow.sdk import DAG, Asset
from airflow.providers.standard.operators.bash import BashOperator

REPORTS = Asset("file:///claims-jobs/reports/")       # an asset is just a name for a piece of data

with DAG(dag_id="claims_weekly", schedule=[REPORTS], start_date=datetime(2026, 11, 2), catchup=False, tags=["course", "chapter-19"]) as dag:
    BashOperator(task_id="weekly_summary", bash_command="cat $CLAIMS_JOBS_HOME/reports/*.csv | grep -v load_date | wc -l")
