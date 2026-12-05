# Chapter 28: infrastructure as code for one environment's Unity Catalog containers.
# Run with OpenTofu, the open-source fork of Terraform (same language; Terraform itself can't be downloaded from this
# course's network). Usage (from infra/tofu): tofu init; tofu plan -var env=qa; tofu apply -var env=qa
# Grants are not here: they come from the governance policy (Chapter 27), so there is one source for each concern.

terraform {
  required_version = ">= 1.6"
  required_providers {
    databricks = { source = "databricks/databricks", version = "1.146.0" }
  }
  # Shared, locked state: a blob in our storage account, read and written with Entra ID (no storage keys)
  backend "azurerm" {
    storage_account_name = "stscalacourse1a4668"
    container_name       = "tfstate"
    use_azuread_auth     = true
  }
}

variable "env" {
  description = "Environment name: the catalog is claims_<env>"
  type        = string
  validation {
    condition     = contains(["dev", "qa", "prod"], var.env)
    error_message = "env must be dev, qa or prod."
  }
}

variable "host" {
  type    = string
  default = "https://adb-7405605496451992.12.azuredatabricks.net"
}

provider "databricks" {
  host = var.host # credentials come from the environment (ARM_CLIENT_ID / ARM_CLIENT_SECRET / ARM_TENANT_ID)
}

locals {
  catalog = "claims_${var.env}"
  schemas = {
    bronze = "Claim records exactly as received"
    silver = "Validated, deduplicated claims and members"
    gold   = "Aggregates for reporting"
    ops    = "Run logs, environment facts, scan results, artifacts and cluster logs"
  }
}

resource "databricks_catalog" "env" {
  name         = local.catalog
  storage_root = "abfss://lake@stscalacourse1a4668.dfs.core.windows.net/${local.catalog}"
  comment      = "Claims platform, ${var.env} environment (managed by OpenTofu: infra/tofu)"
  properties   = { environment = var.env, managed_by = "opentofu" }
}

resource "databricks_schema" "layer" {
  for_each     = local.schemas
  catalog_name = databricks_catalog.env.name
  name         = each.key
  comment      = each.value
}

resource "databricks_volume" "ops" {
  for_each     = toset(["artifacts", "logs"])
  catalog_name = databricks_catalog.env.name
  schema_name  = databricks_schema.layer["ops"].name
  name         = each.key
  volume_type  = "MANAGED"
  comment      = each.key == "artifacts" ? "Versioned JARs deployed by CI/CD" : "Cluster logs delivered by Databricks"
}

output "catalog" { value = databricks_catalog.env.name }
output "schemas" { value = sort([for s in databricks_schema.layer : s.name]) }
output "volumes" { value = sort([for v in databricks_volume.ops : "${v.schema_name}.${v.name}"]) }
