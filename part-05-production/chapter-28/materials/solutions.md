# Chapter 28 Solutions (all run on 6 December 2026)

## A
`solutions/check_spark_version.sh prod 95514407755333` prints:

    ok    Spark version used by run 95514407755333: 4.1.0 (build.sbt: 4.1.0)

Append the same logic to `ops/validate_deploy.sh` as an eighth check.

## B
`solutions/share_schema.tf` has the line to add. `tofu plan -var env=qa` then shows:

    # databricks_schema.layer["share"] will be created
    Plan: 1 to add, 0 to change, 0 to destroy.

It was not applied.

## C
`git log --oneline v1.2.0..HEAD -- part-05-production/chapter-28/code .github/workflows` lists two commits: 17bbd33 (1.3.0, Scala ops tools) and 746a80a (its revert).
