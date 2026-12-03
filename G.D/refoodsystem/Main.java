import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.NoSuchElementException;
import java.util.Scanner;
import java.util.Set;
import java.util.function.Function;
import java.util.function.ToIntFunction;


public class Main {

    private static final String DIVIDER = "  ------------------------------";
    private static final int BACK = 0;
    private static final int SAVE_UPDATE = 9;

    // One console session shares its input and records across all menus.
    private final Scanner input;
    private final DonationManager donations = new DonationManager();
    private final RecipientManager recipients = new RecipientManager();
    private final MatchingEngine matching = new MatchingEngine();
    private final SortingManager sorting = new SortingManager();
    private final ReportManager reports = new ReportManager();

    private Main(Scanner input) {
        this.input = input;
    }

    public static void main(String[] args) {
        try (Scanner input = new Scanner(System.in)) {
            Main console = new Main(input);
            console.runMenu();
        } catch (NoSuchElementException endOfInput) {
            System.out.println("  Input closed. Exiting REFOOD.");
        }
    }

    private void runMenu() {
        while (true) {
            printHeading("Main menu");
            System.out.println("  1. Donors\n  2. Recipients\n  3. Donations\n  4. Food requests"
                    + "\n  5. Match donations to requests\n  6. Sorted views"
                    + "\n  7. Summary report");
            System.out.println(DIVIDER);
            System.out.println("  0. Exit");

            int menu = readChoice("Select a menu option", 7);

            switch (menu) {
                case 0 -> {
                    return;
                }
                case 5 -> showMatches(matching.matchDonations(donations, recipients));
                case 6 -> showSortedViews();
                case 7 -> {
                    List<Distribution> history = matching.getDistributions();
                    printHeading("Summary report");
                    System.out.print(reports.generateSummary(donations, recipients, history));
                    reports.displayDistributions(history);
                }
                default -> runRecordMenu(menu);
            }
        }
    }

    private void runRecordMenu(int menu) {
        String[] headings = {"", "Donors", "Recipients", "Donations", "Food requests"};
        String[] entities = {"", "Donor", "Recipient", "Donation", "Food Request"};

        while (true) {
            printHeading(headings[menu]);
            System.out.println("  1. Create\n  2. List\n  3. Find by " + entities[menu]
                    + " ID\n  4. Update\n  5. Delete");
            printBackOption();

            int action = readChoice("Select an action", 5);
            if (action == 0) return;

            try {
                if (action == 1) {
                    switch (menu) {
                        case 1 -> createDonor();
                        case 2 -> createRecipient();
                        case 3 -> createDonation();
                        case 4 -> createRequest();
                    }
                } else if (action == 2) {
                    listRecords(menu);
                } else {
                    openRecord(menu, action, entities[menu]);
                }
            } catch (IllegalArgumentException error) {
                System.out.println("  " + error.getMessage());
            }
        }
    }

    private void listRecords(int menu) {
        switch (menu) {
            case 1 -> {
                printSubheading("Donor directory");
                System.out.println();
                donations.displayDonors();
            }
            case 2 -> {
                printSubheading("Recipient directory");
                System.out.println();
                recipients.displayRecipients();
            }
            case 3 -> {
                printSubheading("Donation batches");
                System.out.println();
                donations.displayDonations();
            }
            case 4 -> {
                printSubheading("Food requests");
                showRequests(recipients.getRequests());
            }
        }
    }

    // Find, update and delete all start by selecting and displaying the record.
    private void openRecord(int menu, int action, String label) {
        int id;
        switch (menu) {
            case 1 -> id = selectOrganization(donations.getDonors(), label);
            case 2 -> id = selectOrganization(recipients.getRecipients(), label);
            case 3 -> id = selectDonation(donations.getDonations());
            default -> id = selectRequest(recipients.getRequests());
        }
        if (id == BACK) return;

        switch (menu) {
            case 1 -> {
                Donor donor = donations.findDonor(id);
                System.out.println();
                donor.displayInfo();
                if (action == 4) updateDonor(donor);
            }
            case 2 -> {
                Recipient recipient = recipients.findRecipient(id);
                System.out.println();
                recipient.displayInfo();
                if (action == 4) updateRecipient(recipient);
            }
            case 3 -> {
                Donation donation = donations.findDonation(id);
                System.out.println();
                donation.displayInfo();
                if (action == 4) updateDonation(donation);
                if (action == 5 && donation.hasAllocations()) {
                    System.out.println("  " + Donation.LOCK_MESSAGE);
                    return;
                }
            }
            case 4 -> {
                FoodRequest request = recipients.findRequest(id);
                System.out.println();
                request.displayInfo();
                if (action == 4) updateRequest(request);
                if (action == 5 && request.hasAllocations()) {
                    System.out.println("  " + FoodRequest.DELETE_LOCK_MESSAGE);
                    return;
                }
            }
        }
        if (action == 5 && confirm("Delete " + label + " ID " + id)) {
            switch (menu) {
                case 1 -> donations.deleteDonor(id);
                case 2 -> recipients.deleteRecipient(id);
                case 3 -> donations.deleteDonation(id);
                case 4 -> recipients.deleteRequest(id);
            }
            System.out.println("  Deleted " + label + " ID " + id + ".");
        }
    }

    // Donors (menu 1): DonationManager stores registrations and updates Donor records.
    private void createDonor() {
        printSubheading("Register donor");
        Set<Donor.Category> categories = readCategories();
        if (categories.isEmpty()) {
            return;
        }

        String name = readText("Organization name (e.g., Market Hub)");
        if (name == null) return;

        String contact = readContact("Contact Number (e.g., 09171234567 or 0917-123-5649)");
        if (contact != null) {
            Donor donor = donations.registerDonor(name, contact, categories);
            System.out.println("  Registered Donor ID " + donor.getId() + ".");
        }
    }

    private void updateDonor(Donor donor) {

        // Keep field changes in local variables until the user chooses Save.
        String name = donor.getUserName();
        String contact = donor.getContact();
        Set<Donor.Category> categories = donor.getCategories();

        while (true) {
            showUpdateMenu("Donor", donor.getId(), "1. Organization name: " + name
                    + "\n2. Contact number: " + contact
                    + "\n3. Categories: " + Donor.describeCategories(categories));

            int field = readUpdateChoice(3);
            if (field == BACK) return;

            if (field == 1) {
                name = editText("Organization name", name);
            } else if (field == 2) {
                contact = editContact(contact);
            } else if (field == 3) {
                Set<Donor.Category> replacement = readCategories();
                if (!replacement.isEmpty()
                        && confirmField("Categories",
                                Donor.describeCategories(replacement))) {
                    categories = replacement;
                }
            } else if (field == SAVE_UPDATE) {
                try {
                    donations.updateDonor(donor.getId(), name, contact, categories);
                    System.out.println("  Updated Donor ID " + donor.getId() + ".");
                    return;
                } catch (IllegalArgumentException error) {
                    System.out.println("  " + error.getMessage());
                }
            }
        }
    }

    // The menu numbers follow the order of the categories declared in Donor.Category.
    private Set<Donor.Category> readCategories() {
        Donor.Category[] options = Donor.Category.values();
        printSubheading("Donor categories");
        System.out.println("  1. Bakery\n  2. Grocery\n  3. Restaurant");
        printBackOption();

        while (true) {
            String value = readText("Category numbers (e.g., 1 or 1, 2, 3)");
            if (value == null) {
                return EnumSet.noneOf(Donor.Category.class);
            }

            Set<Donor.Category> categories = EnumSet.noneOf(Donor.Category.class);
            boolean isValid = true;
            for (String part : value.split(",", -1)) {
                Integer option = parseWholeNumber(part.trim());
                if (option == null || option < 1 || option > options.length) {
                    System.out.println(
                            "  Choose 1, 2, or 3. Separate multiple choices with commas.");
                    isValid = false;
                    break;
                }
                if (!categories.add(options[option - 1])) {
                    System.out.println("  Choose each category only once.");
                    isValid = false;
                    break;
                }
            }

            if (isValid) {
                return categories;
            }
        }
    }

    // Recipients (menu 2): RecipientManager registers a CommunityPantry or CharityOrganization.
    private void createRecipient() {
        printSubheading("Register recipient");
        System.out.println("  1. Community pantry\n  2. Charity organization");
        printBackOption();
        int type = readChoice("Select recipient type", 2);
        if (type == 0) return;

        String name = readText("Organization name (e.g., Riverside Pantry)");
        if (name == null) return;

        String contact = readContact("Contact Number (e.g., 09171234567 or 0917-123-5649)");
        if (contact == null) return;

        String contactPerson = readText("Contact person (e.g., Ana Reyes)");
        if (contactPerson != null) {
            Recipient recipient = recipients.registerRecipient(type, name, contact, contactPerson);
            System.out.println("  Registered Recipient ID " + recipient.getId() + ".");
        }
    }

    private void updateRecipient(Recipient recipient) {
        String name = recipient.getUserName();
        String contact = recipient.getContact();
        String contactPerson = recipient.getContactPerson();

        while (true) {
            showUpdateMenu("Recipient", recipient.getId(), "1. Organization name: " + name
                    + "\n2. Contact number: " + contact + "\n3. Contact person: " + contactPerson);

            int field = readUpdateChoice(3);
            if (field == BACK) return;

            if (field == 1) {
                name = editText("Organization name", name);
            } else if (field == 2) {
                contact = editContact(contact);
            } else if (field == 3) {
                contactPerson = editText("Contact person", contactPerson);
            } else if (field == SAVE_UPDATE) {
                try {
                    recipients.updateRecipient(recipient.getId(), name, contact, contactPerson);
                    System.out.println("  Updated Recipient ID " + recipient.getId() + ".");
                    return;
                } catch (IllegalArgumentException error) {
                    System.out.println("  " + error.getMessage());
                }
            }
        }
    }

    // Donations (menu 3): DonationManager links a donor to the FoodItem batch entered here.
    private void createDonation() {
        int donorId = selectOrganization(donations.getDonors(), "Donor");
        if (donorId == 0) return;

        FoodItem food = readFoodBatch();
        if (food != null) {
            Donation donation = donations.createDonation(donorId, food);
            System.out.println("  Created Donation ID " + donation.getId() + ".");
        }
    }

    private FoodItem readFoodBatch() {
        int type = readFoodType();
        if (type == 0) return null;

        printSubheading("Record donation");
        String name = readText("Food name (e.g., Bread)");
        if (name == null) return null;

        Double quantity = readQuantity(null);
        if (quantity == null) return null;

        String unit = readFoodUnit();
        if (unit == null) return null;

        String expiry = readExpirationDate();
        if (expiry == null) return null;

        return makeFoodBatch(type, name, quantity, unit, expiry);
    }

    private int readFoodType() {
        printSubheading("Food type");
        System.out.println("  1. Perishable\n  2. Non-perishable");
        printBackOption();
        return readChoice("Select food type", 2);
    }

    private FoodItem makeFoodBatch(int type, String name, double quantity, String unit,
            String expiry) {
        if (type == 1) {
            return new PerishableFood(name, quantity, unit, expiry);
        }

        return new NonPerishableFood(name, quantity, unit, expiry);
    }

    // Both editing and switching food type need an independent copy of the batch.
    private FoodItem copyBatch(int type, FoodItem food) {
        return makeFoodBatch(type, food.getName(), food.getQuantity(),
                food.getUnit(), food.getExpirationDate());
    }

    private void updateDonation(Donation donation) {
        if (donation.hasAllocations()) {
            System.out.println("  " + Donation.LOCK_MESSAGE);
            return;
        }

        Donor donor = donation.getDonor();
        FoodItem currentFood = donation.getFoodItem();
        int type = 2;
        if (currentFood instanceof PerishableFood) {
            type = 1;
        }

        // Edit a separate batch so a cancellation never changes live stock.
        FoodItem draft = copyBatch(type, currentFood);

        while (true) {
            showUpdateMenu("Donation", donation.getId(), "1. " + organizationSummary(donor, "Donor")
                    + "\n2. Food type: " + draft.getFoodType()
                    + "\n3. Food name: " + draft.getName()
                    + "\n4. Available quantity: " + draft.getQuantity()
                    + "\n5. Unit: " + draft.getUnit()
                    + "\n6. Expiration date: " + draft.getExpirationDate());

            int field = readUpdateChoice(6);
            if (field == BACK) return;

            if (field == SAVE_UPDATE) {
                try {
                    donations.updateDonation(donation.getId(), donor.getId(), draft);
                    System.out.println("  Updated Donation ID " + donation.getId() + ".");
                    return;
                } catch (IllegalArgumentException error) {
                    System.out.println("  " + error.getMessage());
                    continue;
                }
            }

            if (field == 1) {
                int donorId = selectOrganization(donations.getDonors(), "Donor");
                if (donorId != 0 && confirmField("Donor ID", Integer.toString(donorId))) {
                    donor = donations.findDonor(donorId);
                }
            } else {
                draft = editDonationFood(draft, field);
            }
        }
    }

    private FoodItem editDonationFood(FoodItem draft, int field) {
        switch (field) {
            case 2 -> {
                int type = readFoodType();
                if (type != 0) {
                    FoodItem replacement = copyBatch(type, draft);
                    if (confirmField("Food type", replacement.getFoodType())) {
                        return replacement;
                    }
                }
            }
            case 3 -> draft.setName(editText("Food name", draft.getName()));
            case 4 -> {
                Double quantity = readQuantity(null);
                if (quantity != null
                        && confirmField("Available quantity", quantity.toString())) {
                    draft.setQuantity(quantity);
                }
            }
            case 5 -> {
                String unit = readFoodUnit();
                if (unit != null) draft.setUnit(unit);
            }
            case 6 -> {
                String expiry = readExpirationDate();
                if (expiry != null && confirmField("Expiration date", expiry)) {
                    draft.setExpirationDate(expiry);
                }
            }
            default -> { }
        }

        return draft;
    }

    // Requests (menu 4): DonationManager supplies stock choices. RecipientManager stores demand.
    private void showRequests(List<FoodRequest> requests) {
        if (requests.isEmpty()) {
            System.out.println("  No food requests recorded.");
        }

        for (FoodRequest request : requests) {
            request.displayInfo();
        }
    }

    private void createRequest() {
        List<DonationManager.AvailableFood> available = donations.getAvailableFood();
        if (available.isEmpty()) {
            System.out.println("  No eligible food is available to request.");
            return;
        }

        int recipientId = selectOrganization(recipients.getRecipients(), "Recipient");
        if (recipientId == 0) return;

        DonationManager.AvailableFood food = selectFood(available);
        if (food == null) return;

        printSubheading("Request quantity");
        Double quantity = readQuantity(food.quantity());
        if (quantity == null) return;

        FoodRequest request = recipients.createRequest(
                recipientId, food.name(), quantity, food.unit());
        System.out.println("  Created Food Request ID " + request.getId()
                + " (request order " + request.getRequestOrder() + ").");
    }

    private void updateRequest(FoodRequest request) {
        if (request.hasAllocations()) {
            System.out.println("  " + FoodRequest.EDIT_LOCK_MESSAGE);
            return;
        }

        List<DonationManager.AvailableFood> available = donations.getAvailableFood();
        Recipient recipient = request.getRecipient();
        String name = request.getFoodName();
        String unit = request.getUnit();
        double quantity = request.getQuantity();

        while (true) {
            showUpdateMenu("Food Request", request.getId(),
                    "1. " + organizationSummary(recipient, "Recipient")
                    + "\n2. Food: " + name + " (" + unit + ")"
                    + "\n3. Quantity: " + quantity + " " + unit);

            switch (readUpdateChoice(3)) {
                case SAVE_UPDATE -> {
                    recipients.updateRequest(request.getId(), recipient.getId(), name, quantity,
                            unit);
                    System.out.println("  Updated Food Request ID " + request.getId() + ".");
                    return;
                }
                case 1 -> {
                    int recipientId = selectOrganization(recipients.getRecipients(), "Recipient");
                    if (recipientId != 0
                            && confirmField("Recipient ID", Integer.toString(recipientId))) {
                        recipient = recipients.findRecipient(recipientId);
                    }
                }
                case 2 -> {
                    DonationManager.AvailableFood food =
                            selectRequestReplacement(available, name, unit, quantity);
                    if (food != null) {
                        name = food.name();
                        unit = food.unit();
                    }
                }
                case 3 -> {
                    BigDecimal limit = requestQuantityLimit(available, request, name, unit);
                    Double replacement = readQuantity(limit);
                    if (replacement != null
                            && confirmField("Quantity", replacement + " " + unit)) {
                        quantity = replacement;
                    }
                }
                case BACK -> {
                    return;
                }
                default -> { }
            }
        }
    }

    private DonationManager.AvailableFood selectRequestReplacement(
            List<DonationManager.AvailableFood> available, String name, String unit,
            double quantity) {
        DonationManager.AvailableFood food = selectFood(available);
        if (food == null || FoodItem.stockKey(name, unit).equals(food.stockKey())) {
            return null;
        }

        if (BigDecimal.valueOf(quantity).compareTo(food.quantity()) > 0) {
            System.out.println("  Only " + formatQuantity(food.quantity()) + " " + food.unit()
                    + " available. Reduce the requested quantity before changing food.");
            return null;
        }

        if (confirmField("Food", food.name() + " (" + food.unit() + ")")) {
            return food;
        }

        return null;
    }

    private BigDecimal requestQuantityLimit(List<DonationManager.AvailableFood> available,
            FoodRequest original, String name, String unit) {
        // Existing demand may be retained or reduced after its original stock falls.
        List<String> key = FoodItem.stockKey(name, unit);
        BigDecimal maximum = BigDecimal.ZERO;

        if (key.equals(original.getStockKey())) {
            maximum = BigDecimal.valueOf(original.getQuantity());
        }

        for (DonationManager.AvailableFood food : available) {
            if (key.equals(food.stockKey())) {
                return maximum.max(food.quantity());
            }
        }

        return maximum;
    }

    private DonationManager.AvailableFood selectFood(List<DonationManager.AvailableFood> available) {
        if (available.isEmpty()) {
            System.out.println("  No eligible food is currently available.");
            return null;
        }

        printSubheading("Available food");
        for (int i = 0; i < available.size(); i++) {
            DonationManager.AvailableFood food = available.get(i);
            System.out.println("  " + (i + 1) + ". " + food.name() + " | "
                    + formatQuantity(food.quantity()) + " " + food.unit() + " available");
        }

        printBackOption();
        int choice = readChoice("Select a food number", available.size());
        if (choice == 0) return null;

        return available.get(choice - 1);
    }

    // Record selection: the menus show summaries before asking for a manager-assigned ID.
    private int selectOrganization(List<? extends User> records, String label) {
        return selectRecord(label + " records", label, records, User::getId,
                record -> organizationSummary(record, label));
    }

    private int selectDonation(List<Donation> records) {
        return selectRecord("Donation records", "Donation", records, Donation::getId,
                this::donationSummary);
    }

    private int selectRequest(List<FoodRequest> records) {
        return selectRecord("Food request records", "Food Request", records, FoodRequest::getId,
                this::requestSummary);
    }

    // The three menus above differ only in their title, ID, and summary row.
    private <T> int selectRecord(String heading, String label, List<? extends T> records,
            ToIntFunction<T> idOf, Function<T, String> summaryOf) {
        printSubheading(heading);
        List<Integer> ids = new ArrayList<>();

        for (T record : records) {
            ids.add(idOf.applyAsInt(record));
            System.out.println("  " + summaryOf.apply(record));
        }

        return readRecordId(label, ids);
    }

    private int readRecordId(String label, List<Integer> ids) {
        if (ids.isEmpty()) {
            System.out.println("  No " + label.toLowerCase(Locale.ROOT)
                    + " records to select. Create a record first.");
            return 0;
        }

        printBackOption();
        while (true) {
            int id = readWholeNumber(label + " ID");
            if (id == 0 || ids.contains(id)) {
                return id;
            }

            System.out.println(label + " ID " + id + " is not listed. Enter an existing " + label
                    + " ID or 0 to go back.");
        }
    }

    private String organizationSummary(User organization, String label) {
        String summary = label + " ID " + organization.getId() + " | " + organization.getUserName()
                + " | " + organization.getRole();

        if (organization instanceof Recipient recipient) {
            return summary + " | Contact person: " + recipient.getContactPerson();
        }

        return summary;
    }

    private String donationSummary(Donation donation) {
        FoodItem food = donation.getFoodItem();

        return "Donation ID " + donation.getId() + " | " + food.getName() + " | "
                + donation.getAvailableQuantity() + " " + food.getUnit()
                + " | Expires " + food.getExpirationDate()
                + " | Donor ID " + donation.getDonor().getId()
                + " (" + donation.getDonor().getUserName() + ")";
    }

    private String requestSummary(FoodRequest request) {
        Recipient recipient = request.getRecipient();

        return "Food Request ID " + request.getId() + " | Recipient ID " + recipient.getId() + " ("
                + recipient.getUserName() + ") | " + request.getFoodName()
                + " | " + request.getRemainingQuantity()
                + " " + request.getUnit() + " remaining | "
                + FoodItem.formatDate(request.getRequestDate())
                + " | Request order " + request.getRequestOrder();
    }

    // Results (menus 5 and 6): MatchingEngine returns new distributions. SortingManager orders copies.
    private void showMatches(List<Distribution> distributions) {
        printHeading("Matching results");
        if (distributions.isEmpty()) {
            System.out.println("  No new distributions.");
            System.out.println("  A match needs available, unexpired stock and an");
            System.out.println("  outstanding request for the same food and unit.");
            return;
        }

        System.out.println("  New distributions: " + distributions.size());
        for (Distribution distribution : distributions) {
            distribution.displayInfo();
        }
    }

    private void showSortedViews() {
        printHeading("Sorted views");
        System.out.println("  1. Donations by expiration date, then food name\n"
                + "  2. Food requests by request date, then request order");
        printBackOption();
        int view = readChoice("Select a sorted view", 2);

        if (view == 1) {
            List<Donation> records = donations.getDonations();
            if (records.isEmpty()) {
                System.out.println("  No records to sort.");
                return;
            }

            printSubheading("Before sorting (entry order)");
            printDonationSummaries(records);

            printSubheading("After sorting");
            printDonationSummaries(sorting.sortDonationsByExpiry(records));
        } else if (view == 2) {
            List<FoodRequest> records = recipients.getRequests();
            if (records.isEmpty()) {
                System.out.println("  No records to sort.");
                return;
            }

            printSubheading("Before sorting (entry order)");
            printRequestSummaries(records);

            printSubheading("After sorting");
            printRequestSummaries(sorting.sortRequestsByDate(records));
        }
    }

    private void printDonationSummaries(List<Donation> donations) {
        for (Donation donation : donations) {
            System.out.println("  " + donationSummary(donation));
        }
    }

    private void printRequestSummaries(List<FoodRequest> requests) {
        for (FoodRequest request : requests) {
            System.out.println("  " + requestSummary(request));
        }
    }

    // Shared screen formatting and field editing for the record menus.
    private void printHeading(String title) {
        System.out.println("\n=== REFOOD | " + title + " ===");
        System.out.println(DIVIDER);
    }

    private void printSubheading(String title) {
        System.out.println("\n  --- " + title + " ---");
    }

    private void printBackOption() {
        System.out.println(DIVIDER);
        System.out.println("  0. Back");
    }

    private void showUpdateMenu(String label, int id, String fields) {
        printHeading("Update " + label);
        System.out.println("  " + label + " ID: " + id);
        System.out.println("  " + fields.replace("\n", "\n  "));
        System.out.println(DIVIDER);
        System.out.println("  " + SAVE_UPDATE
                + ". Save changes\n  0. Back (discard unsaved changes)");
    }

    private int readUpdateChoice(int fieldCount) {
        while (true) {
            int field = readWholeNumber("Select an update option");
            if (field == BACK) {
                System.out.println("  Update cancelled. Draft changes discarded.");
                return field;
            }

            if (field == SAVE_UPDATE || (field >= 1 && field <= fieldCount)) {
                return field;
            }

            System.out.println("  Choose a field, " + SAVE_UPDATE + " to save, or 0 to go back.");
        }
    }

    private String editText(String label, String current) {
        String replacement = readText("New " + label.toLowerCase(Locale.ROOT));
        if (replacement != null && confirmField(label, replacement)) {
            return replacement;
        }

        return current;
    }

    private String editContact(String current) {
        String replacement = readContact("New contact number");
        if (replacement != null && confirmField("Contact number", replacement)) {
            return replacement;
        }

        return current;
    }

    private boolean confirmField(String label, String value) {
        if (confirm("Set " + label + " to " + value)) {
            System.out.println("  Change staged. Select " + SAVE_UPDATE
                    + " to save or 0 to discard.");
            return true;
        }

        return false;
    }

    private boolean confirm(String action) {
        while (true) {
            System.out.print("  " + action + "? (YES / NO / 0 to go back): ");
            String answer = input.nextLine().trim();
            if (answer.equalsIgnoreCase("YES")) {
                return true;
            }

            if (answer.equalsIgnoreCase("NO") || answer.equals("0")) {
                System.out.println("  Cancelled.");
                return false;
            }

            System.out.println("  Enter YES to confirm, or NO or 0 to go back.");
        }
    }

    // Shared form input: every record menu uses these checks for text, numbers and dates.
    // Read full lines so names can contain spaces and contacts retain leading zeros.
    private String readText(String label) {
        while (true) {
            System.out.print("  " + label + ": ");
            String value = input.nextLine().trim();
            if (value.equals("0")) {
                return null;
            }
            if (!value.isEmpty()) {
                return value;
            }

            System.out.println("  Enter a value or 0 to go back.");
        }
    }

    // Contact numbers keep their leading zeros, so they stay text. Digits and separators only.
    private String readContact(String label) {
        while (true) {
            String value = readText(label);
            if (value == null || User.isValidContact(value)) {
                return value;
            }

            System.out.println("  " + User.CONTACT_FORMAT_MESSAGE);
        }
    }

    private String readFoodUnit() {
        while (true) {
            String value = readText("Unit (kg, g, L, mL, pieces, packs, boxes, cans, bottles, bags)");
            if (value == null) return null;
            try {
                return FoodItem.normalizeUnit(value);
            } catch (IllegalArgumentException error) {
                System.out.println("  " + error.getMessage());
            }
        }
    }

    private int readChoice(String prompt, int maximum) {
        while (true) {
            int choice = readWholeNumber(prompt);
            if (choice >= 0 && choice <= maximum) {
                return choice;
            }
            System.out.println("  Choose a listed number from 0 to " + maximum + ".");
        }
    }

    private int readWholeNumber(String prompt) {
        while (true) {
            System.out.print("  " + prompt + ": ");
            Integer number = parseWholeNumber(input.nextLine().trim());
            if (number != null) {
                return number;
            }

            System.out.println("  Enter a whole number.");
        }
    }

    private Integer parseWholeNumber(String value) {
        try {
            return Integer.valueOf(value);
        } catch (NumberFormatException error) {
            return null; // Malformed numbers and values outside the int range are invalid input.
        }
    }

    private Double readQuantity(BigDecimal maximum) {
        while (true) {
            String value = readText("Quantity (e.g., 5 or 2.5)");
            if (value == null) return null;

            try {
                BigDecimal amount = new BigDecimal(value);
                double quantity = amount.doubleValue();

                if (!Double.isFinite(quantity) || quantity <= 0) {
                    System.out.println("  Enter a positive, finite quantity.");
                    continue;
                }

                // A decimal can round when converted to the double stored in the record.
                BigDecimal storedAmount = BigDecimal.valueOf(quantity);
                if (maximum != null && amount.max(storedAmount).compareTo(maximum) > 0) {
                    System.out.println("  Maximum quantity is " + formatQuantity(maximum) + ".");
                } else {
                    return quantity;
                }
            } catch (NumberFormatException error) {
                System.out.println("  Enter a positive number such as 5 or 2.5.");
            }
        }
    }

    private String formatQuantity(BigDecimal quantity) {
        return quantity.stripTrailingZeros().toPlainString();
    }

    private String readExpirationDate() {
        while (true) {
            String value = readText("Expiration date (MM/DD/YYYY, e.g., 05/17/2028)");
            if (value == null) return null;

            try {
                LocalDate expiry = FoodItem.parseExpirationDate(value);
                if (!expiry.isBefore(LocalDate.now())) {
                    return FoodItem.formatDate(expiry);
                }

                System.out.println("  That date has passed. Enter today's date or a future date.");
            } catch (IllegalArgumentException error) {
                System.out.println("  " + error.getMessage());
            }
        }
    }
}
