import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.NoSuchElementException;
import java.util.Scanner;
import java.util.Set;
import java.util.function.Function;

/** Runs the REFOOD menus and translates console input into manager operations. */
public class Main {
    public static void main(String[] args) {
        // Keep the same managers when returning to the menu during a session.
        DonationManager donors = new DonationManager();
        RecipientManager recipients = new RecipientManager();
        MatchingEngine matchingEngine = new MatchingEngine();
        SortingManager sortingManager = new SortingManager();
        ReportManager reportManager = new ReportManager();

        try (Scanner input = new Scanner(System.in)) {
            while (true) {
                System.out.println("\n=== REFOOD ===\n1. Donors\n2. Recipients\n3. Donations\n4. Food requests"
                        + "\n5. Match and distribute\n6. Sorted views\n7. Reports\n0. Exit");
                int menu = choice(input, "Choice: ", 7);
                if (menu == 0) {
                    return;
                }
                if (menu == 5) {
                    List<Distribution> created = matchingEngine.matchDonations(donors, recipients);
                    if (created.isEmpty()) {
                        System.out.println("No eligible donation/request matches were found.");
                    } else {
                        System.out.println("Created " + created.size() + " distribution(s):");
                        created.forEach(Distribution::displayInfo);
                    }
                    continue;
                }
                if (menu == 6) {
                    showSortedViews(input, donors, recipients, sortingManager);
                    continue;
                }
                if (menu == 7) {
                    System.out.println(reportManager.generateSummary(
                            donors, recipients, matchingEngine.getDistributions()));
                    reportManager.displayDistributions(matchingEngine.getDistributions());
                    continue;
                }
                String heading = switch (menu) {
                    case 1 -> "Donors";
                    case 2 -> "Recipients";
                    case 3 -> "Donations";
                    default -> "Food requests";
                };
                while (true) {
                    System.out.println("\n=== " + heading + " ===");
                    System.out.println("1. Create  2. List  3. Find by ID  4. Update  5. Delete  0. Back");
                    int action = choice(input, "Choice: ", 5);
                    if (action == 0) {
                        break;
                    }
                    try {
                        switch (menu) {
                            case 1 -> donorAction(input, donors, action);
                            case 2 -> recipientAction(input, recipients, action);
                            case 3 -> donationAction(input, donors, action);
                            case 4 -> requestAction(input, recipients, donors, action);
                        }
                    } catch (IllegalArgumentException e) {
                        System.out.println(e.getMessage());
                    }
                }
            }
        } catch (NoSuchElementException endOfInput) {
            System.out.println("Input closed. Exiting REFOOD.");
        }
    }

    private static void showSortedViews(Scanner input, DonationManager donations,
            RecipientManager recipients, SortingManager sortingManager) {
        int view = choice(input, "1. Donations by expiry and food name  2. Requests by date and ID  0. Back: ", 2);
        if (view == 1) {
            List<Donation> records = donations.getDonations();
            showSortComparison(records, sortingManager.sortDonationsByExpiry(records), Main::donationSummary);
        } else if (view == 2) {
            List<FoodRequest> records = recipients.getRequests();
            showSortComparison(records, sortingManager.sortRequestsByDate(records), Main::requestSummary);
        }
    }

    private static <T> void showSortComparison(List<T> before, List<T> after, Function<T, String> summary) {
        if (before.isEmpty()) {
            System.out.println("No records to sort.");
            return;
        }
        System.out.println("Before sorting (entry order)");
        before.forEach(record -> System.out.println(summary.apply(record)));
        System.out.println("After sorting");
        after.forEach(record -> System.out.println(summary.apply(record)));
    }

    private static void donorAction(Scanner input, DonationManager manager, int action) {
        if (action == 1) {
            Set<Donor.Category> categories = readCategories(input, null);
            if (!categories.isEmpty()) {
                Donor record = manager.registerDonor(text(input, "Organization name: "),
                        text(input, "Contact number: "), categories);
                System.out.println("Registered donor ID " + record.getId());
            }
            return;
        }
        if (action == 2) {
            manager.displayDonors();
            return;
        }
        int id = selectId(input, manager.getDonors(), Main::userSummary, "Donor", null);
        if (id == 0) {
            return;
        }
        Donor donor = manager.findDonor(id);
        donor.displayInfo();
        if (action == 4) {
            Set<Donor.Category> categories = readCategories(input, donor);
            if (!categories.isEmpty()) {
                manager.updateDonor(id, editText(input, "Organization name", donor.getUserName()),
                        editText(input, "Contact number", donor.getContact()), categories);
                System.out.println("Donor updated.");
            }
        } else if (action == 5 && confirmDelete(input)) {
            manager.deleteDonor(id);
            System.out.println("Donor deleted.");
        }
    }

    private static Set<Donor.Category> readCategories(Scanner input, Donor current) {
        Donor.Category[] options = Donor.Category.values();
        System.out.println("1. Bakery  2. Grocery  3. Restaurant");
        while (true) {
            System.out.print("Categories, comma-separated (0 to cancel)"
                    + (current == null ? "" : " [" + current.getRole() + ", Enter to keep]") + ": ");
            String value = input.nextLine().trim();
            if (value.equals("0")) {
                return Set.of();
            }
            if (value.isEmpty() && current != null) {
                return current.getCategories();
            }

            Set<Donor.Category> categories = EnumSet.noneOf(Donor.Category.class);
            try {
                for (String part : value.split(",", -1)) {
                    int option = Integer.parseInt(part.trim());
                    if (option < 1 || option > options.length) {
                        throw new NumberFormatException();
                    }
                    categories.add(options[option - 1]);
                }
                return categories;
            } catch (NumberFormatException error) {
                System.out.println("Enter category numbers such as 1 or 1,2,3.");
            }
        }
    }

    private static void recipientAction(Scanner input, RecipientManager manager, int action) {
        if (action == 1) {
            int type = choice(input, "1. Community pantry  2. Charity  0. Cancel: ", 2);
            if (type != 0) {
                Recipient record = manager.registerRecipient(type, text(input, "Organization name: "),
                        text(input, "Contact number: "), text(input, "Contact person: "));
                System.out.println("Registered recipient ID " + record.getId());
            }
            return;
        }
        if (action == 2) {
            manager.displayRecipients();
            return;
        }
        int id = selectId(input, manager.getRecipients(), Main::recipientSummary, "Recipient", null);
        if (id == 0) {
            return;
        }
        Recipient recipient = manager.findRecipient(id);
        recipient.displayInfo();
        if (action == 4) {
            manager.updateRecipient(id, editText(input, "Organization name", recipient.getUserName()),
                    editText(input, "Contact number", recipient.getContact()),
                    editText(input, "Contact person", recipient.getContactPerson()));
            System.out.println("Recipient updated.");
        } else if (action == 5 && confirmDelete(input)) {
            manager.deleteRecipient(id);
            System.out.println("Recipient deleted.");
        }
    }

    private static void donationAction(Scanner input, DonationManager manager, int action) {
        if (action == 2) {
            manager.displayDonations();
            return;
        }
        Donation current = null;
        if (action != 1) {
            int id = selectId(input, manager.getDonations(), Main::donationSummary, "Donation", null);
            if (id == 0) {
                return;
            }
            current = manager.findDonation(id);
            current.displayInfo();
            if (action == 3) {
                return;
            }
            if (action == 5) {
                if (confirmDelete(input)) {
                    manager.deleteDonation(id);
                    System.out.println("Donation deleted.");
                }
                return;
            }
        }

        int donorId = selectId(input, manager.getDonors(), Main::userSummary, "Donor",
                current == null ? null : current.getDonor().getId());
        if (donorId == 0) {
            return;
        }
        manager.findDonor(donorId);
        FoodItem food = readFoodBatch(input, current == null ? null : current.getFoodItem());
        if (food == null) {
            return;
        }
        if (current == null) {
            Donation donation = manager.createDonation(donorId, food);
            System.out.println("Created donation ID " + donation.getId());
        } else {
            manager.updateDonation(current.getId(), donorId, food);
            System.out.println("Donation updated.");
        }
    }

    private static FoodItem readFoodBatch(Scanner input, FoodItem current) {
        String typeOptions = "1. Perishable  2. Non-perishable  0. Cancel";
        int type = current == null ? choice(input, typeOptions + ": ", 2)
                : editInteger(input, typeOptions, current instanceof PerishableFood ? 1 : 2, 2);
        if (type == 0) {
            return null;
        }
        String name = current == null ? text(input, "Food name: ") : editText(input, "Food name", current.getName());
        double quantity = readQuantity(input, current == null ? null : current.getQuantity(), null);
        String unit = current == null ? text(input, "Unit (e.g. kg or pieces): ") : editText(input, "Unit", current.getUnit());
        while (true) {
            String expiry = current == null ? text(input, "Expiry (MM/dd/yyyy): ")
                    : editText(input, "Expiry (MM/dd/yyyy)", current.getExpirationDate());
            try {
                FoodItem food = type == 1 ? new PerishableFood(name, quantity, unit, expiry)
                        : new NonPerishableFood(name, quantity, unit, expiry);
                boolean sameExpiry = current != null && food.getExpiryDate().equals(current.getExpiryDate());
                if (!sameExpiry && food.getExpiryDate().isBefore(LocalDate.now())) {
                    System.out.println("Enter an expiry of today or later.");
                    continue;
                }
                return food;
            } catch (IllegalArgumentException error) {
                System.out.println(error.getMessage());
            }
        }
    }

    private static void requestAction(Scanner input, RecipientManager manager, DonationManager donations, int action) {
        if (action == 2) {
            List<FoodRequest> requests = manager.getRequests();
            if (requests.isEmpty()) {
                System.out.println("No requests recorded.");
            }
            requests.forEach(FoodRequest::displayInfo);
            return;
        }
        FoodRequest current = null;
        if (action != 1) {
            int id = selectId(input, manager.getRequests(), Main::requestSummary, "Request", null);
            if (id == 0) {
                return;
            }
            current = manager.findRequest(id);
            current.displayInfo();
            if (action == 3) {
                return;
            }
            if (action == 5) {
                if (confirmDelete(input)) {
                    manager.deleteRequest(id);
                    System.out.println("Request deleted.");
                }
                return;
            }
            if (current.hasAllocations()) {
                System.out.println("This request has already received food and cannot be edited.");
                return;
            }
        }

        List<DonationManager.AvailableFood> available = donations.getAvailableFood();
        if (available.isEmpty() && current == null) {
            System.out.println("No eligible food is available to request.");
            return;
        }
        int recipientId = selectId(input, manager.getRecipients(), Main::recipientSummary, "Recipient",
                current == null ? null : current.getRecipient().getId());
        if (recipientId == 0) {
            return;
        }
        manager.findRecipient(recipientId);
        int item = selectFood(input, available, current);
        if (item == 0) {
            return;
        }

        String name;
        String unit;
        Double defaultQuantity = null;
        BigDecimal maxQuantity;
        if (item == -1) {
            name = current.getFoodName();
            unit = current.getUnit();
            defaultQuantity = current.getQuantity();
            // Existing demand may remain or decrease even if stock has since been distributed.
            maxQuantity = BigDecimal.valueOf(defaultQuantity);
            List<String> key = FoodItem.stockKey(name, unit);
            for (DonationManager.AvailableFood food : available) {
                if (FoodItem.stockKey(food.name(), food.unit()).equals(key)) {
                    maxQuantity = maxQuantity.max(food.quantity());
                    break;
                }
            }
        } else {
            DonationManager.AvailableFood food = available.get(item - 1);
            name = food.name();
            unit = food.unit();
            maxQuantity = food.quantity();
            if (current != null && BigDecimal.valueOf(current.getQuantity()).compareTo(maxQuantity) <= 0) {
                defaultQuantity = current.getQuantity();
            }
        }
        double quantity = readQuantity(input, defaultQuantity, maxQuantity);
        if (current == null) {
            FoodRequest request = manager.createRequest(recipientId, name, quantity, unit);
            System.out.println("Created request ID " + request.getId());
        } else {
            manager.updateRequest(current.getId(), recipientId, name, quantity, unit);
            System.out.println("Request updated.");
        }
    }

    private static int selectFood(Scanner input, List<DonationManager.AvailableFood> available, FoodRequest current) {
        System.out.println("Available food");
        for (int i = 0; i < available.size(); i++) {
            DonationManager.AvailableFood food = available.get(i);
            System.out.printf("%d. %s | %s %s%n", i + 1, food.name(),
                    food.quantity().stripTrailingZeros().toPlainString(), food.unit());
        }
        if (available.isEmpty()) {
            System.out.println("No eligible food is currently available.");
        }
        String prompt = "Choose food (0 to cancel)";
        if (current == null) {
            return choice(input, prompt + ": ", available.size());
        }
        System.out.println("Current food: " + current.getFoodName() + " (" + current.getUnit() + ")");
        return editInteger(input, prompt, -1, available.size());
    }

    // The list is a preview. Managers still validate the selected ID.
    private static <T> int selectId(Scanner input, List<T> records, Function<T, String> summary,
            String label, Integer current) {
        if (records.isEmpty()) {
            System.out.println("No " + label.toLowerCase(Locale.ROOT) + " records to select.");
            return 0;
        }
        records.forEach(record -> System.out.println(summary.apply(record)));
        String prompt = label + " ID (0 to cancel)";
        return current == null ? integer(input, prompt + ": ") : editInteger(input, prompt, current, Integer.MAX_VALUE);
    }

    private static String userSummary(User user) {
        return user.getId() + " | " + user.getUserName() + " | " + user.getRole();
    }

    private static String recipientSummary(Recipient recipient) {
        return userSummary(recipient) + " | Contact person: " + recipient.getContactPerson();
    }

    private static String donationSummary(Donation donation) {
        FoodItem food = donation.getFoodItem();
        return donation.getId() + " | " + food.getName() + " | " + donation.getAvailableQuantity() + " "
                + food.getUnit() + " | Expires " + food.getExpirationDate() + " | " + donation.getDonor().getUserName();
    }

    private static String requestSummary(FoodRequest request) {
        return request.getId() + " | " + request.getRecipient().getUserName() + " | " + request.getFoodName()
                + " | " + request.getRemainingQuantity() + " " + request.getUnit() + " remaining | "
                + request.getRequestDate();
    }


    private static boolean confirmDelete(Scanner input) {
        if (text(input, "Type YES to delete: ").equalsIgnoreCase("YES")) {
            return true;
        }
        System.out.println("Deletion cancelled.");
        return false;
    }

    // Read full lines so organization names can contain spaces and contacts keep leading zeros.
    private static String text(Scanner input, String prompt) {
        while (true) {
            System.out.print(prompt);
            String value = input.nextLine().trim();
            if (!value.isEmpty()) {
                return value;
            }
            System.out.println("Enter a value.");
        }
    }

    private static int integer(Scanner input, String prompt) {
        while (true) {
            try {
                return Integer.parseInt(text(input, prompt));
            } catch (NumberFormatException e) {
                System.out.println("Enter a whole number.");
            }
        }
    }

    private static int choice(Scanner input, String prompt, int max) {
        while (true) {
            int value = integer(input, prompt);
            if (value >= 0 && value <= max) {
                return value;
            }
            System.out.println("Choose a listed option.");
        }
    }

    private static String editText(Scanner input, String label, String current) {
        String value = editLine(input, label, current);
        return value.isEmpty() ? current : value;
    }

    private static String editLine(Scanner input, String label, String current) {
        String hint = current.isEmpty() ? "[Enter to keep]" : "[" + current + ", Enter to keep]";
        System.out.print(label + " " + hint + ": ");
        return input.nextLine().trim();
    }

    private static int editInteger(Scanner input, String label, int current, int maximum) {
        while (true) {
            String value = editLine(input, label, current == -1 ? "" : Integer.toString(current));
            if (value.isEmpty()) {
                return current;
            }
            try {
                int number = Integer.parseInt(value);
                if (number >= 0 && number <= maximum) {
                    return number;
                }
            } catch (NumberFormatException error) {
                // Both unparsable and out-of-range selections use the same retry prompt.
            }
            System.out.println("Enter a valid whole number.");
        }
    }

    private static double readQuantity(Scanner input, Double current, BigDecimal maximum) {
        while (true) {
            String value = current == null ? text(input, "Quantity: ")
                    : editLine(input, "Quantity", current.toString());
            if (value.isEmpty()) {
                return current;
            }
            try {
                double quantity = Double.parseDouble(value);
                if (Double.isFinite(quantity) && quantity > 0) {
                    if (maximum == null || BigDecimal.valueOf(quantity).compareTo(maximum) <= 0) {
                        return quantity;
                    }
                    System.out.println("Maximum quantity is " + maximum.stripTrailingZeros().toPlainString() + ".");
                    continue;
                }
            } catch (NumberFormatException error) {
                // Text input and out-of-range quantities use the same retry prompt.
            }
            System.out.println("Enter a positive, finite quantity.");
        }
    }
}
