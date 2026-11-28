# Chapter 2 Workbook — Development Environment and Scala Fundamentals

Video: `Chapter_02_Development_Environment_and_Scala_Fundamentals.mp4` (chapter markers per section).
Code: `code/scala-basics` (one small program per topic), `code/payroll-calculator` (the project), `code/solutions`.

## Learning objectives
- Install VS Code, JDK 21, sbt and the Metals extension, and check each one.
- Use the terminal: `pwd`, `ls`, `cd`, `mkdir -p`; ↑, Tab, Ctrl+C.
- Create an sbt project from scratch and explain `build.sbt` and `project/build.properties`.
- Compile and run with `sbt compile`, `sbt run`, `sbt "runMain X"`, the sbt shell and `~compile`; experiment in `sbt console`.
- Use `val`/`var`, the basic types, strings, interpolation (`s`, `f`, `raw`), operators, type inference and `StdIn`.
- Read compile errors (where · what · the line) and stack traces (first line in your own code).

## Installation checklist (tick each when the check passes)
| Step | Install (one way per system) | Check |
|---|---|---|
| VS Code | code.visualstudio.com (Windows: tick "Add to PATH"; macOS: F1 → "Shell Command: Install 'code' command in PATH") | VS Code opens |
| JDK 21 | Windows `winget install EclipseAdoptium.Temurin.21.JDK` · macOS `brew install --cask temurin@21` · Ubuntu `sudo apt install openjdk-21-jdk` | `java -version` shows 21; `javac -version` |
| sbt | Windows: .msi from scala-sbt.org · macOS `brew install sbt` · Linux: sbt's apt repository, SDKMAN or `cs setup` | `sbt about` inside `scala-basics` shows sbt 1.13.1 and Scala 2.13.18 |
| Metals | VS Code → Extensions → "Scala (Metals)" by **scalameta** → Install | open `scala-basics`, click **Import build**; status bar shows the build |

Open a **new terminal** after every installation. If a tool can't be found, see "Troubleshooting".

## PowerShell equivalents
| bash / zsh | PowerShell |
|---|---|
| `mkdir -p a/b/c` | `mkdir a/b/c` (creates parents) or `New-Item -ItemType Directory a/b/c` |
| `find . -type f` | `Get-ChildItem -Recurse -File` |
| `cat file` | `cat file` or `type file` |
| `echo $JAVA_HOME` | `$env:JAVA_HOME` |
| `which java` | `where.exe java` or `Get-Command java` |

## Reference: types, operators, formats
| Type | Example | Watch out |
|---|---|---|
| Int | 42 | ±2,147,483,647; overflow wraps silently |
| Long | 3000000000L | use for counts, sizes, millisecond timestamps |
| Double | 21.7 | approximate: 0.1 + 0.2 ≠ 0.3 |
| BigDecimal | BigDecimal("41250.00") | exact; create from text; `setScale(2, RoundingMode.HALF_UP)` |
| Boolean | true | `&&`, `\|\|`, `!` |
| Char / String | 'B' / "text" | single vs double quotes |

`f` formats: `%d` whole number · `%5d` width 5 · `%.2f` two decimals · `%8.2f` width 8 · `%s` text · `%-10s` left-aligned · `%%` a percent sign.

## Real results from the course machine
| Run | Result |
|---|---|
| `sbt run` (hello-scala) | `Hello, Scala!` |
| `Types` | `Int.MaxValue + 1 = -2147483648`; `7 / 2 = 3`; `7 / 2.0 = 3.5` |
| `Arithmetic` | `1234.565` → half-up `1234.57`, half-even `1234.56` |
| `Inference` | `exact = 2.5` (a Double literal loses the trailing zero) |
| `Greeter` with "forty" | `NumberFormatException … at Greeter$.main(Greeter.scala:9)` |
| Payroll: Amara (18.50 · 46 · 32 · 31.40) | gross 906.50 · tax 133.30 · pension 45.33 · net 727.87 · total 767.27 |
| Payroll: Ben (12.60 · 22.5 · 0 · 0) | gross 283.50 · tax 8.70 · pension 14.18 · total 260.62 (meals shows `0` — fixed in guided 4) |
| Payroll: Chloe (15.00 · 40 · 12.5 · 12.80) | gross 600.00 · tax 72.00 · travel 5.63 · total 516.43 |

## Troubleshooting
| You see | Likely cause | Fix |
|---|---|---|
| `java`/`sbt`: command not found | terminal opened before installing; not on PATH | open a new terminal; reinstall with the PATH option; set PATH yourself (video: "If you need to set them yourself") |
| "No Java runtime present" | JDK missing or JAVA_HOME wrong | install JDK 21; set JAVA_HOME |
| Metals never offers Import build | opened the wrong folder | open the folder that contains build.sbt |
| "Build server not responding" | first import still downloading | wait; F1 → Metals: Restart build server |
| sbt "waiting for lock" | another sbt in the same project | close the other terminal or wait |
| £ shows as ? | console encoding | keep `-Dstdout.encoding=UTF-8` in build.sbt |
| sbt asks "Multiple main classes detected" | several programs in one project | `sbt "runMain Name"` |

## Glossary
JDK · JVM · PATH · JAVA_HOME · sbt · build.sbt · build.properties · Metals · Bloop · target/ · incremental compilation · sbt shell · REPL · val · var · type · overflow · interpolation · type inference · StdIn · compile error · exception · stack trace.
