package ui;

import exception.DataFileException;
import exception.DuplicateEntryException;
import exception.FixtureStateException;
import exception.InsufficientPaymentException;
import exception.InvalidDataException;
import exception.KPFLException;
import exception.NotFoundException;
import exception.SchedulingConflictException;
import exception.StadiumCapacityExceededException;
import exception.TeamNotEligibleException;
import model.Coach;
import model.FootballLeague;
import model.FootballTeam;
import model.Fixture;
import model.FoodItem;
import model.LeagueCommissioner;
import model.MatchOfficial;
import model.MatchResult;
import model.Merchandise;
import model.Player;
import model.Product;
import model.Sale;
import model.Spectator;
import model.Stadium;
import model.StadiumShop;
import model.TicketCategory;
import model.Ticket;
import service.ReportService;
import service.StandingsService;
import storage.LeagueFileStorage;
import storage.RandomAccessRecords;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Scanner;

/*
  Console menu for the KPFL system following the Console Menu Design
  in the Week 1 requirements document (section 8).

  Input handling (Week 5): every question is asked in a loop. A wrong answer (text instead of a number,
  an ID that does not exist, a date that is not a date, a value the business rules refuse) prints the reason and
  asks the same question again, so the user stays in the form instead of being sent back to the menu.
  Typing "cancel" at any question (or the end of the input) leaves the form and returns to the menu.
  Each form checks a value as soon as it is typed, using the same rules the model classes enforce.
  Business rules that depend on several answers together (BR2 team clash, BR3 official clash)
  are still enforced by the FootballLeague when the form is submitted.

  In every menu the last option goes back (or saves and exits on the main menu).
 */
public class Menu {

    // Limits that come from the fixed-length random access files (products.dat and tickets.dat).
    // A longer value would be accepted on screen but could not be saved, so the forms refuse it.
    private static final int MAX_PRODUCT_ID = RandomAccessRecords.ID_CHARS;
    private static final int MAX_PRODUCT_NAME = RandomAccessRecords.NAME_CHARS;
    private static final int MAX_TEAM_TEXT = RandomAccessRecords.TEAM_CHARS;
    private static final int MAX_SIZE_TEXT = RandomAccessRecords.SIZE_CHARS;
    private static final int MAX_SPECTATOR_ID = RandomAccessRecords.SPECTATOR_ID_CHARS;
    // A ticket ID is the fixture ID + "-T" + up to 6 digits and must fit in TICKET_ID_CHARS characters.
    private static final int MAX_FIXTURE_ID = RandomAccessRecords.TICKET_ID_CHARS - 8;
    private static final int MAX_CAPACITY = 999_999;
    private static final BigDecimal MAX_PRICE = new BigDecimal("10000000");
    private static final int NO_LIMIT = Integer.MAX_VALUE;

    private final Scanner scanner = new Scanner(System.in);
    private final FootballLeague league;
    private final ReportService reportService;
    private final LeagueFileStorage storage;   // null means saving is not available

    // Thrown when the user types "cancel" (or the input ends). perform() catches it and returns to the menu.
    private static final class CancelledException extends RuntimeException {
        private static final long serialVersionUID = 1L;

        CancelledException() {
            super("cancelled", null, false, false);
        }
    }

    // A rule check for one typed value. It throws a KPFLException with the reason when the value is refused.
    @FunctionalInterface
    private interface Check<T> {
        void check(T value) throws KPFLException;
    }

    // Looks something up by the text the user typed (an ID). It throws NotFoundException (or another KPFLException) if it cannot.
    @FunctionalInterface
    private interface Finder<T> {
        T find(String text) throws KPFLException;
    }

    public Menu(FootballLeague league) {
        this(league, null);
    }

    public Menu(FootballLeague league, LeagueFileStorage storage) {
        this.league = league;
        this.reportService = new ReportService(league);
        this.storage = storage;
    }

    // Runs the main menu until the user chooses Save Data & Exit.
    public void run() {
        boolean running = true;
        while (running) {
            printMainMenu();
            int choice = readInt("Enter option (1-5): ", 1, 5); //set the minimum input to 1 and the maximum input to 5, which are the options in the main menu
            switch (choice) {
                case 1 -> teamManagementMenu();
                case 2 -> fixturesAndMatchMenu();
                case 3 -> ticketingAndShopMenu();
                case 4 -> reportsMenu();
                case 5 -> {
                    // If saving fails, the user can choose to stay and try again instead of losing the data.
                    if (saveData() || confirmExitWithoutSaving()) {
                        System.out.println("Exiting KPFL Management System. Goodbye!");
                        running = false;
                    }
                }
            }
        }
    }

    // ---------- Main menu ----------

    private void printMainMenu() {
        System.out.println();
        System.out.println("-------------------------------------------------");
        System.out.println("                    MAIN MENU                    ");
        System.out.println("-------------------------------------------------");
        System.out.println("1. Team & Squad Management");
        System.out.println("2. Fixtures & Match Operations");
        System.out.println("3. Ticketing & Stadium Shop");
        System.out.println("4. Management Reports");
        System.out.println("5. Save Data & Exit");
        System.out.println("-------------------------------------------------");
    }

    // ---------- Submenus ----------

    private void teamManagementMenu() {
        boolean back = false;
        while (!back) {
            System.out.println();
            System.out.println("--- 1. Team & Squad Management ---");
            System.out.println("1. Register New Team");
            System.out.println("2. Update / Approve / Suspend Team Status");
            System.out.println("3. Search & Display Team Details");
            System.out.println("4. Search Players (by Name, ID, or Position)");
            System.out.println("5. Add Player / Coach to Squad");
            System.out.println("6. Remove Player / Coach from Squad");
            System.out.println("7. Update Team Details (name, parish, squad size)");
            System.out.println("8. Update Player / Coach Details");
            System.out.println("9. Return to Main Menu");
            int choice = readInt("Enter option (1-9): ", 1, 9);
            switch (choice) {
                case 1 -> perform(this::registerTeam);
                case 2 -> perform(this::changeTeamStatus);
                case 3 -> perform(this::searchTeams);
                case 4 -> perform(this::searchPlayers);
                case 5 -> perform(this::addToSquad);
                case 6 -> perform(this::removeFromSquad);
                case 7 -> perform(this::updateTeamDetails);
                case 8 -> perform(this::updateSquadMember);
                case 9 -> back = true;
            }
        }
    }

    private void fixturesAndMatchMenu() {
        boolean back = false;
        while (!back) {
            System.out.println();
            System.out.println("--- 2. Fixtures & Match Operations ---");
            System.out.println("1. Register Stadium");
            System.out.println("2. Register Match Official");
            System.out.println("3. Create Fixture");
            System.out.println("4. Assign Match Official to Fixture");
            System.out.println("5. Record Match Result & Update Standings");
            System.out.println("6. Search Stadiums (by Name, ID, or Location)");
            System.out.println("7. Search Fixtures (by Team, Date, or Status)");
            System.out.println("8. Update Stadium (condition, capacity, ticket price)");
            System.out.println("9. Set Match Official Availability");
            System.out.println("10. Return to Main Menu");
            int choice = readInt("Enter option (1-10): ", 1, 10);
            switch (choice) {
                case 1 -> perform(this::registerStadium);
                case 2 -> perform(this::registerOfficial);
                case 3 -> perform(this::createFixture);
                case 4 -> perform(this::assignOfficial);
                case 5 -> perform(this::recordResult);
                case 6 -> perform(this::searchStadiums);
                case 7 -> perform(this::searchFixtures);
                case 8 -> perform(this::updateStadium);
                case 9 -> perform(this::setOfficialAvailability);
                case 10 -> back = true;
            }
        }
    }

    private void ticketingAndShopMenu() {
        boolean back = false;
        while (!back) {
            System.out.println();
            System.out.println("--- 3. Ticketing & Stadium Shop ---");
            System.out.println("1. Purchase Match Tickets");
            System.out.println("2. Add / Update Shop Products & Stock");
            System.out.println("3. Process Shop Transaction (Subtotal, Tax, Payment, Change, Receipt)");
            System.out.println("4. Return to Main Menu");
            int choice = readInt("Enter option (1-4): ", 1, 4);
            switch (choice) {
                case 1 -> perform(this::purchaseTickets);
                case 2 -> shopProductsMenu();
                case 3 -> perform(this::processShopTransaction);
                case 4 -> back = true;
            }
        }
    }

    private void reportsMenu() {
        boolean back = false;
        while (!back) {
            System.out.println();
            System.out.println("--- 4. Management Reports ---");
            System.out.println("1. View League Standings Report");
            System.out.println("2. View Team & Roster Directory Report");
            System.out.println("3. View Stadiums, Occupancy & Schedule Report");
            System.out.println("4. View Fixtures, Attendance & Ticket Revenue Report");
            System.out.println("5. View Shop Sales & Low Stock Report");
            System.out.println("6. Return to Main Menu");
            int choice = readInt("Enter option (1-6): ", 1, 6);
            switch (choice) {
                case 1 -> showStandings();
                case 2 -> showTeamDirectoryReport();
                case 3 -> showStadiumReport();
                case 4 -> showReport(reportService.generateFixtureAttendanceReport());
                case 5 -> showReport(reportService.generateShopReport());
                case 6 -> back = true;
            }
        }
    }

    // Runs one form. "cancel" (or the end of the input) at any question comes back here and returns to the menu.
    private void perform(Runnable form) {
        System.out.println("(Type 'cancel' at any question to go back to the menu.)");
        try {
            form.run();
        } catch (CancelledException e) {
            System.out.println("Cancelled. Back to the menu.");
        }
    }

    // ---------- 1. Team & Squad Management ----------

    private void registerTeam() {
        String regNo = askNewId("Registration number (e.g. T07): ", "team", league::findTeam, NO_LIMIT);
        String name = askText("Team name: ", teamNameIsFree(null));
        String parish = askText("Parish: ");
        int squadSize = askInt("Maximum squad size (1 or more): ", v -> new FootballTeam().setSquadSize(v));
        try {
            league.registerTeam(new FootballTeam(regNo, name, parish, squadSize));
            System.out.println("Team registered with status PENDING. A commissioner must approve it before it can play.");
        } catch (KPFLException e) {
            System.out.println("Cannot register team: " + e.getMessage());
        }
    }

    private void changeTeamStatus() {
        if (!hasTeams()) {
            return;
        }
        listTeams();
        FootballTeam team = askExisting("Team registration number: ", league::findTeam);
        System.out.println(team.getName() + " is currently " + team.getStatus() + ".");
        LeagueCommissioner commissioner = league.getCommissioner();
        if (commissioner == null) {
            System.out.println("There is no league commissioner to approve or suspend teams.");
            return;
        }
        System.out.println("1. Approve (REGISTERED)   2. Suspend   3. Cancel");
        int choice = readInt("Enter option (1-3): ", 1, 3);
        if (choice == 3) {
            return;
        }
        try {
            if (choice == 1) {
                commissioner.approveTeam(team);
            } else {
                commissioner.suspendTeam(team);
            }
            System.out.println(team.getName() + " is now " + team.getStatus() + ".");
        } catch (KPFLException e) {
            System.out.println("Cannot change status: " + e.getMessage());
        }
    }

    private void searchTeams() {
        if (!hasTeams()) {
            return;
        }
        while (true) {
            String text = ask("Search by name, registration number or parish (blank shows all): ");
            try {
                List<FootballTeam> found = reportService.searchTeams(text);
                for (FootballTeam team : found) {
                    System.out.println();
                    System.out.println(team);
                    for (Player player : team.getPlayers()) {
                        System.out.println("   " + player.describe());
                    }
                    for (Coach coach : team.getCoaches()) {
                        System.out.println("   " + coach.describe());
                    }
                }
                return;
            } catch (KPFLException e) {
                System.out.println("  " + e.getMessage() + " Try again.");
            }
        }
    }

    private void searchPlayers() {
        int total = 0;
        for (FootballTeam team : league.getTeams()) {
            total += team.getPlayers().size();
        }
        if (total == 0) {
            System.out.println("No players have been added yet. Use option 5 to add players to a squad.");
            return;
        }
        while (true) {
            String text = ask("Search player by name, ID, or position (blank shows all): ");
            try {
                List<Player> found = reportService.searchPlayers(text);
                System.out.println();
                for (Player player : found) {
                    System.out.println("   " + player.describe());
                }
                return;
            } catch (KPFLException e) {
                System.out.println("  " + e.getMessage() + " Try again.");
            }
        }
    }

    private void addToSquad() {
        if (!hasTeams()) {
            return;
        }
        listTeams();
        FootballTeam team = askExisting("Team registration number: ", league::findTeam);
        System.out.println("1. Player   2. Coach   3. Cancel");
        int choice = readInt("Enter option (1-3): ", 1, 3);
        if (choice == 1) {
            addPlayerTo(team);
        } else if (choice == 2) {
            addCoachTo(team);
        }
    }

    private void addPlayerTo(FootballTeam team) {
        if (team.getPlayers().size() >= team.getSquadSize()) {
            System.out.println(team.getName() + "'s squad is full (" + team.getSquadSize()
                    + " of " + team.getSquadSize() + "). Raise the maximum squad size (option 7) or remove a player first.");
            return;
        }
        String id = askNewId("Player ID (e.g. P101): ", "player", team::findPlayer, NO_LIMIT);
        String name = askText("Name: ");
        int age = askInt("Age (" + Player.MIN_AGE + " or over): ", v -> new Player().setAge(v));
        String gender = askText("Gender: ");
        String position = askText("Position (e.g. Forward): ");
        int jersey = askInt("Jersey number (1-99): ", jerseyCheck(team, null));
        String status = askText("Playing status (e.g. Active): ");
        try {
            team.addPlayer(new Player(id, name, age, gender, position, jersey, status));
            System.out.println("Player added to " + team.getName() + ".");
        } catch (KPFLException e) {
            System.out.println("Cannot add player: " + e.getMessage());
        }
    }

    private void addCoachTo(FootballTeam team) {
        String id = askNewId("Coach ID (e.g. C101): ", "coach", team::findCoach, NO_LIMIT);
        String name = askText("Name: ");
        int age = askInt("Age: ", v -> new Coach().setAge(v));
        String gender = askText("Gender: ");
        String qualification = askText("Qualification: ");
        String role = askText("Coaching role (e.g. Head Coach): ");
        try {
            team.addCoach(new Coach(id, name, age, gender, qualification, role));
            System.out.println("Coach added to " + team.getName() + ".");
        } catch (KPFLException e) {
            System.out.println("Cannot add coach: " + e.getMessage());
        }
    }

    private void removeFromSquad() {
        if (!hasTeams()) {
            return;
        }
        listTeams();
        FootballTeam team = askExisting("Team registration number: ", league::findTeam);
        System.out.println("1. Player   2. Coach   3. Cancel");
        int choice = readInt("Enter option (1-3): ", 1, 3);
        if (choice == 3) {
            return;
        }
        try {
            if (choice == 1) {
                if (team.getPlayers().isEmpty()) {
                    System.out.println(team.getName() + " has no players to remove.");
                    return;
                }
                listPlayers(team);
                Player player = askExisting("Player ID to remove: ", team::findPlayer);
                if (!askYesNo("Remove " + player.getName() + " (" + player.getId() + ") from " + team.getName() + "? (y/n): ")) {
                    System.out.println("Nothing was removed.");
                    return;
                }
                team.removePlayer(player.getId());
                System.out.println("Removed " + player.getId() + " from " + team.getName() + ".");
            } else {
                if (team.getCoaches().isEmpty()) {
                    System.out.println(team.getName() + " has no coaches to remove.");
                    return;
                }
                listCoaches(team);
                Coach coach = askExisting("Coach ID to remove: ", team::findCoach);
                if (!askYesNo("Remove " + coach.getName() + " (" + coach.getId() + ") from " + team.getName() + "? (y/n): ")) {
                    System.out.println("Nothing was removed.");
                    return;
                }
                team.removeCoach(coach.getId());
                System.out.println("Removed " + coach.getId() + " from " + team.getName() + ".");
            }
        } catch (KPFLException e) {
            System.out.println("Cannot remove: " + e.getMessage());
        }
    }

    // FR1 "update": changes a team's name, parish or maximum squad size (blank keeps the current value).
    private void updateTeamDetails() {
        if (!hasTeams()) {
            return;
        }
        listTeams();
        FootballTeam team = askExisting("Team registration number: ", league::findTeam);
        String name = askOptionalText("New name (blank to keep \"" + team.getName() + "\"): ", teamNameIsFree(team));
        String parish = askOptionalText("New parish (blank to keep \"" + team.getParish() + "\"): ", null);
        // The check runs on a copy, so a refused value changes nothing.
        Integer squad = askOptionalInt("New maximum squad size (blank to keep " + team.getSquadSize() + "): ",
                v -> new FootballTeam(team).setSquadSize(v));
        try {
            if (squad != null && squad != team.getSquadSize()) {
                team.setSquadSize(squad);
            }
            if (name != null) {
                team.setName(name);
            }
            if (parish != null) {
                team.setParish(parish);
            }
            System.out.println("Team updated: " + team.getName() + " (" + team.getParish() + "), max squad " + team.getSquadSize() + ".");
        } catch (KPFLException e) {
            System.out.println("Cannot update team: " + e.getMessage());
        }
    }

    // FR2 "update": changes details of a player or coach (blank keeps the current value).
    private void updateSquadMember() {
        if (!hasTeams()) {
            return;
        }
        listTeams();
        FootballTeam team = askExisting("Team registration number: ", league::findTeam);
        System.out.println("1. Player   2. Coach   3. Cancel");
        int choice = readInt("Enter option (1-3): ", 1, 3);
        if (choice == 3) {
            return;
        }
        try {
            if (choice == 1) {
                if (team.getPlayers().isEmpty()) {
                    System.out.println(team.getName() + " has no players to update.");
                    return;
                }
                listPlayers(team);
                Player player = askExisting("Player ID: ", team::findPlayer);
                System.out.println(player.describe());
                Integer age = askOptionalInt("New age (blank to keep " + player.getAge() + "): ", v -> new Player().setAge(v));
                String position = askOptionalText("New position (blank to keep \"" + player.getPosition() + "\"): ", null);
                Integer jersey = askOptionalInt("New jersey number (blank to keep " + player.getJerseyNumber() + "): ",
                        jerseyCheck(team, player));
                String status = askOptionalText("New playing status (blank to keep \"" + player.getPlayingStatus() + "\"): ", null);
                if (age != null) {
                    player.setAge(age);
                }
                if (position != null) {
                    player.setPosition(position);
                }
                if (jersey != null) {
                    team.changeJerseyNumber(player.getId(), jersey);
                }
                if (status != null) {
                    player.setPlayingStatus(status);
                }
                System.out.println("Player updated: " + player.describe());
            } else {
                if (team.getCoaches().isEmpty()) {
                    System.out.println(team.getName() + " has no coaches to update.");
                    return;
                }
                listCoaches(team);
                Coach coach = askExisting("Coach ID: ", team::findCoach);
                System.out.println(coach.describe());
                String qualification = askOptionalText("New qualification (blank to keep \"" + coach.getQualification() + "\"): ", null);
                String role = askOptionalText("New coaching role (blank to keep \"" + coach.getCoachingRole() + "\"): ", null);
                if (qualification != null) {
                    coach.setQualification(qualification);
                }
                if (role != null) {
                    coach.setCoachingRole(role);
                }
                System.out.println("Coach updated: " + coach.describe());
            }
        } catch (KPFLException e) {
            System.out.println("Cannot update: " + e.getMessage());
        }
    }

    // ---------- 2. Fixtures & Match Operations ----------

    private void registerStadium() {
        String id = askNewId("Stadium ID (e.g. S03): ", "stadium", league::findStadium, NO_LIMIT);
        String name = askText("Name: ");
        String location = askText("Location: ");
        int capacity = askInt("Seating capacity (1-" + MAX_CAPACITY + "): ", capacityCheck());
        String condition = askText("Field condition (e.g. Excellent): ");
        BigDecimal price = askMoney("Ticket price (e.g. 1500.00): ", ticketPriceCheck());
        try {
            league.addStadium(new Stadium(id, name, location, capacity, condition, price));
            System.out.println("Stadium registered.");
        } catch (KPFLException e) {
            System.out.println("Cannot register stadium: " + e.getMessage());
        }
    }

    private void registerOfficial() {
        String id = askNewId("Official ID (e.g. O04): ", "match official", league::findOfficial, NO_LIMIT);
        String name = askText("Name: ");
        int age = askInt("Age: ", v -> new MatchOfficial().setAge(v));
        String gender = askText("Gender: ");
        String role = askText("Official role (e.g. Referee): ");
        String rank = askText("Rank (e.g. Senior): ");
        try {
            league.addOfficial(new MatchOfficial(id, name, age, gender, role, rank));
            System.out.println("Match official registered.");
        } catch (KPFLException e) {
            System.out.println("Cannot register official: " + e.getMessage());
        }
    }

    private void createFixture() {
        int eligible = 0;
        for (FootballTeam team : league.getTeams()) {
            if (team.isEligibleForFixtures()) {
                eligible++;
            }
        }
        if (eligible < 2) {
            System.out.println("A fixture needs two REGISTERED teams, but only " + eligible
                    + " can play now. Approve teams first (Team & Squad Management, option 2).");
            return;
        }
        if (league.getStadiums().isEmpty()) {
            System.out.println("There are no stadiums yet. Register one first (option 1).");
            return;
        }
        listTeams();
        listStadiums();
        String id = askNewId("New fixture ID (e.g. F01): ", "fixture", league::findFixture, MAX_FIXTURE_ID);
        FootballTeam home = askEligibleTeam("Home team registration number: ", null);
        FootballTeam away = askEligibleTeam("Away team registration number: ", home);
        Stadium stadium = askExisting("Stadium ID: ", league::findStadium);
        while (true) {
            LocalDate date = askDate("Date (yyyy-mm-dd, e.g. 2026-12-05): ");
            LocalTime time = askTime("Time (hh:mm, 24-hour, e.g. 15:00): ");
            try {
                Fixture fixture = league.scheduleFixture(id, home.getRegistrationNumber(), away.getRegistrationNumber(),
                        stadium.getStadiumId(), date, time);
                System.out.println("Fixture created: " + fixture);
                return;
            } catch (SchedulingConflictException e) {
                System.out.println("  " + e.getMessage());
                System.out.println("  Choose a different date or time.");
            } catch (KPFLException e) {
                System.out.println("Cannot create fixture: " + e.getMessage());
                return;
            }
        }
    }

    private void assignOfficial() {
        if (!hasScheduledFixtures()) {
            return;
        }
        if (league.getOfficials().isEmpty()) {
            System.out.println("There are no match officials yet. Register one first (option 2).");
            return;
        }
        listFixtures();
        Fixture fixture = askScheduledFixture("Fixture ID: ", "Officials can only be assigned to");
        listOfficials();
        while (true) {
            MatchOfficial official = askExisting("Official ID: ", league::findOfficial);
            try {
                league.assignOfficial(fixture.getFixtureId(), official.getId());
                System.out.println("Official assigned: " + official.getName() + " to " + fixture.getFixtureId() + ".");
                return;
            } catch (KPFLException e) {
                System.out.println("  Cannot assign official: " + e.getMessage());
                System.out.println("  Choose a different official.");
            }
        }
    }

    private void recordResult() {
        if (!hasScheduledFixtures()) {
            return;
        }
        listFixtures();
        Fixture fixture = askScheduledFixture("Fixture ID: ", "A result can only be recorded for");
        int home = askInt(fixture.getHomeTeam().getName() + " goals (0 or more): ", v -> new MatchResult(v, 0));
        int away = askInt(fixture.getAwayTeam().getName() + " goals (0 or more): ", v -> new MatchResult(0, v));
        // A result can only be recorded once (BR8), so make sure it was typed correctly.
        if (!askYesNo("Record " + fixture.getHomeTeam().getName() + " " + home + " - " + away + " "
                + fixture.getAwayTeam().getName() + "? It cannot be changed afterwards. (y/n): ")) {
            System.out.println("Result not recorded.");
            return;
        }
        try {
            league.recordResult(fixture.getFixtureId(), home, away);
            System.out.println("Result recorded: " + league.findFixture(fixture.getFixtureId()));
            System.out.println();
            System.out.print(StandingsService.format(league.getStandings()));
        } catch (KPFLException e) {
            System.out.println("Cannot record result: " + e.getMessage());
        }
    }

    // FR3: updates a stadium's field condition, seating capacity or ticket price (blank keeps the value).
    private void updateStadium() {
        if (league.getStadiums().isEmpty()) {
            System.out.println("There are no stadiums yet. Register one first (option 1).");
            return;
        }
        listStadiums();
        Stadium stadium = askExisting("Stadium ID: ", league::findStadium);
        String condition = askOptionalText("New field condition (blank to keep \"" + stadium.getFieldCondition() + "\"): ", null);
        Integer capacity = askOptionalInt("New seating capacity (blank to keep " + stadium.getSeatingCapacity() + "): ", v -> {
            capacityCheck().check(v);
            for (Fixture fixture : league.getFixtures()) {
                if (fixture.getStadium() == stadium && v < fixture.getOccupancy()) {
                    throw new InvalidDataException("Capacity cannot be less than the " + fixture.getOccupancy()
                            + " tickets already sold for " + fixture.getFixtureId() + ".");
                }
            }
        });
        BigDecimal price = askOptionalMoney("New ticket price (blank to keep " + stadium.getTicketPrice() + "): ", ticketPriceCheck());
        try {
            if (condition != null) {
                stadium.setFieldCondition(condition);
            }
            if (capacity != null) {
                stadium.setSeatingCapacity(capacity);
            }
            if (price != null) {
                stadium.setTicketPrice(price);
            }
            System.out.println("Stadium updated: " + stadium);
        } catch (KPFLException e) {
            System.out.println("Cannot update stadium: " + e.getMessage());
        }
    }

    // Marks a match official available or unavailable (unavailable officials cannot be assigned).
    private void setOfficialAvailability() {
        if (league.getOfficials().isEmpty()) {
            System.out.println("There are no match officials yet. Register one first (option 2).");
            return;
        }
        listOfficials();
        MatchOfficial official = askExisting("Official ID: ", league::findOfficial);
        boolean available = askYesNo("Available for matches? (y/n): ");
        official.setAvailable(available);
        System.out.println(official.getName() + " is now " + (available ? "available" : "unavailable") + ".");
    }

    private void searchStadiums() {
        if (league.getStadiums().isEmpty()) {
            System.out.println("There are no stadiums yet. Register one first (option 1).");
            return;
        }
        while (true) {
            String text = ask("Search stadium by name, ID, or location (blank shows all): ");
            try {
                List<Stadium> found = reportService.searchStadiums(text);
                System.out.println();
                for (Stadium stadium : found) {
                    System.out.println("  " + stadium);
                }
                return;
            } catch (KPFLException e) {
                System.out.println("  " + e.getMessage() + " Try again.");
            }
        }
    }

    private void searchFixtures() {
        if (league.getFixtures().isEmpty()) {
            System.out.println("There are no fixtures yet. Create one first (option 3).");
            return;
        }
        while (true) {
            String text = ask("Search fixture by team name, date, or status (blank shows all): ");
            try {
                List<Fixture> found = reportService.searchFixtures(text);
                System.out.println();
                for (Fixture fixture : found) {
                    System.out.println("  " + fixture);
                }
                return;
            } catch (KPFLException e) {
                System.out.println("  " + e.getMessage() + " Try again.");
            }
        }
    }

    // ---------- 3. Ticketing & Stadium Shop ----------

    // 3.1 Sells tickets for a fixture to a spectator (BR4 capacity and BR5 quantity are checked by Fixture).
    private void purchaseTickets() {
        boolean open = false;
        for (Fixture fixture : league.getFixtures()) {
            if (!fixture.isCompleted() && fixture.getSeatsRemaining() > 0) {
                open = true;
            }
        }
        if (!open) {
            System.out.println("No fixture has tickets on sale. Create a fixture first (Fixtures & Match Operations, option 3).");
            return;
        }
        listFixtures();
        Fixture fixture = askExisting("Fixture ID: ", text -> {
            Fixture found = league.findFixture(text);
            if (found.isCompleted()) {
                throw new FixtureStateException("Tickets cannot be sold for " + found.getFixtureId() + " because it is already completed.");
            }
            if (found.getSeatsRemaining() == 0) {
                throw new StadiumCapacityExceededException(found.getFixtureId() + " is sold out.");
            }
            return found;
        });
        System.out.println("Seats left: " + fixture.getSeatsRemaining() + " of "
                + fixture.getStadium().getSeatingCapacity());
        try {
            Spectator spectator = askSpectator(false);
            System.out.println("Categories (price for this stadium):");
            TicketCategory[] categories = TicketCategory.values();
            for (int i = 0; i < categories.length; i++) {
                System.out.println("  " + (i + 1) + ". " + categories[i] + "  $"
                        + categories[i].priceFor(fixture.getStadium().getTicketPrice()));
            }
            TicketCategory category = categories[readInt("Category (1-" + categories.length + "): ", 1, categories.length) - 1];
            int quantity = askInt("Quantity (1-" + fixture.getSeatsRemaining() + "): ", v -> {
                if (v < 1) {
                    throw new InvalidDataException("Ticket quantity must be at least 1 (value given: " + v + ").");
                }
                if (v > fixture.getSeatsRemaining()) {
                    throw new StadiumCapacityExceededException("Only " + fixture.getSeatsRemaining() + " seats are left.");
                }
            });
            BigDecimal total = category.priceFor(fixture.getStadium().getTicketPrice())
                    .multiply(BigDecimal.valueOf(quantity));
            BigDecimal tax = Sale.gctIncludedIn(total);
            System.out.println("Subtotal (before GCT): $" + total.subtract(tax));
            System.out.println("GCT (15%):             $" + tax);
            System.out.println("TOTAL:                 $" + total);
            while (true) {
                BigDecimal paid = askMoney("Amount paid: ", v -> {
                    if (v.signum() < 0) {
                        throw new InvalidDataException("The amount paid cannot be negative.");
                    }
                });
                try {
                    List<Ticket> tickets = league.sellTickets(fixture.getFixtureId(), spectator.getId(), category, quantity, paid);
                    for (Ticket ticket : tickets) {
                        System.out.println("  Issued " + ticket);
                    }
                    System.out.println(tickets.size() + " ticket(s) sold. Paid: $" + paid.setScale(2, RoundingMode.HALF_UP)
                            + ". Change: $" + paid.subtract(total).setScale(2, RoundingMode.HALF_UP)
                            + ". Seats left: " + fixture.getSeatsRemaining() + ".");
                    return;
                } catch (InsufficientPaymentException e) {
                    System.out.println("  Payment refused: " + e.getMessage() + " Enter the full amount.");
                }
            }
        } catch (KPFLException e) {
            System.out.println("Cannot sell tickets: " + e.getMessage());
        }
    }

    /*
      Asks for a spectator ID. An existing spectator is used; an unknown ID registers a new
      spectator on the spot. When blankMeansWalkIn is true, an empty ID means a walk-in customer (null).
     */
    private Spectator askSpectator(boolean blankMeansWalkIn) throws KPFLException {
        listSpectators();
        String prompt = blankMeansWalkIn ? "Spectator ID (new or existing, blank for walk-in): "
                : "Spectator ID (new or existing): ";
        String id;
        while (true) {
            id = ask(prompt);
            if (id.isEmpty()) {
                if (blankMeansWalkIn) {
                    return null;
                }
                System.out.println("  A spectator ID is needed to buy tickets. Enter one, or type 'cancel'.");
            } else if (id.length() > MAX_SPECTATOR_ID) {
                System.out.println("  A spectator ID can have at most " + MAX_SPECTATOR_ID + " characters.");
            } else {
                break;
            }
        }
        try {
            return league.findSpectator(id);
        } catch (NotFoundException e) {
            System.out.println("New spectator " + id + ". Please register them.");
        }
        String name = askText("Name: ");
        int age = askInt("Age: ", v -> new Spectator().setAge(v));
        String gender = askText("Gender: ");
        Spectator spectator = new Spectator(id, name, age, gender);
        league.addSpectator(spectator);
        System.out.println("Spectator registered.");
        return spectator;
    }

    // 3.2 Adds products, restocks them and changes prices.
    private void shopProductsMenu() {
        boolean back = false;
        while (!back) {
            System.out.println();
            System.out.println("--- 3.2 Shop Products & Stock ---");
            System.out.println("1. View Products");
            System.out.println("2. Add Merchandise");
            System.out.println("3. Add Food or Beverage");
            System.out.println("4. Restock a Product");
            System.out.println("5. Change a Product's Price");
            System.out.println("6. Return");
            int choice = readInt("Enter option (1-6): ", 1, 6);
            switch (choice) {
                case 1 -> listProducts();
                case 2 -> perform(this::addMerchandise);
                case 3 -> perform(this::addFoodItem);
                case 4 -> perform(this::restockProduct);
                case 5 -> perform(this::changeProductPrice);
                case 6 -> back = true;
            }
        }
    }

    private void addMerchandise() {
        StadiumShop shop = league.getShop();
        String id = askNewId("Product ID (e.g. M10, up to " + MAX_PRODUCT_ID + " characters): ", "product", shop::findProduct, MAX_PRODUCT_ID);
        String name = askText("Name (up to " + MAX_PRODUCT_NAME + " characters): ", maxLength("The name", MAX_PRODUCT_NAME));
        BigDecimal price = askMoney("Price including GCT (e.g. 4500.00): ", productPriceCheck());
        int stock = askInt("Stock (0 or more): ", stockCheck());
        String size = askText("Size (e.g. M, L, One size): ", maxLength("The size", MAX_SIZE_TEXT));
        String team = askText("Team (or KPFL): ", maxLength("The team", MAX_TEAM_TEXT));
        try {
            shop.addProduct(new Merchandise(id, name, price, stock, size, team));
            System.out.println("Merchandise added.");
        } catch (KPFLException e) {
            System.out.println("Cannot add product: " + e.getMessage());
        }
    }

    private void addFoodItem() {
        StadiumShop shop = league.getShop();
        String id = askNewId("Product ID (e.g. F10, up to " + MAX_PRODUCT_ID + " characters): ", "product", shop::findProduct, MAX_PRODUCT_ID);
        String name = askText("Name (up to " + MAX_PRODUCT_NAME + " characters): ", maxLength("The name", MAX_PRODUCT_NAME));
        BigDecimal price = askMoney("Price including GCT (e.g. 350.00): ", productPriceCheck());
        int stock = askInt("Stock (0 or more): ", stockCheck());
        boolean beverage = askYesNo("Is it a beverage? (y/n): ");
        try {
            shop.addProduct(new FoodItem(id, name, price, stock, beverage));
            System.out.println((beverage ? "Beverage" : "Food item") + " added.");
        } catch (KPFLException e) {
            System.out.println("Cannot add product: " + e.getMessage());
        }
    }

    private void restockProduct() {
        if (!hasProducts()) {
            return;
        }
        StadiumShop shop = league.getShop();
        listProducts();
        Product product = askExisting("Product ID: ", shop::findProduct);
        int quantity = askInt("Quantity to add (1 or more): ", v -> {
            if (v < 1) {
                throw new InvalidDataException("Restock quantity must be at least 1 (value given: " + v + ").");
            }
        });
        try {
            shop.restock(product.getProductId(), quantity);
            System.out.println("Restocked: " + shop.findProduct(product.getProductId()));
        } catch (KPFLException e) {
            System.out.println("Cannot restock: " + e.getMessage());
        }
    }

    private void changeProductPrice() {
        if (!hasProducts()) {
            return;
        }
        StadiumShop shop = league.getShop();
        listProducts();
        Product product = askExisting("Product ID: ", shop::findProduct);
        BigDecimal price = askMoney("New price including GCT: ", productPriceCheck());
        try {
            shop.updatePrice(product.getProductId(), price);
            System.out.println("Price changed: " + shop.findProduct(product.getProductId()));
        } catch (KPFLException e) {
            System.out.println("Cannot change price: " + e.getMessage());
        }
    }

    // 3.3 One shop transaction: items, subtotal, GCT, total, payment (BR7), change and receipt.
    private void processShopTransaction() {
        if (!hasProducts()) {
            return;
        }
        StadiumShop shop = league.getShop();
        Sale sale;
        try {
            sale = shop.startSale(askSpectator(true));
        } catch (KPFLException e) {
            System.out.println("Cannot start the sale: " + e.getMessage());
            return;
        }
        listProducts();
        while (true) {
            String id = ask("Product ID to add (blank when done): ");
            if (id.isEmpty()) {
                break;
            }
            try {
                Product product = shop.findProduct(id);
                System.out.println("  " + product.getName() + ": " + product.getStockQuantity() + " in stock.");
                Integer quantity = askOptionalInt("Quantity (blank to skip this item): ", v -> {
                    if (v < 1) {
                        throw new InvalidDataException("Quantity must be at least 1 (value given: " + v + ").");
                    }
                });
                if (quantity == null) {
                    continue;
                }
                sale.addItem(product, quantity);
                System.out.println("  Added " + quantity + " x " + product.getName() + ". Total so far: $" + sale.getTotal());
            } catch (KPFLException e) {
                System.out.println("  Not added: " + e.getMessage());
            }
        }
        if (sale.getItems().isEmpty()) {
            System.out.println("No items, so the sale was cancelled.");
            return;
        }
        System.out.println("Subtotal (before GCT): $" + sale.getSubtotal());
        System.out.println("GCT (15%):             $" + sale.getTax());
        System.out.println("TOTAL:                 $" + sale.getTotal());
        while (true) {
            String paidText = ask("Amount paid (blank to cancel the sale): ");
            if (paidText.isEmpty()) {
                System.out.println("Sale cancelled. No stock was removed.");
                return;
            }
            try {
                shop.completeSale(sale, parseMoney(paidText));
                System.out.println();
                System.out.print(sale.toReceipt());
                return;
            } catch (KPFLException e) {
                System.out.println("Payment refused: " + e.getMessage());
                if (sale.isCompleted()) {
                    return;
                }
            } catch (NumberFormatException e) {
                System.out.println("Enter an amount such as 3000.00 (at most 2 decimal places).");
            }
        }
    }

    // ---------- 4. Reports ----------

    private void showReport(String report) {
        System.out.println();
        System.out.print(report);
    }

    private void showStandings() {
        try {
            System.out.println();
            System.out.print(reportService.generateLeagueStandingsReport());
        } catch (KPFLException e) {
            System.out.println("Cannot show standings: " + e.getMessage());
        }
    }

    private void showTeamDirectoryReport() {
        System.out.println();
        System.out.print(reportService.generateTeamDirectoryReport());
    }

    private void showStadiumReport() {
        System.out.println();
        System.out.print(reportService.generateStadiumReport());
    }

    // ---------- Listing helpers ----------

    private void listTeams() {
        System.out.println("Teams:");
        for (FootballTeam team : league.getTeams()) {
            System.out.println("  " + team.getRegistrationNumber() + "  " + team.getName()
                    + " [" + team.getStatus() + "]");
        }
    }

    private void listPlayers(FootballTeam team) {
        System.out.println("Players in " + team.getName() + ":");
        for (Player player : team.getPlayers()) {
            System.out.println("  " + player.describe());
        }
    }

    private void listCoaches(FootballTeam team) {
        System.out.println("Coaches in " + team.getName() + ":");
        for (Coach coach : team.getCoaches()) {
            System.out.println("  " + coach.describe());
        }
    }

    private void listStadiums() {
        System.out.println("Stadiums:");
        for (Stadium stadium : league.getStadiums()) {
            System.out.println("  " + stadium.getStadiumId() + "  " + stadium.getName()
                    + " (" + stadium.getSeatingCapacity() + " seats)");
        }
    }

    private void listOfficials() {
        System.out.println("Match officials:");
        for (MatchOfficial official : league.getOfficials()) {
            System.out.println("  " + official.getId() + "  " + official.getName()
                    + (official.isAvailable() ? "" : " [unavailable]"));
        }
    }

    private void listSpectators() {
        System.out.println("Spectators:");
        if (league.getSpectators().isEmpty()) {
            System.out.println("  (none yet)");
        }
        for (Spectator spectator : league.getSpectators()) {
            System.out.println("  " + spectator.getId() + "  " + spectator.getName());
        }
    }

    private void listProducts() {
        System.out.println("Products (prices include 15% GCT):");
        if (league.getShop().getProducts().isEmpty()) {
            System.out.println("  (none yet)");
        }
        for (Product product : league.getShop().getProducts()) {
            System.out.println("  " + product.describe());
        }
    }

    private void listFixtures() {
        System.out.println("Fixtures:");
        if (league.getFixtures().isEmpty()) {
            System.out.println("  (none yet)");
        }
        for (Fixture fixture : league.getFixtures()) {
            System.out.println("  " + fixture);
        }
    }

    // ---------- "Nothing to work with yet" checks ----------

    private boolean hasTeams() {
        if (league.getTeams().isEmpty()) {
            System.out.println("No teams are registered yet. Register one first (Team & Squad Management, option 1).");
            return false;
        }
        return true;
    }

    private boolean hasProducts() {
        if (league.getShop().getProducts().isEmpty()) {
            System.out.println("The shop has no products yet. Add one first (option 2 or 3 in Shop Products & Stock).");
            return false;
        }
        return true;
    }

    private boolean hasScheduledFixtures() {
        for (Fixture fixture : league.getFixtures()) {
            if (!fixture.isCompleted()) {
                return true;
            }
        }
        System.out.println(league.getFixtures().isEmpty()
                ? "There are no fixtures yet. Create one first (Fixtures & Match Operations, option 3)."
                : "Every fixture has already been completed.");
        return false;
    }

    // ---------- Rule checks shared by several forms (they reuse the model classes' own rules) ----------

    // A team name must not already belong to another team ("except" is the team being edited, or null).
    private Check<String> teamNameIsFree(FootballTeam except) {
        return name -> {
            for (FootballTeam other : league.getTeams()) {
                if (other != except && other.getName().equalsIgnoreCase(name)) {
                    throw new DuplicateEntryException("A team named " + other.getName() + " already exists.");
                }
            }
        };
    }

    // The jersey must be 1-99 and not used by another player on the team ("self" is the player being edited, or null).
    private static Check<Integer> jerseyCheck(FootballTeam team, Player self) {
        return number -> {
            new Player().setJerseyNumber(number);
            for (Player other : team.getPlayers()) {
                if (other != self && other.getJerseyNumber() == number) {
                    throw new DuplicateEntryException("Jersey number " + number + " is already taken by " + other.getName() + ".");
                }
            }
        };
    }

    private static Check<Integer> capacityCheck() {
        return capacity -> {
            new Stadium().setSeatingCapacity(capacity);
            if (capacity > MAX_CAPACITY) {
                throw new InvalidDataException("Seating capacity cannot be more than " + MAX_CAPACITY + ".");
            }
        };
    }

    private static Check<BigDecimal> ticketPriceCheck() {
        return price -> {
            new Stadium().setTicketPrice(price);
            if (price.compareTo(MAX_PRICE) > 0) {
                throw new InvalidDataException("The price cannot be more than " + MAX_PRICE + ".");
            }
        };
    }

    private static Check<BigDecimal> productPriceCheck() {
        return price -> {
            if (price.signum() <= 0) {
                throw new InvalidDataException("Product price must be greater than 0.");
            }
            if (price.compareTo(MAX_PRICE) > 0) {
                throw new InvalidDataException("The price cannot be more than " + MAX_PRICE + ".");
            }
        };
    }

    private static Check<Integer> stockCheck() {
        return stock -> {
            if (stock < 0) {
                throw new InvalidDataException("Stock cannot be negative (value given: " + stock + ").");
            }
        };
    }

    private static Check<String> maxLength(String what, int max) {
        return text -> {
            if (text.length() > max) {
                throw new InvalidDataException(what + " can have at most " + max + " characters (you typed " + text.length() + ").");
            }
        };
    }

    // ---------- Input helpers ----------

    /*
      Asks for a line of text. Typing "cancel", or the end of the input, throws CancelledException
      so the form stops and perform() returns to the menu. This is also what stops every retry loop below
      from running forever when the input has run out.
     */
    private String ask(String prompt) {
        System.out.print(prompt);
        if (!scanner.hasNextLine()) {
            System.out.println();
            throw new CancelledException();
        }
        String text = scanner.nextLine().trim();
        if (text.equalsIgnoreCase("cancel")) {
            throw new CancelledException();
        }
        return text;
    }

    // Asks until a non-blank answer that passes the check is typed (check may be null).
    private String askText(String prompt, Check<String> check) {
        while (true) {
            String text = ask(prompt);
            if (text.isEmpty()) {
                System.out.println("  This cannot be blank. Enter a value, or type 'cancel'.");
                continue;
            }
            if (check == null) {
                return text;
            }
            try {
                check.check(text);
                return text;
            } catch (KPFLException e) {
                System.out.println("  " + e.getMessage());
            }
        }
    }

    private String askText(String prompt) {
        return askText(prompt, null);
    }

    // Like askText, but a blank answer means "keep the current value" and returns null.
    private String askOptionalText(String prompt, Check<String> check) {
        while (true) {
            String text = ask(prompt);
            if (text.isEmpty()) {
                return null;
            }
            if (check == null) {
                return text;
            }
            try {
                check.check(text);
                return text;
            } catch (KPFLException e) {
                System.out.println("  " + e.getMessage());
            }
        }
    }

    // Asks for an ID that is not used yet. "finder" looks the ID up: finding it means it is taken.
    private String askNewId(String prompt, String what, Finder<?> finder, int maxLength) {
        while (true) {
            String id = askText(prompt);
            if (id.length() > maxLength) {
                System.out.println("  A " + what + " ID can have at most " + maxLength + " characters (you typed " + id.length() + ").");
                continue;
            }
            try {
                finder.find(id);
                System.out.println("  A " + what + " with ID " + id + " already exists. Enter a different ID.");
            } catch (NotFoundException e) {
                return id;
            } catch (KPFLException e) {
                System.out.println("  " + e.getMessage());
            }
        }
    }

    // Asks until the text typed finds something (an existing team, stadium, fixture...).
    private <T> T askExisting(String prompt, Finder<T> finder) {
        while (true) {
            String text = askText(prompt);
            try {
                return finder.find(text);
            } catch (KPFLException e) {
                System.out.println("  " + e.getMessage() + " Choose one from the list above.");
            }
        }
    }

    // A REGISTERED team that is not the "other" team already chosen.
    private FootballTeam askEligibleTeam(String prompt, FootballTeam other) {
        return askExisting(prompt, text -> {
            FootballTeam team = league.findTeam(text);
            if (team == other) {
                throw new InvalidDataException("A team cannot play itself.");
            }
            if (!team.isEligibleForFixtures()) {
                throw new TeamNotEligibleException(team.getName() + " cannot be placed in a fixture (status: "
                        + team.getStatus() + ").");
            }
            return team;
        });
    }

    // A fixture that has not been played yet. "action" starts the message when it has been, e.g. "Officials can only be assigned to".
    private Fixture askScheduledFixture(String prompt, String action) {
        return askExisting(prompt, text -> {
            Fixture fixture = league.findFixture(text);
            if (fixture.isCompleted()) {
                throw new FixtureStateException(action + " a scheduled fixture (" + fixture.getFixtureId() + " is already completed).");
            }
            return fixture;
        });
    }

    // Asks for a whole number until one that passes the check is typed (check may be null).
    private int askInt(String prompt, Check<Integer> check) {
        while (true) {
            String text = askText(prompt);
            try {
                int value = Integer.parseInt(text);
                if (check != null) {
                    check.check(value);
                }
                return value;
            } catch (NumberFormatException e) {
                System.out.println("  Enter a whole number, for example 25.");
            } catch (KPFLException e) {
                System.out.println("  " + e.getMessage());
            }
        }
    }

    // Like askInt, but a blank answer means "keep the current value" and returns null.
    private Integer askOptionalInt(String prompt, Check<Integer> check) {
        while (true) {
            String text = ask(prompt);
            if (text.isEmpty()) {
                return null;
            }
            try {
                int value = Integer.parseInt(text);
                if (check != null) {
                    check.check(value);
                }
                return value;
            } catch (NumberFormatException e) {
                System.out.println("  Enter a whole number, for example 25, or leave it blank.");
            } catch (KPFLException e) {
                System.out.println("  " + e.getMessage());
            }
        }
    }

    // Asks for an amount of money such as 1500.00 until one that passes the check is typed.
    private BigDecimal askMoney(String prompt, Check<BigDecimal> check) {
        while (true) {
            String text = askText(prompt);
            try {
                BigDecimal value = parseMoney(text);
                if (check != null) {
                    check.check(value);
                }
                return value;
            } catch (NumberFormatException e) {
                System.out.println("  Enter an amount such as 1500.00 (numbers only, at most 2 decimal places).");
            } catch (KPFLException e) {
                System.out.println("  " + e.getMessage());
            }
        }
    }

    // Like askMoney, but a blank answer means "keep the current value" and returns null.
    private BigDecimal askOptionalMoney(String prompt, Check<BigDecimal> check) {
        while (true) {
            String text = ask(prompt);
            if (text.isEmpty()) {
                return null;
            }
            try {
                BigDecimal value = parseMoney(text);
                if (check != null) {
                    check.check(value);
                }
                return value;
            } catch (NumberFormatException e) {
                System.out.println("  Enter an amount such as 1500.00 (numbers only, at most 2 decimal places), or leave it blank.");
            } catch (KPFLException e) {
                System.out.println("  " + e.getMessage());
            }
        }
    }

    private LocalDate askDate(String prompt) {
        while (true) {
            try {
                return LocalDate.parse(askText(prompt));
            } catch (DateTimeParseException e) {
                System.out.println("  That is not a valid date. Use yyyy-mm-dd, for example 2026-12-05.");
            }
        }
    }

    private LocalTime askTime(String prompt) {
        while (true) {
            try {
                return LocalTime.parse(askText(prompt));
            } catch (DateTimeParseException e) {
                System.out.println("  That is not a valid time. Use hh:mm in 24-hour time, for example 15:00.");
            }
        }
    }

    // Asks until the answer is y/yes or n/no.
    private boolean askYesNo(String prompt) {
        while (true) {
            String answer = askText(prompt).toLowerCase();
            if (answer.equals("y") || answer.equals("yes")) {
                return true;
            }
            if (answer.equals("n") || answer.equals("no")) {
                return false;
            }
            System.out.println("  Please answer y or n.");
        }
    }

    // Money has at most 2 decimal places (cents), is a plain number, and is shown without an exponent.
    private static BigDecimal parseMoney(String text) {
        BigDecimal amount = new BigDecimal(text.trim());
        if (amount.scale() > 2) {
            throw new NumberFormatException("too many decimal places");
        }
        return amount.scale() < 0 ? amount.setScale(0) : amount;
    }

    // ---------- Saving ----------

    // Saves the league to the data folder. Returns true if the data was saved.
    private boolean saveData() {
        if (storage == null) {
            System.out.println("Saving is not available in this session.");
            return false;
        }
        try {
            storage.save(league);
            System.out.println("Data saved to " + storage.getDirectory() + ".");
            return true;
        } catch (DataFileException e) {
            System.out.println("Could not save data: " + e.getMessage());
            return false;
        }
    }

    // Asks until y or n. If the input has ended it exits, so the program never waits forever.
    private boolean confirmExitWithoutSaving() {
        while (true) {
            System.out.print("The data was not saved. Exit anyway and lose this session's changes? (y/n): ");
            if (!scanner.hasNextLine()) {
                System.out.println();
                return true;
            }
            String answer = scanner.nextLine().trim().toLowerCase();
            if (answer.equals("y") || answer.equals("yes")) {
                return true;
            }
            if (answer.equals("n") || answer.equals("no")) {
                return false;
            }
            System.out.println("Please answer y or n.");
        }
    }

    /*
      Reads a menu choice between min and max (inclusive) and keeps asking until the input is valid.
      If the input ends, it returns max, which is always the Return / Save & Exit option,
      so the program closes cleanly.
     */
    private int readInt(String prompt, int min, int max) {
        while (true) {
            System.out.print(prompt);
            if (!scanner.hasNextLine()) {
                System.out.println();
                return max;
            }
            String line = scanner.nextLine().trim();
            try {
                int value = Integer.parseInt(line);
                if (value >= min && value <= max) {
                    return value;
                }
                System.out.println("Enter a number from " + min + " to " + max + ".");
            } catch (NumberFormatException e) {
                System.out.println("Enter a number, not text.");
            }
        }
    }
}
