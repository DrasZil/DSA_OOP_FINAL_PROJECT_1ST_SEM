import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** Builds a summary of registered stock, outstanding requests, and completed distributions. */
public class ReportManager {

    public String generateSummary(DonationManager donations, RecipientManager recipients,
            List<Distribution> distributions) {
        if (donations == null || recipients == null || distributions == null) {
            throw new IllegalArgumentException(
                    "Donation, recipient, and distribution data are required.");
        }

        Map<String, Double> availableByUnit = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        LocalDate today = LocalDate.now();
        for (Donation donation : donations.getDonations()) {
            if (donation.isAvailable(today)) {
                addQuantity(availableByUnit,
                        donation.getFoodItem().getUnit(), donation.getAvailableQuantity());
            }
        }

        Map<String, Double> outstandingByUnit = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        for (FoodRequest request : recipients.getRequests()) {
            addQuantity(outstandingByUnit, request.getUnit(), request.getRemainingQuantity());
        }

        Map<String, Double> distributedByUnit = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        for (Distribution distribution : distributions) {
            distributedByUnit.merge(distribution.getFoodUnit(),
                    distribution.getQuantity(), Double::sum);
        }

        return "=== REFOOD SUMMARY ===\n"
                + "Registered donors: " + donations.getDonors().size() + "\n"
                + "Registered recipients: " + recipients.getRecipients().size() + "\n"
                + "Donation records: " + donations.getDonations().size() + "\n"
                + "Food requests: " + recipients.getRequests().size() + "\n"
                + "Available food by unit: " + availableByUnit + "\n"
                + "Outstanding requested food by unit: " + outstandingByUnit + "\n"
                + "Completed distributions: " + distributions.size() + "\n"
                + "Food distributed by unit: " + distributedByUnit;
    }

    public void displayDistributions(List<Distribution> distributions) {
        if (distributions.isEmpty()) {
            System.out.println("No distributions recorded.");
            return;
        }

        for (Distribution distribution : distributions) {
            distribution.displayInfo();
        }
    }

    private void addQuantity(Map<String, Double> totals, String unit, double quantity) {
        double previous = totals.getOrDefault(unit, 0.0);
        totals.put(unit, previous + quantity);
    }
}
