import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** Matches available donations to outstanding food requests and records allocations. */
public class MatchingEngine {

    private final List<Distribution> distributions = new ArrayList<>();
    private final SortingManager sortingManager = new SortingManager();
    private int nextDistributionId = 1;

    public List<Distribution> matchDonations(DonationManager donations,
            RecipientManager recipients) {
        if (donations == null || recipients == null) {
            throw new IllegalArgumentException("Donation and recipient managers are required.");
        }

        List<Distribution> created = new ArrayList<>();
        LocalDate today = LocalDate.now();
        List<FoodRequest> requests = sortingManager.sortRequestsByDate(recipients.getRequests());

        List<Donation> batches = sortingManager.sortDonationsByExpiry(donations.getDonations());
        for (Donation donation : batches) {
            if (!donation.isAvailable(today)) {
                continue;
            }

            List<String> stockKey = donation.getFoodItem().getStockKey();

            for (FoodRequest request : requests) {
                if (donation.getAvailableQuantity() <= 0) {
                    break;
                }

                if (request.getRemainingQuantity() <= 0 || !stockKey.equals(request.getStockKey())) {
                    continue;
                }

                // A request can span several batches, but neither balance may go below zero.
                double quantity = Math.min(
                        donation.getAvailableQuantity(), request.getRemainingQuantity());
                Distribution distribution = new Distribution(
                        nextDistributionId, donation, request, quantity, today);
                // Donation updates batch stock. FoodRequest tracks how much the recipient still needs.
                donation.reduceQuantity(quantity);
                request.reduceRemaining(quantity);
                distributions.add(distribution);
                created.add(distribution);
                nextDistributionId++;
            }
        }

        return List.copyOf(created);
    }

    public List<Distribution> getDistributions() {
        return List.copyOf(distributions);
    }
}
