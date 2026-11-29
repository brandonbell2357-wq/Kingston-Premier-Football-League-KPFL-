# KPFL Project: Contribution Log

Group members: Brandon Bell, Theo-Jean Forester, Landan Williams, Lamar Martin, Roshaun Irving
Repository: https://github.com/brandonbell2357-wq/Kingston-Premier-Football-League-KPFL-
Where this file lives: `docs/contribution-log.md`

**How to use this log**

- Each member writes their own row or entry before the weekly demonstration. Do not write for someone else.
- Commit this file every week so the repository history shows the dates.
- Tag the repository at each checkpoint (`week1`, `week2`, `week3`, `week4`, `week5`).
- Record all AI-assisted work and outside sources, as the course policy requires.

---

## Week 1: Requirements and system design

**Dates worked:** TBD
**Checkpoint deliverable:** requirements, use cases, UML class diagram, interface sketch, storage design, test plan

### Group summary

- Drafted the Week 1 design documents with these sections: project overview and plan, requirements, actors and business rules, eight use cases, UML class diagram (three views), design justification, interface design, persistence and validation strategy, and a 47-case initial test plan.
- Chose a Java console application with sequential text files for league data and random access files for products and tickets.
- Proposed rules D1 to D4 and eight questions for the lecturer (see the open questions in the Week 1 design document).

### Per-member entries

| Member | Role | What I did | Hours | Evidence (commits, pull requests, files) |
| --- | --- | --- | --- | --- |
| Brandon Bell | Project and integration lead | Set up the repository folders, reviewed the requirements document, Created the UML class diagram and contributed to finding requirements| 3.5| [Week 1 requirements PDF](week1/KPFL_Week_1_Requirements_and_Design.pdf) |
| Theo-Jean Forester | TBD (roles not yet assigned) | | | |
| Landan Williams | TBD (roles not yet assigned) | | | |
| Lamar Martin| Fixtures & Stadiums Lead |Audited the 28-case initial test plan matrix across normal, boundary and invalid scenarios. Verified all 13 OOP relationship justifications (inheritance, aggregation, composition, association) against domain model requirements. | 3 |  [Week 1 requirements PDF](week1/KPFL_Week_1_Requirements_and_Design.pdf) |

### Decisions made

- Tickets belong to the fixture, not the stadium, because capacity is counted per fixture.
- Shop prices treated as GCT-inclusive (tax is 15/115 of the total), pending the lecturer's answer.
- Standings are rebuilt from completed fixtures rather than stored.

### Problems and how they were solved

- TBD

### Plan for next week

| Member | Task |
| --- | --- |
| Brandon Bell | |
| Theo-Jean Forester | |
| Landan Williams | |
| Lamar Martin| Implementation of staduim, footballteam entity in java|

### AI assistance and sources

- The first draft of the Week 1 design document was produced with Claude (Anthropic). The group reviewed it, and every member must be able to explain the design and the parts credited to them.
- Members: add what you changed or rewrote, and any other sources used.

---

## Week 2: Core implementation

**Dates worked:** Oct 29 - Current
**Checkpoint deliverable:** Person hierarchy, teams, personnel, stadiums, first unit tests, console prototype

### Per-member entries

| Member | What I did | Hours | Evidence |
| --- | --- | --- | --- |
| Brandon Bell |Created person class and its derived classes. Reviewed exceptions and fixing errors within the menu class.| 4| [Person refactor](https://github.com/brandonbell2357-wq/Kingston-Premier-Football-League-KPFL-/commit/fc2a358), [MatchOfficial update](https://github.com/brandonbell2357-wq/Kingston-Premier-Football-League-KPFL-/commit/9f9adfb), [Menu](https://github.com/brandonbell2357-wq/Kingston-Premier-Football-League-KPFL-/commit/95b8c33), [PR #8](https://github.com/brandonbell2357-wq/Kingston-Premier-Football-League-KPFL-/pull/8), [PR #11](https://github.com/brandonbell2357-wq/Kingston-Premier-Football-League-KPFL-/pull/11) |
| Theo-Jean Forester | | | |
| Landan Williams | Creation Of custom exception classes and Implementing then on existing classes | 4| |
| Lamar Martin | Developed the Stadium and FootballTeam domain entity classes (field encapsulation and input validation) with AI assistance: Gemini drafted the code, and I checked, changed and tested it. The files were uploaded to the repository by Brandon Bell. Following an AI-assisted code review with (Claude), made and committed 4 fixes on branch fix/review-issues and raised issue #9 for the remaining cleanup, assigned to the authors. | 4.1 + (2) | src/model/Stadium.java, src/model/FootballTeam.java (uploaded by Brandon Bell),[pull request #10](https://github.com/brandonbell2357-wq/Kingston-Premier-Football-League-KPFL-/pull/10), [issue #9](https://github.com/brandonbell2357-wq/Kingston-Premier-Football-League-KPFL-/issues/9) |

### Decisions made
- Encapsulated `FootballTeam` status initialization to default to 'Pending' upon creation.
- Defined `Stadium` capacity and ticket price validation in model constructors to prevent invalid values before service execution.
- `Menu` is the only console menu; `Main` just starts it.
- A team's squad size must be at least 1.
- A person's ID can be set after creation through `setId()`, with the same blank/null validation as the constructor.
- Style fixes in other members' code are raised as an issue for the author instead of being changed directly.

### Problems and how they were solved
Problem 0: Preventing empty or invalid string inputs for registration numbers and stadium names.
Solution: Added trim and null/blank checks in class constructors throwing \`IllegalArgumentException\`.

Problem 1: Two different console menus. Main.java had its own menu (options 1–5, exit on 5), while Menu.java had a different, more complete menu (options 1–4, exit on 0, with submenus) that was never called. 
Solution: Rewrote Main.java so it only prints the title banner and calls new Menu().run(). Menu is now the single console menu. The demo Stadium/FootballTeam creation in Main was removed.

Problem 2: Program crashed when input ended. When the input stream ended (Ctrl+D / Ctrl+Z, or piped input ran out), scanner.nextLine() threw NoSuchElementException and the program stopped with an error. 
Solution: In Menu.readInt(), check scanner.hasNextLine() before reading. If there is no more input, return 0, which means "Back" in a submenu and "Save and Exit" in the main menu, so the program closes cleanly.

Problem 3: Default constructors created people with an ID that could never change. Person() sets the ID to "000", and id was declared final, so an object made with a default constructor (for example new Player()) could never get a real ID. Two default players on the same team clashed with "A player with ID 000 is already on this team". 
Solution: Removed final from Person.id and added a setId() setter that rejects null or blank IDs, matching the validation in the constructor. Also corrected the comments in Spectator and LeagueCommissioner, which wrongly said the default constructor uses "empty text" (it actually sets ID "000" and name/gender "N/A").

Problem 4: A team could be created with a squad size of 0. FootballTeam.setSquadSize() only rejected negative numbers, so a team with squad size 0 was accepted, and then every addPlayer() call failed with "The squad is full (maximum 0 players)". 
Solution: Changed the check in setSquadSize() to squadSize < 1, with the message "Squad size must be at least 1".

### Remaining issues
Remaining cleanup raised as issue #9 (not fixed yet): a personal VS Code workspace file committed in src/exception, a split package line in UnderageException.java, a stray /// line in FootballTeam.java, and wrong indentation in Coach.java. Assigned to Brandon Bell and Landan Williams, with step-by-step instructions in the issue.


### Plan for next week

| Member | Task |
| --- | --- |
| Brandon Bell | |
| Theo-Jean Forester | |
| Landan Williams |  |
| Lamar Martin | Implement the Fixture class and match result recording (points for win/draw/loss), add any fixture-related exceptions, and collaborate on standings logic |

### AI assistance and sources
Used Gemini Notebook to draft the code for Stadium.java and FootballTeam.java, including the input validation logic. Lamar Martin checked changed and tested the code; it was uploaded to the repository by Brandon Bell.

Used Claude (Anthropic) to review and compile the Week 2 code to explain a few of the issues found. Claude explained and how to fix; Lamar Martin made every edit, opened the pull request and raised issue #9.

---

## Week 3: League operations

**Dates worked:** TBD
**Checkpoint deliverable:** fixtures, officials, results, standings, custom exceptions

### Per-member entries

| Member | What I did | Hours | Evidence |
| --- | --- | --- | --- |
| Brandon Bell | Created the three Week 3 business-rule exceptions (`TeamNotEligibleException`, `SchedulingConflictException`, `FixtureStateException`). Merged the fixtures work with `main`, added `FootballLeague` (lists of teams, stadiums, officials and fixtures; BR2 team clash and stadium clash checks; result recording and standings), connected the team, squad, stadium, official, fixture, result and standings menu options so each exception shows a clear message, added sample data for demonstrations, and wrote `LeagueTest` (60 checks). Reviewed, compiled and ran all three test files (171 checks). | 3 | [exceptions commit](https://github.com/brandonbell2357-wq/Kingston-Premier-Football-League-KPFL-/commit/5b13c3f), [pull request #12](https://github.com/brandonbell2357-wq/Kingston-Premier-Football-League-KPFL-/pull/12), [FootballLeague, menu and tests](https://github.com/brandonbell2357-wq/Kingston-Premier-Football-League-KPFL-/commit/0746444), [pull request #16](https://github.com/brandonbell2357-wq/Kingston-Premier-Football-League-KPFL-/pull/16), `src/model/FootballLeague.java`, `test/LeagueTest.java` |
| Theo-Jean Forester | | | |
| Landan Williams |Create the StandingsService(), MatchResult() & standingsEntry() classes| 3 | |
| Lamar | | | |

### Decisions made

- `FootballLeague` holds the lists and enforces rules that need more than one fixture (BR2 and stadium clashes); `Fixture` enforces BR1, BR3 and BR8 itself (Brandon).
- Only an identical date and time counts as a clash; the same day at another time is allowed, as in the test plan (Brandon).
- Standings are rebuilt from completed fixtures and are not stored (Brandon).
- Sample data includes a pending and a suspended team so BR1 can be demonstrated from the menu (Brandon).

### Problems and how they were solved

- The fixtures branch was behind `main`, so merging it directly would have undone later changes. `main` was merged into it first, then the code was compiled and all tests were run (Brandon).
- Nothing held the lists of teams, fixtures and officials, so BR2 could not be checked. `FootballLeague` was added to do this (Brandon).

### Plan for next week

| Member | Task |
| --- | --- |
| Brandon Bell | Search facilities and reports (`ReportService`) and their menu options |
| Theo-Jean Forester | |
| Landan Williams | |
| Lamar | |

### AI assistance and sources

- Brandon Bell: `FootballLeague`, the menu hookup, the sample data and `LeagueTest` were drafted with Claude (Anthropic). I reviewed the code, merged `main` into the fixtures branch, compiled the whole project, ran the tests, made my own fixes and committed it, and I can explain how each rule is enforced. The three exceptions follow the pattern of the existing exception classes.

---

## Week 4: Match-day services and persistence

**Dates worked:** TBD
**Checkpoint deliverable:** tickets, shop, tax, receipts, saving and loading, search, three reports

### Per-member entries

| Member | What I did | Hours | Evidence |
| --- | --- | --- | --- |
| Brandon Bell | Added `ReportService` with search for teams, players, stadiums and fixtures and three reports (league standings, team directory, stadium report), and connected them to the Reports menu. Cleaned the service code (removed an unused field) and merged the work through pull request #16. | 3 | [ReportService](https://github.com/brandonbell2357-wq/Kingston-Premier-Football-League-KPFL-/commit/6a6d1f0), [service refactor](https://github.com/brandonbell2357-wq/Kingston-Premier-Football-League-KPFL-/commit/2c1ab4a), [menu search and reports](https://github.com/brandonbell2357-wq/Kingston-Premier-Football-League-KPFL-/commit/5c8d538), [pull request #16](https://github.com/brandonbell2357-wq/Kingston-Premier-Football-League-KPFL-/pull/16), `src/service/ReportService.java` |
| Theo-Jean Forester | | | |
| Landan Williams | | | |
| Lamar | | | |

### Decisions made

- Search and reports sit in a separate `ReportService` so the menu only asks for results and prints them (Brandon).
- Reports are built from the league's data rather than stored (Brandon).

### Problems and how they were solved

- A constructor change that skipped validation made 9 of the 68 `ModelTest` checks fail. The tests caught it, and the fix is to call the setters again so the rules apply (Brandon).

### Plan for next week

| Member | Task |
| --- | --- |
| Brandon Bell | Integrate all modules, update the UML to match the code, final testing and the demonstration |
| Theo-Jean Forester | |
| Landan Williams | |
| Lamar | |

### AI assistance and sources

- Brandon Bell: `ReportService` and the menu changes were drafted with an AI coding assistant (GitHub Copilot in VS Code). I reviewed the code, compiled and ran the project and the tests, and edited it before committing. I can explain how each search and report works.

---

## Week 5: Integration, testing and defense

**Dates worked:** November 26th & November 28th, 2026
**Checkpoint deliverable:** full system, test report, user guide, technical report, reflections, demonstration

### Per-member entries

Each member fills in their own row. Do not write for someone else.

| Member | What I did | Hours | Evidence |
| --- | --- | --- | --- |
| Brandon Bell | | | |
| Theo-Jean Forester | | | |
| Landan Williams | | | |
| Lamar | | | |
| Roshaun Irving | Worked on Week 5 integration, testing and refinement of the KPFL system with Claude (Anthropic). Reviewed the existing project and identified defects and areas needing improvement. Investigated the menu input-handling problem (one wrong answer ended a whole form and lost everything already typed) and proposed validation checks and retry loops to fix it. Drafted input-handling code and used Claude to review and correct it; the final `Menu.java` was produced with Claude and reviewed by me. The refined menu validates IDs, team registrations, stadium selections, dates and other inputs, and adds confirmation prompts, search handling and form validation. Worked on `test/Week5Test.java` (86 checks: sales-history persistence, jersey updates, ticket payments, update boundaries, and a complete match-day lifecycle with data reload) and the `run-tests` scripts. Ran the original test suite and verified 461 passing checks, then pulled the refinement changes and reran the updated suite: 596 checks passed with 0 failures. | 2 | `src/ui/Menu.java`, `src/model/FootballTeam.java`, `test/Week5Test.java`, `test/MenuInputTest.java`, `run-tests.sh`, `run-tests.ps1`, `docs/week5/Week5_Change_Log.md`, `docs/week5/Week5_Test_Report.md`, test run output, [commit or pull request link] |

### What Claude assisted with in Week 5

Claude (Anthropic) was used to draft the items below. Members reviewed, ran, changed and decided on them; what each member did is in their own row above and in the AI section at the end of this week. This list says what Claude was used for, not that Claude did all the work.

- **Review and fixes:** reviewed the integrated program against the 12 core requirements and the 8 business rules (BR1 to BR8), and drafted the fixes: the shop sales history saved in `sales.txt` (D1), `FootballTeam.changeJerseyNumber` (D2), the menu options to update a team, player, coach and stadium, and payment for ticket sales (`src/storage/LeagueFileStorage.java`, `src/model/Sale.java`, `src/model/SaleItem.java`, `src/model/StadiumShop.java`, `src/model/FootballTeam.java`, `src/model/FootballLeague.java`).
- **Menu input handling:** the final `src/ui/Menu.java`, in which every question repeats until the answer is valid, `cancel` returns to the menu, IDs must exist or be new, values are checked as typed, and forms say so when there is nothing to work with. Defects D3 to D9 and G3 are listed in `docs/week5/Week5_Change_Log.md`. A small model fix in `FootballTeam` makes player and coach IDs case-insensitive when adding and removing (D6).
- **Tests, scripts and documents:** `test/Week5Test.java`, `test/MenuInputTest.java`, `run-tests.sh`, `run-tests.ps1` and the files in `docs/week5/` (User Guide, Test Report, Technical Report, Change Log, Demonstration Script and the presentation slides) were drafted with Claude. The test totals (461, then 596) come from running the suites, not from Claude.
- **UML and README:** `docs/kpfl-uml-week5.drawio` (commit 1cdf1a9, pull request #22) and the compile, run and test instructions in `README.md` (commit d8a84d3, pull request #23). Both commits are authored as "Claude" and were merged by Brandon Bell.

### Decisions made

- Week 5 is integration, testing and refinement, so no new modules were added. The work was a full review of the program, the 12 core requirements and the 8 business rules, then fixes based on the review.
- Shop sales history is saved in a new sequential file `sales.txt`; an older save folder without it still loads (no sales yet).
- A player's jersey number is changed through `FootballTeam.changeJerseyNumber` so the unique-jersey rule cannot be bypassed.
- Ticket sales now take payment (BR7) and show subtotal, GCT, total and change like the shop.
- Every menu question repeats until the answer is valid, and typing `cancel` at any question returns to the menu (end of input does the same, so no loop can run forever).
- Values that the fixed-length files could not hold are refused when typed (product ID 10 characters, product and team names 30, size 10, spectator ID 15, fixture ID 12), because otherwise "Save Data & Exit" fails.
- Recording a result and removing a player or coach ask for y/n confirmation because they cannot be undone.
- Only an identical date and time is still treated as a clash (earlier group decision); the minimum player age stays 16. Both are to be confirmed with the lecturer.

### Problems and how they were solved

- **Menu input handling (D3 to D9, G3):** during testing, invalid answers during fixture creation could cause the entire form to fail, forcing users to re-enter everything already typed. Similar problems affected searches and other forms. Solution: input validation, retry loops, confirmation prompts and cancellation handling, so invalid answers are checked as they are entered and corrected without restarting the form. The menu numbers and options were kept unchanged. The individual changes are in `docs/week5/Week5_Change_Log.md`.
- **D1:** after a restart the shop report lost all sales, units sold and GCT collected, because only the product stock was saved. Found by making a sale, exiting, restarting and opening the report. Fixed with `sales.txt` and tested in `Week5Test`.
- **D2:** the jersey number could be changed to one already used in the team. Fixed with `changeJerseyNumber`.
- **Gaps:** the menus could not update a team, player, coach or stadium (FR1 to FR3) and ticket sales had no payment. Added menu options and payment.
- **Test proof:** to show the new test can fail, the sales-saving fix was removed on purpose: five checks failed and the test crashed on the missing sales, then the fix was restored and all checks passed again.
- Full details and the test evidence are in `docs/week5/Week5_Test_Report.md`.

### Plan for the demonstration

| Member | Task |
| --- | --- |
| Brandon Bell | |
| Theo-Jean Forester | |
| Landan Williams | |
| Lamar | |
| Roshaun Irving | |

### AI assistance and sources

Roshaun Irving: I used Claude (Anthropic) for the Week 5 menu refinement. I asked Claude to analyze the existing code and identify weaknesses and errors in the input-handling process. After reviewing the problems it found, I suggested introducing validation checks and retry loops so users do not lose previously entered information when they make a mistake, drafted code for the proposed improvements and asked Claude to review and correct it. The final `Menu.java`, the `FootballTeam` ID fix, `MenuInputTest`, the `run-tests` scripts and the updated documents were produced with Claude from my description of the problem and the output. I reviewed the changes, ran the test and used Claude to help review the test results and prepare this contribution log.

---

## Individual reflection notes

Each member keeps short notes here during the project and turns them into the final reflection.

| Member | Week | What I learned or found hard |
| --- | --- | --- |
| Brandon Bell | | |
| Theo-Jean Forester | | |
| Landan Williams | | |
| Lamar | | |
| Roshaun Irving | 5 | I learned the importance of input validation, regression testing and integration when developing a larger application. One challenge was identifying how invalid user input could interrupt forms and cause users to lose previously entered information. I also gained experience running automated tests, checking persistence after restarting the application and verifying that changes did not break existing functionality. |
