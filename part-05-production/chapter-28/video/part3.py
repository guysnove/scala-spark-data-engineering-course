from common import *

SB = "Build, test and publish"

SCENES = [
term(SB, "The tests CI runs on every change", "tests", [
  {"say": "Continuous integration starts with tests. These are the suites CI runs on every push and every pull request: the transformations and validation from Chapter Twenty Five, the replace helper added in this chapter, and the governance policy from Chapter Twenty Seven, with its pipeline role. Thirty nine tests. If one fails, nothing is deployed anywhere.", "show": ["l1"]},
 ], label=LOCLAB, width=110),
term(SB, "Dependencies: what the JAR is built against", "deps", [
  {"say": "Dependency management. Spark is provided: we compile against the exact version on the cluster, four point one point zero, and Databricks supplies it at runtime. ScalaTest is only for tests. Every version is pinned in build dot sbt, so a build today and a build next month use exactly the same libraries.", "show": ["l1"]},
 ], label=LOCLAB, width=110),
term(SB, "The artifact: a small, versioned JAR", "package", [
  {"say": "Packaging. The artifact is one JAR, named with its version, about a hundred and fifty kilobytes: sixty eight of our own classes, and no Spark inside. An artifact is built once, then the same file is deployed to every environment. Never rebuild for production: what you tested must be exactly what you release.", "show": ["l1"]},
 ], label=LOCLAB, width=110),
{"type": "flow", "section": SB, "title": "Where the JAR goes", "grid": [4, 1], "box_w": 300, "box_h": 150,
 "nodes": [{"id": "b", "label": "build job", "sub": "sbt package", "pos": [0, 0], "color": "blue"},
           {"id": "a", "label": "GitHub artifact", "sub": "claims-platform-jar", "pos": [1, 0], "color": "gray"},
           {"id": "v", "label": "UC volume", "sub": "/Volumes/claims_<env>/ops/artifacts", "pos": [2, 0], "color": "green"},
           {"id": "j", "label": "job", "sub": "runs that exact file", "pos": [3, 0], "color": "purple"}],
 "edges": [["b", "a", "upload"], ["a", "v", "deploy"], ["v", "j", ""]],
 "steps": [
  {"say": "Publishing the artifact. The build job uploads the JAR as a GitHub artifact. Each deploy job downloads that same file, and the bundle uploads it to the environment's Unity Catalog volume, where the job reads it. Built once, deployed three times, and in every environment the job records which version it runs.", "show": ["b", "a", "v", "j", "e1", "e2", "e3"]},
 ]},
]
