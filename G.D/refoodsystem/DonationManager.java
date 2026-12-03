import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Registers donors and manages the donation batches they provide. */
public class DonationManager {

    private final List<Donor> donors = new ArrayList<>();

    private final List<Donation> donations = new LinkedList<>();

    // Main uses these methods to manage registered organizations.
    public Donor registerDonor(String name, String contact, Set<Donor.Category> categories) {
        Donor donor = new Donor(lowestFreeDonorId(), name, contact, categories);
        requireUniqueDonor(donor.getUserName(), donor.getContact(), null);
        donors.add(donor);
        // Keep the directory in ID order, since a reused ID can be lower than existing ones.
        donors.sort(Comparator.comparingInt(Donor::getId));
        return donor;
    }

    // A deleted donor's ID is free again. Donors with donations can't be deleted, so no
    // donation ever ends up pointing at a reused ID.
    private int lowestFreeDonorId() {
        int id = 1;
        while (isDonorIdUsed(id)) {
            id++;
        }

        return id;
    }

    private boolean isDonorIdUsed(int id) {
        for (Donor donor : donors) {
            if (donor.getId() == id) {
                return true;
            }
        }

        return false;
    }

    public Donor findDonor(int id) {
        for (Donor donor : donors) {
            if (donor.getId() == id) {
                return donor;
            }
        }

        throw new IllegalArgumentException("Donor ID " + id + " was not found.");
    }

    public void displayDonors() {
        if (donors.isEmpty()) {
            System.out.println("  No donors registered.");
        }

        for (Donor donor : donors) {
            donor.displayInfo();
        }
    }

    public void updateDonor(int id, String name, String contact, Set<Donor.Category> categories) {
        Donor donor = findDonor(id);
        requireUniqueDonor(name, contact, donor);
        donor.updateDetails(name, contact, categories);
    }

    public void deleteDonor(int id) {
        Donor record = findDonor(id);
        // A donation must keep its registered donor until the donation is removed.
        for (Donation donation : donations) {
            if (donation.getDonor() == record) {
                throw new IllegalArgumentException("Cannot delete Donor ID " + id
                        + " while donations reference it. Delete or reassign its donations first.");
            }
        }

        donors.remove(record);
    }

    // Donation batches: each Donation connects one registered Donor to one FoodItem.
    public Donation createDonation(int donorId, FoodItem food) {
        requireUnsharedBatch(food, null);

        if (food.getQuantity() <= 0 || food.getExpiryDate().isBefore(LocalDate.now())) {
            throw new IllegalArgumentException(
                    "Enter a positive quantity and an expiry of today or later.");
        }

        Donation donation = new Donation(findDonor(donorId), food, lowestFreeDonationId());
        donations.add(donation);
        return donation;
    }

    // A deleted donation's ID is free again. A donation with distributions can't be deleted,
    // so no distribution ever ends up pointing at a reused ID. The list stays in entry order.
    private int lowestFreeDonationId() {
        int id = 1;
        while (isDonationIdUsed(id)) {
            id++;
        }

        return id;
    }

    private boolean isDonationIdUsed(int id) {
        for (Donation donation : donations) {
            if (donation.getId() == id) {
                return true;
            }
        }

        return false;
    }

    public Donation findDonation(int id) {
        for (Donation donation : donations) {
            if (donation.getId() == id) {
                return donation;
            }
        }

        throw new IllegalArgumentException("Donation ID " + id + " was not found.");
    }

    public void displayDonations() {
        if (donations.isEmpty()) {
            System.out.println("  No donations recorded.");
        }

        for (Donation donation : donations) {
            donation.displayInfo();
        }
    }

    public List<Donor> getDonors() {
        return List.copyOf(donors);
    }

    public List<Donation> getDonations() {
        return List.copyOf(donations);
    }

    // Aggregate compatible batches from live stock in the order first encountered.
    // Request picker: Main.selectFood() displays the combined stock for each food and unit.
    public List<AvailableFood> getAvailableFood() {
        Map<List<String>, AvailableFood> products = new LinkedHashMap<>();
        LocalDate today = LocalDate.now();
        for (Donation donation : donations) {
            if (!donation.isAvailable(today)) {
                continue;
            }
            FoodItem food = donation.getFoodItem();
            List<String> key = food.getStockKey();
            AvailableFood previous = products.get(key);
            BigDecimal quantity = BigDecimal.valueOf(donation.getAvailableQuantity());
            if (previous == null) {
                products.put(key, new AvailableFood(food.getName(), food.getUnit(), quantity));
            } else {
                products.put(key, new AvailableFood(
                        previous.name(), previous.unit(), previous.quantity().add(quantity)));
            }
        }

        return List.copyOf(products.values());
    }

    public void updateDonation(int id, int donorId, FoodItem food) {
        // Check every replacement value before changing either link.
        Donation donation = findDonation(id);
        if (donation.hasAllocations()) {
            throw new IllegalArgumentException(Donation.LOCK_MESSAGE);
        }

        Donor donor = findDonor(donorId);
        requireUnsharedBatch(food, donation);

        if (!food.getExpiryDate().equals(donation.getFoodItem().getExpiryDate())
                && food.getExpiryDate().isBefore(LocalDate.now())) {
            throw new IllegalArgumentException("Enter an expiry of today or later.");
        }

        donation.setDonor(donor);
        donation.setFoodItem(food);
    }

    public void deleteDonation(int id) {
        Donation donation = findDonation(id);
        // Distribution history keeps pointing at this donation, so it must stay.
        if (donation.hasAllocations()) {
            throw new IllegalArgumentException(Donation.LOCK_MESSAGE);
        }

        donations.remove(donation);
    }

    private void requireUniqueDonor(String name, String contact, Donor current) {
        for (Donor donor : donors) {
            if (donor != current && donor.matchesOrganization(name, contact)) {
                throw new IllegalArgumentException(
                        "That organization and contact are already registered as Donor ID "
                                + donor.getId()
                                + ". Use its existing record or enter different details.");
            }
        }
    }

    private void requireUnsharedBatch(FoodItem food, Donation current) {
        if (food == null) {
            throw new IllegalArgumentException("A food batch is required.");
        }

        for (Donation donation : donations) {
            if (donation != current && donation.getFoodItem() == food) {
                throw new IllegalArgumentException(
                        "This food batch already belongs to another donation.");
            }
        }
    }

    /** An item on the request menu with the total quantity across eligible batches. */
    public record AvailableFood(String name, String unit, BigDecimal quantity) {
        // Main compares this product with a request using FoodItem's name-and-unit rule.
        List<String> stockKey() {
            return FoodItem.stockKey(name, unit);
        }
    }
}
