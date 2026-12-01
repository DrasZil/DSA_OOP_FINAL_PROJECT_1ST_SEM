import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.NoSuchElementException;
import java.util.Scanner;
import java.util.Set;

/** Runs the REFOOD menus and translates console input into manager operations. */
public class Main {

    private static final String DIVIDER = "  ------------------------------";
    private static final int BACK = 0;
    private static final int SAVE_UPDATE = 9;

    public static void main(String[] args) {
        try (Scanner input = new Scanner(System.in)) {
            runMenu(input);
        } catch (NoSuchElementException endOfInput) {
            System.out.println("  Input closed. Exiting REFOOD.");
        }
    }

    private static void runMenu(Scanner input) {
        // These managers keep the same records throughout a session.
        DonationManager donations = new DonationManager();
        RecipientManager recipients = new RecipientManager();
        MatchingEngine matching = new MatchingEngine();
        SortingManager sorting = new SortingManager();
        ReportManager reports = new ReportManager();

        while (true) {
            System.out.println("\n=== REFOOD | Main menu ===");
            System.out.println(DIVIDER);
            System.out.println("  1. Donors\n  2. Recipients\n  3. Donations\n  4. Food requests"
                    + "\n  5. Match donations to requests\n  6. Sorted views"
                    + "\n  7. Summary report");
            System.out.println(DIVIDER);
            System.out.println("  0. Exit");

            int menu = readChoice(input, "Select a menu option", 7);

            switch (menu) {
                case 0:
                    return;

                case 5:
                    showMatches(matching.matchDonations(donations, recipients));
                    break;

                case 6:
                    showSortedViews(input, donations, recipients, sorting);
                    break;

                case 7:
                    List<Distribution> history = matching.getDistributions();
                    System.out.println("\n=== REFOOD | Summary report ===");
                    System.out.println(DIVIDER);
                    System.out.print(reports.generateSummary(donations, recipients, history));
                    reports.displayDistributions(history);
                    break;

                default:
                    runRecordMenu(input, menu, donations, recipients);
            }
        }
    }

    private static void runRecordMenu(Scanner input, int menu, DonationManager donations,
            RecipientManager recipients) {
        String[] headings = {"", "Donors", "Recipients", "Donations", "Food requests"};
        String[] entities = {"", "Donor", "Recipient", "Donation", "Food Request"};

        while (true) {
            System.out.println("\n=== REFOOD | " + headings[menu] + " ===");
            System.out.println(DIVIDER);
            System.out.println("  1. Create\n  2. List\n  3. Find by " + entities[menu]
                    + " ID\n  4. Update\n  5. Delete");
            System.out.println(DIVIDER);
            System.out.println("  0. Back");

            int action = readChoice(input, "Select an action", 5);
            if (action == 0) {
                return;
            }

            try {
                switch (menu) {
                    case 1:
                        donorAction(input, donations, action);
                        break;
                    case 2:
                        recipientAction(input, recipients, action);
                        break;
                    case 3:
                        donationAction(input, donations, action);
                        break;
                    case 4:
                        requestAction(input, recipients, donations, action);
                        break;
                }

                System.out.println();
            } catch (IllegalArgumentException error) {
                System.out.println("  " + error.getMessage());
            }
        }
    }

    private static void donorAction(Scanner input, DonationManager manager, int action) {
        if (action == 1) {
            createDonor(input, manager);
            return;
        }

        if (action == 2) {
            System.out.println("  --- Donor directory ---\n");
            manager.displayDonors();
            return;
        }

        int donorId = selectOrganization(input, manager.getDonors(), "Donor");
        if (donorId == 0) {
            return;
        }

        Donor donor = manager.findDonor(donorId);
        donor.displayInfo();

        if (action == 4) {
            updateDonor(input, manager, donor);
        } else if (action == 5 && confirm(input, "Delete Donor ID " + donorId)) {
            manager.deleteDonor(donorId);
            System.out.println("  Deleted Donor ID " + donorId + ".");
        }
    }

    private static void createDonor(Scanner input, DonationManager manager) {
        System.out.println("  --- Register donor ---");
        showFormBackHint();
        Set<Donor.Category> categories = readCategories(input);
        if (categories.isEmpty()) {
            return;
        }

        String name = readText(input, "Organization name (e.g., Market Hub)");
        if (name == null) {
            return;
        }

        String contact = readText(input, "Contact number (e.g., 09171234567)");
        if (contact != null) {
            Donor donor = manager.registerDonor(name, contact, categories);
            System.out.println("  Registered Donor ID " + donor.getId() + ".");
        }
    }

    private static void updateDonor(Scanner input, DonationManager manager, Donor donor) {
        showFormBackHint();

        // Keep field changes in local variables until the user chooses Save.
        String name = donor.getUserName();
        String contact = donor.getContact();
        Set<Donor.Category> categories = donor.getCategories();

        while (true) {
            showUpdateMenu("Donor", donor.getId(), "1. Organization name: " + name
                    + "\n2. Contact number: " + contact
                    + "\n3. Categories: " + Donor.describeCategories(categories));

            switch (readUpdateChoice(input, 3)) {
                case SAVE_UPDATE:
                    try {
                        manager.updateDonor(donor.getId(), name, contact, categories);
                        System.out.println("  Updated Donor ID " + donor.getId() + ".");
                        return;
                    } catch (IllegalArgumentException error) {
                        System.out.println("  " + error.getMessage());
                    }
                    break;

                case 1:
                    name = editText(input, "Organization name", name);
                    break;

                case 2:
                    contact = editText(input, "Contact number", contact);
                    break;

                case 3:
                    Set<Donor.Category> replacement = readCategories(input);
                    if (!replacement.isEmpty()
                            && confirmField(input, "Categories",
                                    Donor.describeCategories(replacement))) {
                        categories = replacement;
                    }
                    break;

                case BACK:
                    return;
            }
        }
    }

    private static void recipientAction(Scanner input, RecipientManager manager, int action) {
        if (action == 1) {
            createRecipient(input, manager);
            return;
        }

        if (action == 2) {
            System.out.println("  --- Recipient directory ---");
            System.out.println();
            manager.displayRecipients();
            return;
        }

        int recipientId = selectOrganization(input, manager.getRecipients(), "Recipient");
        if (recipientId == 0) {
            return;
        }

        Recipient recipient = manager.findRecipient(recipientId);
        recipient.displayInfo();

        if (action == 4) {
            updateRecipient(input, manager, recipient);
        } else if (action == 5 && confirm(input, "Delete Recipient ID " + recipientId)) {
            manager.deleteRecipient(recipientId);
            System.out.println("  Deleted Recipient ID " + recipientId + ".");
        }
    }

    private static void createRecipient(Scanner input, RecipientManager manager) {
        System.out.println("  --- Register recipient ---");
        System.out.println("  1. Community pantry\n  2. Charity organization");
        System.out.println(DIVIDER);
        System.out.println("  0. Back");
        int type = readChoice(input, "Select recipient type", 2);
        if (type == 0) {
            return;
        }

        showFormBackHint();
        String name = readText(input, "Organization name (e.g., Riverside Pantry)");
        if (name == null) {
            return;
        }

        String contact = readText(input, "Contact number (e.g., 09171234567)");
        if (contact == null) {
            return;
        }

        String contactPerson = readText(input, "Contact person (e.g., Ana Reyes)");
        if (contactPerson != null) {
            Recipient recipient = manager.registerRecipient(type, name, contact, contactPerson);
            System.out.println("  Registered Recipient ID " + recipient.getId() + ".");
        }
    }

    private static void updateRecipient(Scanner input, RecipientManager manager,
            Recipient recipient) {
        showFormBackHint();
        String name = recipient.getUserName();
        String contact = recipient.getContact();
        String contactPerson = recipient.getContactPerson();

        while (true) {
            showUpdateMenu("Recipient", recipient.getId(), "1. Organization name: " + name
                    + "\n2. Contact number: " + contact + "\n3. Contact person: " + contactPerson);

            switch (readUpdateChoice(input, 3)) {
                case SAVE_UPDATE:
                    try {
                        manager.updateRecipient(recipient.getId(), name, contact, contactPerson);
                        System.out.println("  Updated Recipient ID " + recipient.getId() + ".");
                        return;
                    } catch (IllegalArgumentException error) {
                        System.out.println("  " + error.getMessage());
                    }
                    break;

                case 1:
                    name = editText(input, "Organization name", name);
                    break;

                case 2:
                    contact = editText(input, "Contact number", contact);
                    break;

                case 3:
                    contactPerson = editText(input, "Contact person", contactPerson);
                    break;

                case BACK:
                    return;
            }
        }
    }

    private static void donationAction(Scanner input, DonationManager manager, int action) {
        if (action == 1) {
            createDonation(input, manager);
            return;
        }

        if (action == 2) {
            System.out.println("  --- Donation batches ---");
            System.out.println();
            manager.displayDonations();
            return;
        }

        int donationId = selectDonation(input, manager.getDonations());
        if (donationId == 0) {
            return;
        }

        Donation donation = manager.findDonation(donationId);
        donation.displayInfo();

        if (action == 4) {
            updateDonation(input, manager, donation);
        } else if (action == 5 && confirm(input, "Delete Donation ID " + donationId)) {
            manager.deleteDonation(donationId);
            System.out.println("  Deleted Donation ID " + donationId + ".");
        }
    }

    private static void createDonation(Scanner input, DonationManager manager) {
        int donorId = selectOrganization(input, manager.getDonors(), "Donor");
        if (donorId == 0) {
            return;
        }

        FoodItem food = readFoodBatch(input);
        if (food != null) {
            Donation donation = manager.createDonation(donorId, food);
            System.out.println("  Created Donation ID " + donation.getId() + ".");
        }
    }

    private static FoodItem readFoodBatch(Scanner input) {
        int type = readFoodType(input);
        if (type == 0) {
            return null;
        }

        System.out.println("  --- Record donation ---");
        showFormBackHint();
        String name = readText(input, "Food name (e.g., Bread)");
        if (name == null) {
            return null;
        }

        Double quantity = readQuantity(input, null);
        if (quantity == null) {
            return null;
        }

        String unit = readText(input, "Unit (e.g., kg or pieces)");
        if (unit == null) {
            return null;
        }

        String expiry = readExpirationDate(input);
        if (expiry == null) {
            return null;
        }

        return makeFoodBatch(type, name, quantity, unit, expiry);
    }

    private static int readFoodType(Scanner input) {
        System.out.println("  --- Food type ---");
        System.out.println("  1. Perishable\n  2. Non-perishable");
        System.out.println(DIVIDER);
        System.out.println("  0. Back");
        return readChoice(input, "Select food type", 2);
    }

    private static FoodItem makeFoodBatch(int type, String name, double quantity, String unit,
            String expiry) {
        if (type == 1) {
            return new PerishableFood(name, quantity, unit, expiry);
        }

        return new NonPerishableFood(name, quantity, unit, expiry);
    }

    private static void updateDonation(Scanner input, DonationManager manager, Donation donation) {
        showFormBackHint();
        Donor donor = donation.getDonor();
        FoodItem currentFood = donation.getFoodItem();
        int type = 2;
        if (currentFood instanceof PerishableFood) {
            type = 1;
        }

        // Edit a separate batch so a cancellation never changes live stock.
        FoodItem draft = makeFoodBatch(type, currentFood.getName(), currentFood.getQuantity(),
                currentFood.getUnit(), currentFood.getExpirationDate());

        while (true) {
            showUpdateMenu("Donation", donation.getId(), "1. " + organizationSummary(donor, "Donor")
                    + "\n2. Food type: " + draft.getFoodType()
                    + "\n3. Food name: " + draft.getName()
                    + "\n4. Available quantity: " + draft.getQuantity()
                    + "\n5. Unit: " + draft.getUnit()
                    + "\n6. Expiration date: " + draft.getExpirationDate());

            int field = readUpdateChoice(input, 6);
            if (field == BACK) {
                return;
            }

            if (field == SAVE_UPDATE) {
                try {
                    manager.updateDonation(donation.getId(), donor.getId(), draft);
                    System.out.println("  Updated Donation ID " + donation.getId() + ".");
                    return;
                } catch (IllegalArgumentException error) {
                    System.out.println("  " + error.getMessage());
                    continue;
                }
            }

            if (field == 1) {
                int donorId = selectOrganization(input, manager.getDonors(), "Donor");
                if (donorId != 0 && confirmField(input, "Donor ID", Integer.toString(donorId))) {
                    donor = manager.findDonor(donorId);
                }
            } else {
                draft = editDonationFood(input, draft, field);
            }
        }
    }

    private static FoodItem editDonationFood(Scanner input, FoodItem draft, int field) {
        switch (field) {
            case 2:
                int type = readFoodType(input);
                if (type != 0) {
                    FoodItem replacement = makeFoodBatch(type, draft.getName(), draft.getQuantity(),
                            draft.getUnit(), draft.getExpirationDate());
                    if (confirmField(input, "Food type", replacement.getFoodType())) {
                        return replacement;
                    }
                }
                break;

            case 3:
                draft.setName(editText(input, "Food name", draft.getName()));
                break;

            case 4:
                Double quantity = readQuantity(input, null);
                if (quantity != null
                        && confirmField(input, "Available quantity", quantity.toString())) {
                    draft.setQuantity(quantity);
                }
                break;

            case 5:
                draft.setUnit(editText(input, "Unit", draft.getUnit()));
                break;

            case 6:
                String expiry = readExpirationDate(input);
                if (expiry != null && confirmField(input, "Expiration date", expiry)) {
                    draft.setExpirationDate(expiry);
                }
                break;
        }

        return draft;
    }

    private static void requestAction(Scanner input, RecipientManager manager,
            DonationManager donations, int action) {
        if (action == 1) {
            createRequest(input, manager, donations);
            return;
        }

        if (action == 2) {
            System.out.println("  --- Food requests ---");
            showRequests(manager.getRequests());
            return;
        }

        int requestId = selectRequest(input, manager.getRequests());
        if (requestId == 0) {
            return;
        }

        FoodRequest request = manager.findRequest(requestId);
        request.displayInfo();

        if (action == 4) {
            updateRequest(input, manager, donations, request);
        } else if (action == 5 && confirm(input, "Delete Food Request ID " + requestId)) {
            manager.deleteRequest(requestId);
            System.out.println("  Deleted Food Request ID " + requestId + ".");
        }
    }

    private static void showRequests(List<FoodRequest> requests) {
        if (requests.isEmpty()) {
            System.out.println("  No food requests recorded.");
        }

        for (FoodRequest request : requests) {
            request.displayInfo();
        }
    }

    private static void createRequest(Scanner input, RecipientManager manager,
            DonationManager donations) {
        List<DonationManager.AvailableFood> available = donations.getAvailableFood();
        if (available.isEmpty()) {
            System.out.println("  No eligible food is available to request.");
            return;
        }

        int recipientId = selectOrganization(input, manager.getRecipients(), "Recipient");
        if (recipientId == 0) {
            return;
        }

        DonationManager.AvailableFood food = selectFood(input, available);
        if (food == null) {
            return;
        }

        System.out.println("  --- Request quantity ---");
        showFormBackHint();
        Double quantity = readQuantity(input, food.quantity());
        if (quantity != null) {
            FoodRequest request = manager.createRequest(
                    recipientId, food.name(), quantity, food.unit());
            System.out.println("  Created Food Request ID " + request.getId() + ".");
        }
    }

    private static void updateRequest(Scanner input, RecipientManager manager,
            DonationManager donations, FoodRequest request) {
        if (request.hasAllocations()) {
            System.out.println(
                    "  This food request has already received food and cannot be edited.");
            return;
        }

        List<DonationManager.AvailableFood> available = donations.getAvailableFood();
        showFormBackHint();
        Recipient recipient = request.getRecipient();
        String name = request.getFoodName();
        String unit = request.getUnit();
        double quantity = request.getQuantity();

        while (true) {
            showUpdateMenu("Food Request", request.getId(),
                    "1. " + organizationSummary(recipient, "Recipient")
                    + "\n2. Food: " + name + " (" + unit + ")"
                    + "\n3. Quantity: " + quantity + " " + unit);

            switch (readUpdateChoice(input, 3)) {
                case SAVE_UPDATE:
                    manager.updateRequest(request.getId(), recipient.getId(), name, quantity, unit);
                    System.out.println("  Updated Food Request ID " + request.getId() + ".");
                    return;

                case 1:
                    int recipientId = selectOrganization(
                            input, manager.getRecipients(), "Recipient");
                    if (recipientId != 0
                            && confirmField(input, "Recipient ID", Integer.toString(recipientId))) {
                        recipient = manager.findRecipient(recipientId);
                    }
                    break;

                case 2:
                    DonationManager.AvailableFood food = selectRequestReplacement(
                            input, available, name, unit, quantity);
                    if (food != null) {
                        name = food.name();
                        unit = food.unit();
                    }
                    break;

                case 3:
                    BigDecimal limit = requestQuantityLimit(available, request, name, unit);
                    Double replacement = readQuantity(input, limit);
                    if (replacement != null
                            && confirmField(input, "Quantity", replacement + " " + unit)) {
                        quantity = replacement;
                    }
                    break;

                case BACK:
                    return;
            }
        }
    }

    private static DonationManager.AvailableFood selectRequestReplacement(Scanner input,
            List<DonationManager.AvailableFood> available, String name, String unit,
            double quantity) {
        DonationManager.AvailableFood food = selectFood(input, available);
        if (food == null
                || FoodItem.stockKey(name, unit).equals(
                        FoodItem.stockKey(food.name(), food.unit()))) {
            return null;
        }

        if (BigDecimal.valueOf(quantity).compareTo(food.quantity()) > 0) {
            System.out.println("  Only " + formatQuantity(food.quantity()) + " " + food.unit()
                    + " available. Reduce the requested quantity before changing food.");
            return null;
        }

        if (confirmField(input, "Food", food.name() + " (" + food.unit() + ")")) {
            return food;
        }

        return null;
    }

    private static BigDecimal requestQuantityLimit(List<DonationManager.AvailableFood> available,
            FoodRequest original, String name, String unit) {
        // Existing demand may be retained or reduced after its original stock falls.
        List<String> key = FoodItem.stockKey(name, unit);
        BigDecimal maximum = BigDecimal.ZERO;

        if (key.equals(FoodItem.stockKey(original.getFoodName(), original.getUnit()))) {
            maximum = BigDecimal.valueOf(original.getQuantity());
        }

        for (DonationManager.AvailableFood food : available) {
            if (key.equals(FoodItem.stockKey(food.name(), food.unit()))) {
                return maximum.max(food.quantity());
            }
        }

        return maximum;
    }

    private static DonationManager.AvailableFood selectFood(Scanner input,
            List<DonationManager.AvailableFood> available) {
        if (available.isEmpty()) {
            System.out.println("  No eligible food is currently available.");
            return null;
        }

        System.out.println("  --- Available food ---");
        for (int i = 0; i < available.size(); i++) {
            DonationManager.AvailableFood food = available.get(i);
            System.out.println("  " + (i + 1) + ". " + food.name() + " | "
                    + formatQuantity(food.quantity()) + " " + food.unit() + " available");
        }

        System.out.println(DIVIDER);
        System.out.println("  0. Back");
        int choice = readChoice(input, "Select a food number", available.size());
        if (choice == 0) {
            return null;
        }

        return available.get(choice - 1);
    }

    private static int selectOrganization(Scanner input, List<? extends User> records,
            String label) {
        System.out.println("  --- " + label + " records ---");
        List<Integer> ids = new ArrayList<>();

        for (User record : records) {
            ids.add(record.getId());
            System.out.println("  " + organizationSummary(record, label));
        }

        return readRecordId(input, label, ids);
    }

    private static int selectDonation(Scanner input, List<Donation> records) {
        System.out.println("  --- Donation records ---");
        List<Integer> ids = new ArrayList<>();

        for (Donation donation : records) {
            ids.add(donation.getId());
            System.out.println("  " + donationSummary(donation));
        }

        return readRecordId(input, "Donation", ids);
    }

    private static int selectRequest(Scanner input, List<FoodRequest> records) {
        System.out.println("  --- Food request records ---");
        List<Integer> ids = new ArrayList<>();

        for (FoodRequest request : records) {
            ids.add(request.getId());
            System.out.println("  " + requestSummary(request));
        }

        return readRecordId(input, "Food Request", ids);
    }

    private static int readRecordId(Scanner input, String label, List<Integer> ids) {
        if (ids.isEmpty()) {
            System.out.println("  No " + label.toLowerCase(Locale.ROOT)
                    + " records to select. Create a record first.");
            return 0;
        }

        System.out.println(DIVIDER);
        System.out.println("  0. Back");
        while (true) {
            int id = readWholeNumber(input, label + " ID");
            if (id == 0 || ids.contains(id)) {
                return id;
            }

            System.out.println(label + " ID " + id + " is not listed. Enter an existing " + label
                    + " ID or 0 to go back.");
        }
    }

    private static String organizationSummary(User organization, String label) {
        String summary = label + " ID " + organization.getId() + " | " + organization.getUserName()
                + " | " + organization.getRole();

        if (organization instanceof Recipient recipient) {
            return summary + " | Contact person: " + recipient.getContactPerson();
        }

        return summary;
    }

    private static String donationSummary(Donation donation) {
        FoodItem food = donation.getFoodItem();

        return "Donation ID " + donation.getId() + " | " + food.getName() + " | "
                + donation.getAvailableQuantity() + " " + food.getUnit()
                + " | Expires " + food.getExpirationDate()
                + " | Donor ID " + donation.getDonor().getId()
                + " (" + donation.getDonor().getUserName() + ")";
    }

    private static String requestSummary(FoodRequest request) {
        Recipient recipient = request.getRecipient();

        return "Food Request ID " + request.getId() + " | Recipient ID " + recipient.getId() + " ("
                + recipient.getUserName() + ") | " + request.getFoodName()
                + " | " + request.getRemainingQuantity()
                + " " + request.getUnit() + " remaining | "
                + FoodItem.formatDate(request.getRequestDate());
    }

    private static void showMatches(List<Distribution> distributions) {
        System.out.println("\n=== REFOOD | Matching results ===");
        System.out.println(DIVIDER);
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

    private static void showSortedViews(Scanner input, DonationManager donations,
            RecipientManager recipients, SortingManager sortingManager) {
        System.out.println("\n=== REFOOD | Sorted views ===");
        System.out.println(DIVIDER);
        System.out.println("  1. Donations by expiration date, then food name\n"
                + "  2. Food requests by request date, then ID");
        System.out.println(DIVIDER);
        System.out.println("  0. Back");
        int view = readChoice(input, "Select a sorted view", 2);

        if (view == 1) {
            List<Donation> records = donations.getDonations();
            if (records.isEmpty()) {
                System.out.println("  No records to sort.");
                return;
            }

            System.out.println("  --- Before sorting (entry order) ---");
            printDonationSummaries(records);
            System.out.println();

            System.out.println("  --- After sorting ---");
            printDonationSummaries(sortingManager.sortDonationsByExpiry(records));
        } else if (view == 2) {
            List<FoodRequest> records = recipients.getRequests();
            if (records.isEmpty()) {
                System.out.println("  No records to sort.");
                return;
            }

            System.out.println("  --- Before sorting (entry order) ---");
            printRequestSummaries(records);

            System.out.println("  --- After sorting ---");
            printRequestSummaries(sortingManager.sortRequestsByDate(records));
        }
    }

    private static void printDonationSummaries(List<Donation> donations) {
        for (Donation donation : donations) {
            System.out.println("  " + donationSummary(donation));
        }
    }

    private static void printRequestSummaries(List<FoodRequest> requests) {
        for (FoodRequest request : requests) {
            System.out.println("  " + requestSummary(request));
        }
    }

    private static void showUpdateMenu(String label, int id, String fields) {
        System.out.println("\n=== REFOOD | Update " + label + " ===");
        System.out.println(DIVIDER);
        System.out.println("  " + label + " ID: " + id);
        System.out.println("  " + fields.replace("\n", "\n  "));
        System.out.println(DIVIDER);
        System.out.println("  " + SAVE_UPDATE
                + ". Save changes\n  0. Back (discard unsaved changes)");
    }

    private static int readUpdateChoice(Scanner input, int fieldCount) {
        while (true) {
            int field = readWholeNumber(input, "Select an update option");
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

    private static String editText(Scanner input, String label, String current) {
        String replacement = readText(input, "New " + label.toLowerCase(Locale.ROOT));
        if (replacement != null && confirmField(input, label, replacement)) {
            return replacement;
        }

        return current;
    }

    private static boolean confirmField(Scanner input, String label, String value) {
        if (confirm(input, "Set " + label + " to " + value)) {
            System.out.println("  Change staged. Select " + SAVE_UPDATE
                    + " to save or 0 to discard.");
            return true;
        }

        return false;
    }

    private static boolean confirm(Scanner input, String action) {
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

    private static Set<Donor.Category> readCategories(Scanner input) {
        Donor.Category[] options = Donor.Category.values();
        System.out.println("  --- Donor categories ---");
        System.out.println("  1. Bakery\n  2. Grocery\n  3. Restaurant");
        System.out.println(DIVIDER);
        System.out.println("  0. Back");

        while (true) {
            String value = readText(input, "Category numbers (e.g., 1 or 1, 2, 3)");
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

    private static void showFormBackHint() {
        System.out.println("  Enter 0 at any form field to go back.");
    }

    // Read full lines so names can contain spaces and contacts retain leading zeros.
    private static String readText(Scanner input, String label) {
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

    private static int readChoice(Scanner input, String prompt, int maximum) {
        while (true) {
            int choice = readWholeNumber(input, prompt);
            if (choice >= 0 && choice <= maximum) {
                return choice;
            }
            System.out.println("  Choose a listed number from 0 to " + maximum + ".");
        }
    }

    private static int readWholeNumber(Scanner input, String prompt) {
        while (true) {
            System.out.print("  " + prompt + ": ");
            Integer number = parseWholeNumber(input.nextLine().trim());
            if (number != null) {
                return number;
            }

            System.out.println("  Enter a whole number.");
        }
    }

    private static Integer parseWholeNumber(String value) {
        if (value.isEmpty()) {
            return null;
        }

        try {
            return Integer.valueOf(value);
        } catch (NumberFormatException error) {
            return null; // Malformed numbers and values outside the int range are invalid input.
        }
    }

    private static Double readQuantity(Scanner input, BigDecimal maximum) {
        while (true) {
            String value = readText(input, "Quantity (e.g., 5 or 2.5)");
            if (value == null) {
                return null;
            }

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

    private static String formatQuantity(BigDecimal quantity) {
        return quantity.stripTrailingZeros().toPlainString();
    }

    private static String readExpirationDate(Scanner input) {
        while (true) {
            String value = readText(input, "Expiration date (MM/DD/YYYY, e.g., 05/17/2028)");
            if (value == null) {
                return null;
            }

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
