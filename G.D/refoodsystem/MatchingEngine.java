import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** Matches available donations to outstanding food requests and records allocations. */
public class MatchingEngine {
    private final List<Distribution> DISTRIBUTIONS = new ArrayList<>();
    private final SortingManager SORTING_MANAGER = new SortingManager();
    private int nextDistributionId = 1;

    public List<Distribution> matchDonations(DonationManager donations, RecipientManager recipients) {
        if (donations == null || recipients == null) {
            throw new IllegalArgumentException("Donation and recipient managers are required.");
        }

        List<Distribution> created = new ArrayList<>();
        LocalDate today = LocalDate.now();
        for (Donation donation : SORTING_MANAGER.sortDonationsByExpiry(donations.getDonations())) {
            FoodItem food = donation.getFoodItem();
            if (food.getExpiryDate().isBefore(today)) {
                continue;
            }

            for (FoodRequest request : SORTING_MANAGER.sortRequestsByDate(recipients.getRequests())) {
                if (donation.getAvailableQuantity() <= 0) {
                    break;
                }
                if (request.getRemainingQuantity() <= 0
                        || !food.getName().equalsIgnoreCase(request.getFoodName())
                        || !food.getUnit().equalsIgnoreCase(request.getUnit())) {
                    continue;
                }

                double quantity = Math.min(donation.getAvailableQuantity(), request.getRemainingQuantity());
                Distribution distribution = new Distribution(
                        nextDistributionId, donation, request, quantity, today);
                donation.reduceQuantity(quantity);
                request.reduceRemaining(quantity);
                DISTRIBUTIONS.add(distribution);
                created.add(distribution);
                nextDistributionId++;
            }
        }
        return List.copyOf(created);
    }

    public List<Distribution> getDistributions() {
        return List.copyOf(DISTRIBUTIONS);
    }
}
