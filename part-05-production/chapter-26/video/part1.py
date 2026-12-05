from common import *

SW = "Welcome"; SF = "Cloud fundamentals"; SC = "Costs first"

SCENES = [
{"type": "title", "section": SW, "title": "Chapter 26", "text": "Azure Databricks, ADLS Gen2, and Enterprise Cloud Data Platforms",
 "sub": "The Chapter 25 claims pipeline, deployed for real: an Azure subscription, a data lake on ADLS Gen2, Azure Databricks with Unity Catalog, a compiled Scala JAR run as a job in dev and prod, Delta tables, a SQL warehouse, and Azure SQL over JDBC. With the costs explained before anything is created.",
 "steps": [
  {"say": "Welcome to Chapter Twenty Six. Until now everything ran on one machine. In this chapter the claims pipeline from Chapter Twenty Five goes to the cloud, for real: a real Azure subscription, a data lake on Azure Data Lake Storage Gen2, Azure Databricks with Unity Catalog, and our compiled Scala JAR running as a Databricks job, in a development and a production environment. We query the results with a SQL warehouse, and publish them to Azure SQL over JDBC. Everything you'll see was actually created and run for this course, on a free Azure account with two hundred dollars of credit and a spending cap of one hundred. The data is synthetic, as always."},
 ]},
{"type": "bullets", "section": SW, "title": "By the end of this chapter, you can…", "numbered": True,
 "items": ["Explain subscriptions, resource groups and what each resource costs", "Create ADLS Gen2 storage and reach it with a managed identity, no keys",
           "Govern data with Unity Catalog: credentials, locations, catalogs", "Choose Databricks compute and a runtime, and match your build to it",
           "Package a Scala JAR and run it as a multi-task Databricks job", "Separate dev and prod with one JAR and different parameters",
           "Query Delta tables with a SQL warehouse; publish to Azure SQL over JDBC", "Measure cloud performance and estimate cost from real runs"],
 "steps": [
  {"say": "The plan. Cloud basics: subscriptions, resource groups, and what each resource costs. Then storage on A D L S Gen2, reached through a managed identity, with no keys anywhere.", "show": ["i1", "i2"]},
  {"say": "Unity Catalog for governance. Databricks compute and runtimes, and how to match your Scala build to the runtime.", "show": ["i3", "i4"]},
  {"say": "Packaging the pipeline as a JAR and running it as a job, in dev and prod, with the same JAR.", "show": ["i5", "i6"]},
  {"say": "And finally querying the Delta tables with a SQL warehouse, publishing to Azure SQL, and measuring performance and cost on real runs.", "show": ["i7", "i8"]},
 ]},
{"type": "flow", "section": SF, "title": "From your Azure account down to one table", "grid": [5, 1], "box_w": 270, "box_h": 150,
 "nodes": [{"id": "t", "label": "tenant", "sub": "Microsoft Entra ID: users, service principals", "pos": [0, 0], "color": "gray"},
           {"id": "s", "label": "subscription", "sub": "the billing boundary: $200 credit", "pos": [1, 0], "color": "orange"},
           {"id": "g", "label": "resource group", "sub": "rg-scala-spark-course", "pos": [2, 0], "color": "purple"},
           {"id": "r", "label": "resources", "sub": "storage, Databricks, SQL…", "pos": [3, 0], "color": "blue"},
           {"id": "d", "label": "data", "sub": "files, tables, rows", "pos": [4, 0], "color": "green"}],
 "edges": [["t", "s", ""], ["s", "g", ""], ["g", "r", ""], ["r", "d", ""]],
 "steps": [
  {"say": "First, how Azure is organised. At the top is the tenant: your organisation's directory, Microsoft Entra I D, where users and service principals live. Below it, subscriptions. A subscription is the billing boundary: ours is the free account, with two hundred dollars of credit for thirty days.", "show": ["t", "s", "e1"]},
  {"say": "Inside a subscription, resource groups: folders for resources that live and die together. Everything this course creates is in one group, r g scala spark course, so it can be reviewed, costed, and deleted in one go. And inside resources, finally, our data. Permissions can be granted at any of these levels, and they flow downwards; so the narrower the level, the safer.", "show": ["g", "r", "d", "e2", "e3", "e4"]},
 ]},
{"type": "cards", "section": SF, "title": "Cloud computing in one slide", "cols": 2,
 "cards": [{"head": "Rent, by the second", "body": "No servers to buy. A 4-core machine for 10 minutes costs 10 minutes. Idle machines still cost: switch them off.", "color": "blue"},
           {"head": "Storage and compute are separate", "body": "Data stays in the lake while clusters come and go. Pay for storage all the time, compute only while it runs.", "color": "green"},
           {"head": "Managed services", "body": "Databricks runs Spark for you; Azure SQL runs the database. You configure; they patch and operate.", "color": "orange"},
           {"head": "Shared responsibility", "body": "The provider secures the data centre and the service. Who may read your data is your configuration, and your responsibility.", "color": "purple"}],
 "steps": [
  {"say": "Cloud computing in one slide. You rent, by the second: a four core machine for ten minutes costs ten minutes. But an idle machine still costs, so you switch it off.", "show": ["c1"]},
  {"say": "Storage and compute are separate. The data stays in the lake while clusters come and go: you pay for storage all the time, and for compute only while it runs.", "show": ["c2"]},
  {"say": "Managed services: Databricks operates Spark, Azure SQL operates the database; you configure them. And shared responsibility: the provider secures the data centre and the service, but who may read your data is your configuration. We'll see a case study where that went badly wrong.", "show": ["c3", "c4"]},
 ]},
{"type": "table", "section": SC, "title": "What we create, and what it costs", "cols": ["Resource", "Billed", "Price (East US 2, list)", "Our use"], "widths": [3.0, 2.6, 3.6, 3.0],
 "rows": [["ADLS Gen2 storage (LRS)", "per GB stored + operations", "pennies for our < 1 GB", "always on"],
          ["Databricks workspace", "nothing by itself", "$0 while idle", "always on"],
          ["Job cluster: 1 × D4ds_v5", "VM + DBUs, per second", "VM $0.226/h + Jobs $0.30/DBU", "~15 min a run"],
          ["SQL warehouse, serverless 2X-Small", "4 DBU/h, per second", "$0.70/DBU → $2.80/h", "minutes, auto-stop 5 min"],
          ["Azure SQL Database (free offer)", "free monthly allowance", "$0; pauses when used up", "one small table"],
          ["NAT gateway (avoided)", "every hour, always", "$0.045/h + $0.045/GB", "removed: see next"]],
 "steps": [
  {"say": "The chapter's practical rule: explain costs before provisioning anything. Here's everything we create, with list prices for East US Two. Storage: pennies for our data. The Databricks workspace itself costs nothing while idle.", "show": ["r1", "r2"]},
  {"say": "The real money is compute. A job cluster of one D4ds v5 machine: the virtual machine at twenty two point six cents an hour, plus Databricks units for jobs compute at thirty cents each; about one per hour for a machine this size. So roughly fifty cents an hour, for about fifteen minutes a run.", "show": ["r3"]},
  {"say": "The serverless SQL warehouse: four D B Us an hour at seventy cents, two dollars eighty an hour, but billed per second and stopped automatically after five idle minutes. Azure SQL on the free offer: zero, and it pauses rather than bills when the monthly allowance is used up.", "show": ["r4", "r5"]},
  {"say": "And the last row is the lesson we learned the hard way.", "show": ["r6"]},
 ]},
{"type": "statement", "section": SC, "title": "A hidden, always-on cost (and how we found it)",
 "text": "Our first workspace came with a NAT gateway: about $0.045 an hour, every hour, whether anything ran or not. Roughly $33 a month: a third of our cap.",
 "sub": "Workspaces with 'no public IP' (secure cluster connectivity) on a managed network get a NAT gateway for outbound traffic. The setting can't be changed later, so we deleted the still-empty workspace and recreated it with enableNoPublicIp = false. Trade-off: cluster machines get public IPs while they run.",
 "steps": [
  {"say": "We read the new workspace's parameters after creating it, and found a NAT gateway: a network component billed about four and a half cents an hour, every hour, whether anything runs or not. That's about thirty three dollars a month, a third of our whole cap, for nothing.", "show": ["s"]},
  {"say": "It comes with workspaces in 'no public I P' mode on a managed network. That setting can't be changed after creation, so we deleted the still empty workspace and created it again with no public I P set to false. The trade off, stated plainly: cluster machines get public addresses while they run. In a company you would keep no public I P and accept the gateway, or bring your own network. For a course budget, we chose the cost.", "show": ["sub"]},
 ]},
]
