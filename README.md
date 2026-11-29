# Kingston Premier Football League (KPFL)

The Kingston Premier Football League (KPFL) requires a group of three to five members to create an object-oriented solution to manage their football competition. The KPFL consists of football teams, players, coaches, match officials, stadiums, fixtures, ticket sales, merchandise, and match-day operations.

This repository holds the group's six-week object-oriented programming project.

## Group members

| Member | Role |
| --- | --- |
| Brandon Bell | Project and integration lead |
| Theo-Jean Forester | To be assigned |
| Landan Williams | To be assigned |
| Lamar Martin| Fixtures and Stadium Leads  |

## Repository layout

| Folder | Purpose |
| --- | --- |
| `src/model` | Domain classes such as `Person`, `FootballTeam`, `Fixture` and `Product` |
| `src/exception` | Custom exceptions for the business rules |
| `src/service` | League and shop logic that enforces the business rules |
| `src/storage` | Saving and loading data from files |
| `src/ui` | The console menu |
| `test` | Unit tests |
| `data/sample` | Sample data files used for demonstrations and tests |
| `docs` | Design documents, the UML diagram and the contribution log |

## Working agreements

- Each member commits under their own name.
- One branch per feature, merged by pull request after another member reviews it.
- Each member updates their own entry in `docs/contribution-log.md` every week.
- The repository is tagged at each weekly checkpoint (`week1` to `week5`).

## Documents

- `docs/week1/KPFL_Week_1_Requirements_and_Design.pdf`: the Week 1 requirements and design document (requirements, actors and rules, use cases, design decisions, persistence, test plan, UML diagram and console menu).
- `docs/kpfl-uml-week1.drawio`: Week 1 UML class diagram (open it at app.diagrams.net).
- `docs/kpfl-uml-week5.drawio`: updated UML matching the final code (two pages).
- `docs/contribution-log.md`: weekly record of what each member did.
- `docs/week5/Week5_Test_Report.md`: test results, defects found and fixed in Week 5.
- `docs/week5/User_Guide.md`: how to build, run and use the program.
- `docs/week5/Technical_Report.md`: architecture, OOP features, rules, limitations.
- `docs/week5/Demonstration_Script.md`: the 10 to 15 minute demonstration plan.
- `docs/week5/Week5_Change_Log.md`: every change, fix and addition made in the Week 5 refinement pass.

## How to compile and run

Requires a JDK, Java 17 or later (check with `java -version` and `javac -version`). Run every command from the repository root, the folder that contains `src`, `test` and `data`. Do not run from inside `src` or `src/ui`.

**Compile**

Windows (PowerShell):

```
mkdir out -Force
javac -d out (Get-ChildItem -Recurse src -Filter *.java).FullName
```

Mac or Linux:

```
mkdir -p out
javac -d out $(find src -name '*.java')
```

**Run the program**

```
java -cp out ui.Main
```

Every question in the menus repeats until the answer is valid (wrong IDs, text instead of numbers, impossible dates, values the rules refuse), and typing `cancel` at any question returns to the menu. Menu option 5 saves the data to `data/saved/` and exits. The next run loads the saved data. The `data/saved/` folder is ignored by Git.

**Run the tests**

The tests are plain Java programs in `test/` (no JUnit). Each prints `Passed: N Failed: 0`.

```
javac -d out -cp out test/ModelTest.java
java -cp out ModelTest
```

Repeat for `FixtureTest`, `LeagueTest`, `TicketTest`, `ShopTest`, `RandomAccessTest`, `StorageTest`, `Week5Test` and `MenuInputTest`.

To compile and run all nine suites in one go, use `./run-tests.sh` (Mac/Linux) or `./run-tests.ps1` (PowerShell) from the repository root.

**VS Code:** Code Runner compiles only the open file and fails with "package does not exist". Use the terminal commands above.
