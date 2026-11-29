# KPFL: User Guide

## 1. What you need

A JDK, Java 17 or later (`java -version` and `javac -version`). Nothing else.

## 2. Start the program

Open a terminal in the repository root (the folder that contains `src`, `test` and `data`).

Mac or Linux:

```
mkdir -p out
javac -d out $(find src -name '*.java')
java -cp out ui.Main
```

Windows PowerShell:

```
mkdir out -Force
javac -d out (Get-ChildItem -Recurse src -Filter *.java).FullName
java -cp out ui.Main
```

The first time, there is no saved data, so the program starts with demonstration data: six teams (one pending, one suspended), two stadiums, three officials and a stocked shop. Menu option 5 saves everything to `data/saved/` and exits. The next start loads it. To go back to the demonstration data, delete the `data/saved` folder.

## 3. Using the menus

Type the number of an option and press Enter. Dates are `yyyy-mm-dd` and times are `hh:mm` (24-hour). Prices include 15% GCT.

**Typing answers.** Every question is checked as soon as you press Enter:

- A wrong answer (an ID that does not exist, text instead of a number, a date such as `2026-02-30`, a team that is not REGISTERED, an age under 16, a payment that is too low) prints the reason and **asks the same question again**. You are not sent back to the menu.
- Type `cancel` at any question to leave the form and return to the menu. Nothing is saved from a form you cancel (a new spectator registered earlier in the same ticket or shop form is kept).
- Questions that say *blank to keep* leave the current value when you press Enter on an empty line. Searches show everything when you leave the search blank.
- Yes/no questions accept `y`, `yes`, `n` or `no`.
- Lists are printed before each form so you can copy the IDs. If there is nothing to work with yet (no fixtures, no products, only one registered team), the form says so instead of asking questions.
- Product IDs and shop sizes are limited to 10 characters, product and team names to 30, fixture IDs to 12 and spectator IDs to 15, because the saved files use fixed-length records. The program tells you when a value is too long.
- Recording a result, and removing a player or coach, ask you to confirm first because they cannot be undone (a result can only be recorded once).

### Main menu

| Option | What it does |
| --- | --- |
| 1 Team & Squad Management | Teams, players, coaches |
| 2 Fixtures & Match Operations | Stadiums, officials, fixtures, results |
| 3 Ticketing & Stadium Shop | Tickets and the shop |
| 4 Management Reports | Five reports |
| 5 Save Data & Exit | Saves, then exits |

### 1 Team & Squad Management

1. Register New Team. New teams are PENDING.
2. Update / Approve / Suspend Team Status. Only REGISTERED teams can be in fixtures.
3. Search & Display Team Details (name, registration number or parish).
4. Search Players (name, ID or position).
5. Add Player / Coach to Squad. Players must be 16 or older, jersey 1 to 99 and unique in the team, and the squad cannot exceed its maximum.
6. Remove Player / Coach from Squad.
7. Update Team Details: name, parish, maximum squad size. Press Enter to keep a value.
8. Update Player / Coach Details: age, position, jersey, playing status; qualification and role.

### 2 Fixtures & Match Operations

1. Register Stadium (capacity, field condition, ticket price).
2. Register Match Official.
3. Create Fixture. Both teams must be REGISTERED, and a team cannot have two fixtures at the same date and time.
4. Assign Match Official to Fixture. An official cannot be in two fixtures at the same date and time, and must be available.
5. Record Match Result & Update Standings. Goals cannot be negative; a fixture can only be completed once. Win 3, draw 1, loss 0.
6. Search Stadiums. 7. Search Fixtures (team, date or status).
8. Update Stadium: field condition, capacity (not below tickets already sold), ticket price.
9. Set Match Official Availability.

### 3 Ticketing & Stadium Shop

1. Purchase Match Tickets: choose the fixture, the spectator (new IDs are registered on the spot), the category (General x1.0, Grandstand x1.5, VIP x2.5) and the quantity. The program shows subtotal, GCT and total, asks for payment, and prints the change. Tickets cannot exceed the stadium capacity.
2. Add / Update Shop Products & Stock: add merchandise or food and beverages, restock, change price.
3. Process Shop Transaction: add products one by one, see subtotal, GCT and total, enter payment, get a receipt. A payment below the total is refused and no stock is removed.

### 4 Management Reports

1. League standings. 2. Team and roster directory. 3. Stadiums, occupancy and schedule. 4. Fixtures, attendance and ticket revenue. 5. Shop sales and low stock.

## 4. How GCT is calculated

Prices already include GCT. GCT = total x 15 / 115 and subtotal = total - GCT. Example: total $2,645.00 gives GCT $345.00 and subtotal $2,300.00; paid $3,000.00 gives change $355.00.

## 5. Common messages

| Message starts with | What to do |
| --- | --- |
| "... cannot be placed in a fixture (status: PENDING)" | Approve the team first (1, 2) |
| "... already plays in F01 ..." / "... already assigned to ..." | Pick another date or time |
| "Cannot sell N tickets ... only M seats are left" | Reduce the quantity |
| "Payment of $x is less than the total" | Enter at least the total |
| "Fixture ... is already completed" | A result can only be recorded once |
| "No team / stadium / fixture / official with ID ..." | Type an ID from the list printed above the question, or `cancel` |
| "Enter a whole number" / "That is not a valid date" | Retype the answer in the format shown in the question |
| "A ... ID can have at most N characters" | Use a shorter ID or name (the saved files have fixed field sizes) |
| "Please answer y or n." | Type `y`, `yes`, `n` or `no` |
| "Cannot update ... jersey number ... is already taken" | Choose another number |

## 6. Saved files (`data/saved/`)

`league.txt`, `stadiums.txt`, `officials.txt`, `teams.txt`, `players.txt`, `coaches.txt`, `fixtures.txt`, `spectators.txt`, `sales.txt` (text files) and `products.dat`, `tickets.dat` (fixed-length random access files). Do not edit them by hand; a damaged file is reported when the program starts and the demonstration data is used instead. This folder is ignored by Git.
