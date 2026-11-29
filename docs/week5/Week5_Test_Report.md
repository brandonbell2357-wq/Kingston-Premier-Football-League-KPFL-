# KPFL Week 5: Test Report

Checkpoint: integration, testing and defect correction.

## 1. Result

| Suite | What it covers | Checks | Result |
| --- | --- | --- | --- |
| `ModelTest` | Person hierarchy, teams, players, coaches, stadiums, validation | 68 | all pass |
| `FixtureTest` | Fixtures, officials, results, ticket capacity inside a fixture | 43 | all pass |
| `LeagueTest` | Rules that need the whole league (clashes, results, standings) | 60 | all pass |
| `TicketTest` | Ticket categories, prices, sales, capacity | 36 | all pass |
| `ShopTest` | Products, stock, GCT, payment, change, receipts | 62 | all pass |
| `RandomAccessTest` | Fixed-length product and ticket records (`products.dat`, `tickets.dat`) | 46 | all pass |
| `StorageTest` | Text-file save and reload, damaged files | 60 | all pass |
| `Week5Test` (new) | Sales-history persistence, jersey updates, ticket payment, update boundaries, one full match-day lifecycle with reload | 86 | all pass |
| `MenuInputTest` (new) | Scripted answers typed into the real console menu: wrong answers are refused and re-asked, `cancel`, end of input, limits that match the saved files, confirmations, empty-league messages | 135 | all pass |
| **Total** | | **596** | **0 failed** |

Run everything with `./run-tests.sh` (Mac/Linux) or `./run-tests.ps1` (Windows PowerShell) from the repository root. The manual run commands are in the README.

## 2. Test approach

Each check is one of three kinds, as the brief requires:

- **Normal:** typical valid use succeeds (a sale, a result, a save and reload).
- **Boundary:** values exactly on a limit: age 16 and 15, jersey 1, 99, 0 and 100, squad size equal to the number of players and one below, capacity 1 and 0, payment equal to the total and one cent short, selling the last seat and one more, ticket price 0.
- **Invalid:** data or actions that must be refused with the right custom exception and without changing anything (negative scores and quantities, pending or suspended teams, double-booked teams and officials, a second result for a fixture, a damaged data file).

The first seven suites were not changed in Week 5. `Week5Test` was added for the new and fixed behaviour, and `MenuInputTest` for the menu input handling. To prove it can fail, the sales-saving fix was removed on purpose: five checks failed and the test crashed on the missing sales, then the fix was restored and all checks passed again.

## 3. Business rule coverage

| Rule | Where it is tested |
| --- | --- |
| BR1 Unregistered or suspended team cannot be in a fixture | `ModelTest`, `FixtureTest`, `LeagueTest`, `Week5Test` (full lifecycle) |
| BR2 A team cannot play two fixtures at the same date and time | `LeagueTest`, `StorageTest`, `Week5Test` (also after reload) |
| BR3 An official cannot be in conflicting fixtures | `FixtureTest`, `LeagueTest`, `Week5Test` |
| BR4 Tickets cannot exceed capacity | `FixtureTest`, `TicketTest`, `RandomAccessTest`, `Week5Test` (sell-out boundary, also after reload) |
| BR5 Scores and quantities cannot be negative | `ModelTest`, `FixtureTest`, `LeagueTest`, `TicketTest`, `ShopTest`, `Week5Test` |
| BR6 Players must meet the minimum age (16) | `ModelTest`, `Week5Test` (update to 16 and 15) |
| BR7 Payment must cover the total | `ShopTest`, `Week5Test` (shop and ticket payment, one cent short) |
| BR8 A fixture needs a valid result to be completed, and only once | `LeagueTest`, `StorageTest`, `Week5Test` (also after reload) |

## 4. Integration run through the menus

The program was also driven through the console menus with prepared input (not only through the unit tests); `MenuInputTest` repeats these and the input-handling cases automatically. Everything below behaved as intended:

| Scenario | Outcome |
| --- | --- |
| Create a fixture with a pending team | Refused: "Cavalier SC cannot be placed in a fixture (status: PENDING)" |
| Create a second fixture for the same team, same date and time | Refused: "Harbour View FC already plays in F01 ..." |
| Assign the same official to two fixtures at the same date and time | Refused: "Daniel Brown is already assigned to F01 ..." |
| Record a result, then a second result for the same fixture | First accepted and standings updated; second refused (already completed) |
| Record a negative score | Refused |
| Sell tickets: 10 tickets, then 99,999, then -3, then for a completed fixture | First accepted; the other three refused with clear messages |
| Ticket payment too low | Refused, no ticket issued; totals shown first |
| Ticket sale with payment, change | Subtotal, GCT and total shown; change reported |
| Shop sale with payment too low, then enough | Refused with "short by"; then receipt printed |
| Update team name and squad size; squad size below the players on the team | Accepted; second refused |
| Update a player to age 15, to a jersey already used, to a valid jersey and status | First two refused; last accepted |
| Mark an official unavailable, then assign them | Refused |
| Save, restart, view reports | Standings, fixtures, tickets, stock **and shop sales** all still there |
| Create a fixture typing a team number that does not exist, a pending team, the same team twice, an unknown stadium, a nonsense date and a nonsense time | Each wrong answer is explained and asked again; the fixture is created once every answer is valid |
| Assign an official typing a fixture and an official that do not exist, then one with a clash | Unknown IDs asked again; the clash is reported and another official can be chosen |
| Type `cancel` in the middle of a form, or let the input end | Form ends, nothing is created, the menu keeps working; no loop hangs |

## 5. Defects found in Week 5 and how they were handled

| ID | Defect or gap | How it was found | Fix | Regression test |
| --- | --- | --- | --- | --- |
| D1 | **Shop sales history was not saved.** After a restart the shop report showed 0 sales, 0 units sold and $0.00 GCT while the stock levels had changed. Receipts and the sale numbering were lost. | Menu run: make a sale, exit, restart, open the shop report | New `sales.txt` file; `Sale.restore`, `StadiumShop.restoreSale`, a restoring `SaleItem` constructor; loading checks every line and rejects damaged data. Older save folders without `sales.txt` still load. | `Week5Test` sales persistence |
| D2 | **A player's jersey number could be changed to one already used in the team** through the setter, which broke the unique-jersey rule that `addPlayer` enforces. | Code review while adding the update option | `FootballTeam.changeJerseyNumber` checks uniqueness (and 1 to 99); the menu uses it | `Week5Test` jersey update |
| G1 | FR1, FR2 and FR3 ask to *update* teams, players, coaches and stadiums, but the menus only registered or removed them. | Requirement check against the brief | Menu options: update team details, update player or coach, update stadium, set official availability | `Week5Test` update boundaries |
| G2 | Ticket sales had no payment, tax or change, although the brief asks for subtotal, tax, total payment and change, and BR7 refuses insufficient payment. | Requirement check | `FootballLeague.sellTickets(..., amountPaid)` refuses short payment before issuing anything; the menu shows subtotal, GCT, total and change | `Week5Test` ticket payment |

### Defects and gaps found while improving the menus

| ID | Defect or gap | Fix | Regression test |
| --- | --- | --- | --- |
| D3 | **One wrong answer ended the whole form.** Create Fixture asked every question first and only then reported the first problem (for example a date typed as `25415-2525-255`), returning to the menu so everything typed was lost. Unknown IDs were also only discovered after the last question. | Every question is checked when it is typed and asked again; `cancel` leaves the form | `MenuInputTest` (create fixture, assign official, team, player, stadium, official, result, tickets, shop) |
| D4 | **Any answer other than `y` meant "no".** Typing `yes` for "Available for matches?" made the official unavailable, `yes` for "Is it a beverage?" saved a food item, and `yes` at "Exit anyway?" kept the user in the program. | Yes/no questions accept `y`, `yes`, `n`, `no` and ask again otherwise | `MenuInputTest` (availability, beverage, remove, result) |
| D5 | **Values that could not be saved were accepted.** A product ID over 10 characters, a name or team over 30, a size over 10, a spectator ID over 15 or a fixture ID that makes a ticket ID over 20 characters was accepted on screen, then "Save Data & Exit" failed and the only choice was to lose the session's changes. | Length limits taken from `RandomAccessRecords` are checked when the value is typed | `MenuInputTest` (product add, then save and reload) |
| D6 | **Player and coach IDs were compared with and without case.** `addPlayer`, `addCoach`, `removePlayer` and `removeCoach` were case-sensitive, `findPlayer` and `findCoach` were not, so `p1` and `P1` could both be added and removing `t01-p1` failed. | `FootballTeam` compares IDs ignoring case everywhere | `MenuInputTest` (model section), menu removal |
| D7 | Money and capacity had no sensible limits. `1E3` was accepted and printed as `1E+3`; absurd prices and capacities were allowed. | Amounts are normalised, prices are capped at 10,000,000 and capacity at 999,999 | `MenuInputTest` (stadium, product) |
| D8 | A result could be recorded from a typing slip and then never changed (BR8 allows one result). | The score is shown and must be confirmed with y/n | `MenuInputTest` (results) |
| D9 | Forms asked for IDs when there was nothing to choose (no fixtures, no products, one registered team) and a spectator's bad age ended a ticket sale after everything had been typed. | Clear "nothing to work with yet" messages; spectator age is checked when typed | `MenuInputTest` (empty league, tickets) |
| G3 | Searches ended with "No ... found" and returned to the menu; there was no way to list everything. Removing a player or coach happened at once. | A failed search asks again; a blank search lists everything; removal asks for confirmation | `MenuInputTest` (search, remove) |

## 6. Decisions and known limits

- **BR2 reading:** only an *identical* date and time counts as a clash (the group's earlier decision). A team can therefore play 15:00 and 15:30 on the same day. If the lecturer wants a minimum gap between matches, change `FootballLeague.scheduleFixture` and `Fixture.clashesWith`.
- **Minimum player age 16** is the group's reading of the "league's stated rule". Confirm with the lecturer.
- Currency is shown as `$` as in the earlier weeks.
- The menus are tested by the scripted runs in section 4 and automatically by `MenuInputTest`, which types answers into the real `Menu`. The screen layout itself is checked by eye.
- The Week 5 UML (`docs/kpfl-uml-week5.drawio`) was not redrawn. It needs these small additions: `FootballTeam.findPlayer`, `findCoach`, `changeJerseyNumber`; `Sale.restore`, `Sale.gctIncludedIn`; `StadiumShop.restoreSale`; `SaleItem` restoring constructor; `FootballLeague.sellTickets` with an amount paid; a new `sales.txt` in storage.
