# KPFL Week 5: Refinement Change Log

This file lists every change made in the Week 5 refinement pass: what was wrong, what was fixed, what was added, and which file it is in. All nine test suites were compiled and run after the changes: **596 checks, 0 failed** (461 existing + 135 new).

AI assistance: Claude (Anthropic) assisted with reviewing the existing menu implementation, identifying input-handling weaknesses, reviewing proposed code changes and providing feedback during refinement. The input-handling improvements were proposed and drafted by Roshaun Irving, who reviewed the feedback, made corrections and participated in implementing and testing the changes. See docs/contribution-log.md for the individual AI assistance disclosure.

## 1. Why this pass was needed

Running the console program with wrong input showed that one wrong answer ended the whole form. For example, in *Fixtures & Match Operations > Create Fixture* the program asked for the fixture ID, both team numbers, the stadium ID, the date and the time, and only then reported the first problem and returned to the menu. A team number such as 3232, a stadium ID such as 233, or an invalid date such as 25415-2525-255 was only discovered after all the questions had been answered. These invalid entries were only detected after the remaining questions had been answered, causing users to lose the information they had already entered. In another example, invalid fixture and official IDs also caused assignment failures.

## 2. Changes to the menu (`src/ui/Menu.java`, rewritten)

### 2.1 New input behaviour (applies to every form)

| Behaviour | Detail |
| --- | --- |
| Questions repeat until valid | Text instead of a number, a missing ID, an impossible date, a value the rules refuse: the reason is printed and the same question is asked again |
| Checked as typed | Each answer is checked immediately, using the model's own rules (age 16 for players, jersey 1 to 99, squad size 1 or more, price 0 or more, and so on), so the rules exist in one place |
| `cancel` | Typing `cancel` at any question leaves the form and returns to the menu; the end of the input does the same, so no loop can run forever |
| Existing IDs only | Teams, stadiums, fixtures, officials, products, players and coaches must exist; the question is repeated with a hint to use the list printed above it |
| New IDs must be new | Registering a team, stadium, official, fixture, product, player or coach with an ID that is already taken is refused when typed (case ignored) |
| Blank means keep | Update forms leave the value alone on a blank answer, and an invalid non-blank answer is asked again |
| Strict y/n | `y`, `yes`, `n`, `no`; anything else is asked again |
| Nothing to work with | Forms say so instead of asking questions that cannot be answered (no teams, fewer than two registered teams, no stadiums, no fixtures, no officials, no products) |

### 2.2 Form by form

| Menu option | What changed |
| --- | --- |
| 1.1 Register New Team | Registration number must be new; team name must not belong to another team; squad size must be 1 or more; every answer repeats until valid |
| 1.2 Update / Approve / Suspend | Team must exist; says so if there is no commissioner or no team |
| 1.3 Search & Display Team | A search with no result says so and asks again; a blank search lists every team |
| 1.4 Search Players | Same; says so if no player exists yet |
| 1.5 Add Player / Coach | Checks the squad is not full before asking anything; player ID and coach ID must be new on the team (case ignored); age is checked as typed (16 or over for players); jersey 1 to 99 and not used by a teammate |
| 1.6 Remove Player / Coach | Lists the squad, the ID must exist, asks for y/n confirmation, removes by the stored ID (so the case typed does not matter) |
| 1.7 Update Team Details | Name cannot clash with another team; squad size is checked on a copy so a refused value changes nothing |
| 1.8 Update Player / Coach | Lists the squad; age, jersey and other values are checked as typed; a jersey used by a teammate is refused |
| 2.1 Register Stadium | New ID; capacity 1 to 999,999; price 0 to 10,000,000 with at most 2 decimal places |
| 2.2 Register Official | New ID; age 0 to 120 |
| 2.3 Create Fixture | Needs two REGISTERED teams and a stadium; home and away teams must exist and be REGISTERED (BR1); a team cannot play itself; fixture ID is new and at most 12 characters; date and time repeat until valid; if BR2 reports a clash, only the date and time are asked again |
| 2.4 Assign Official | Only scheduled fixtures are accepted; if BR3 or availability refuses the official, another official can be chosen without starting again |
| 2.5 Record Result | Only scheduled fixtures; goals 0 or more (BR5); the score is shown and must be confirmed because a result can only be recorded once (BR8) |
| 2.6 / 2.7 Search | Failed search asks again; a blank search lists everything; says so when there is nothing to search |
| 2.8 Update Stadium | Capacity cannot fall below the tickets already sold; price checked as typed |
| 2.9 Official Availability | Strict y/n (was: anything but `y` meant "no") |
| 3.1 Purchase Tickets | Only fixtures that are not completed and not sold out are accepted; quantity must be 1 up to the seats left (BR4, BR5); new spectator age is checked as typed; payment below the total (BR7) is refused and asked again |
| 3.2 Add Merchandise / Food | New product ID (at most 10 characters); name and team at most 30; size at most 10; price above 0; stock 0 or more; strict y/n for beverage |
| 3.2 Restock / Change Price | Product must exist; quantity 1 or more; price above 0 |
| 3.3 Shop Transaction | Unknown product does not end the sale; quantity is asked until valid (or left blank to skip the item); payment below the total is refused and asked again; `cancel` abandons the sale with no stock removed |
| 5 Save Data & Exit | "Exit without saving?" now accepts `y`/`yes`/`n`/`no` only (was: anything but `y` meant "stay"); still exits cleanly when the input ends |

### 2.3 Unchanged on purpose

The menu numbers, texts and order are exactly as before, so the User Guide, demonstration script and UML still match. Reports are unchanged.

## 3. Defects and gaps fixed

| ID | Problem | Where fixed |
| --- | --- | --- |
| D3 | One wrong answer ended the whole form and lost the earlier answers | `Menu` (all forms) |
| D4 | Any answer other than `y` meant "no" (`yes` made an official unavailable, a food item not a beverage, and kept the user in the program at the exit question) | `Menu.askYesNo`, `confirmExitWithoutSaving` |
| D5 | Over-long product IDs and names, sizes, team names, spectator IDs and fixture IDs were accepted but could not be saved to the fixed-length files, so "Save Data & Exit" failed | `Menu` (limits taken from `RandomAccessRecords`) |
| D6 | Player and coach IDs were case-sensitive when adding and removing but not when finding, so `p1` and `P1` could both be added and removing `t01-p1` failed | `src/model/FootballTeam.java` |
| D7 | Exponent amounts such as `1E3` were accepted and displayed as `1E+3`; no upper limit on prices or capacity | `Menu.parseMoney`, `capacityCheck`, price checks |
| D8 | A result could be recorded from a typing slip and never changed | `Menu.recordResult` (confirmation) |
| D9 | Forms asked for IDs when there was nothing to choose; a bad spectator age ended a ticket sale after everything had been typed | `Menu` (guards, spectator age check) |
| G3 | A failed search returned to the menu; removing a squad member happened at once | `Menu` (retry, blank lists all, confirmation) |

## 3a. Model change (one file)

`FootballTeam.addPlayer`, `addCoach`, `removePlayer` and `removeCoach` now compare IDs ignoring case and trim the ID given to the two remove methods, matching `findPlayer`, `findCoach` and the league's lookups. Nothing else in `src/model`, `src/service`, `src/storage` or `src/exception` was changed.

## 4. Added files

| File | Purpose |
| --- | --- |
| `test/MenuInputTest.java` | 135 checks that type scripted answers into the real `Menu`: wrong answers refused and re-asked, `cancel`, end of input without a hang, limits that match the saved files (including a real save and reload), confirmations, empty-league messages, and the case-insensitive ID fix |
| `run-tests.sh`, `run-tests.ps1` | Compile everything, run all nine suites and print a total (the README already referred to them; they were missing from the repository copy). The `.sh` was run and gives 596 passed, 0 failed; the `.ps1` was not run in this environment |
| `docs/week5/Week5_Change_Log.md` | This file |

## 5. Documents updated

| File | Change |
| --- | --- |
| `README.md` | Nine suites, `MenuInputTest`, note on retry and `cancel` |
| `docs/week5/User_Guide.md` | New "Typing answers" section, new rows in the common messages table |
| `docs/week5/Technical_Report.md` | 596 checks in 9 suites, new rows in the Week 5 changes table, new "Input design" section |
| `docs/week5/Week5_Test_Report.md` | `MenuInputTest` row, total 596, new integration scenarios, defects D3 to D9 and G3, updated limits |
| `docs/week5/Demonstration_Script.md` | Test total 596 |
| `docs/week5/KPFL_Final_Presentation.pptx` | Test total on slides 2 and 9 (596, nine suites) |

## 6. Test results

| Suite | Checks | Result |
| --- | --- | --- |
| ModelTest | 68 | pass |
| FixtureTest | 43 | pass |
| LeagueTest | 60 | pass |
| TicketTest | 36 | pass |
| ShopTest | 62 | pass |
| RandomAccessTest | 46 | pass |
| StorageTest | 60 | pass |
| Week5Test | 86 | pass |
| MenuInputTest (new) | 135 | pass |
| **Total** | **596** | **0 failed** |

The exact scenario from the bug report (fixture `SW2`, team `3232`, stadium `233`, date `25415-2525-255`, then fixture `Alvin Brown` and official `Garnet WEilliams`) was also replayed through the real program: each wrong answer is explained and asked again, and the fixture is created and the official assigned once valid answers are typed.

## 7. Not done / still open

- `docs/kpfl-uml-week5.drawio` was not redrawn. It still needs the small additions listed in the test report, section 6. The menu changes add no new classes.
- The minimum player age (16) and the clash rule (identical date and time) are still group assumptions to confirm with the lecturer.
- Optional extension features from the brief (top scorers, cards, transfers, JavaFX, login, PDF/CSV export) were not added.
- The two IDE files `.classpath` and `.project` and the folders `bin/` and `out/` are build or editor files. Do not include `bin/` or `out/` in the submission (the brief says not to submit generated build folders).
