import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** Builds a summary of registered stock, outstanding requests, and completed distributions. */
public class ReportManager {

    // Menu 7 reads live balances from the two managers and distribution history from MatchingEngine.
    public String generateSummary(DonationManager donations, RecipientManager recipients,
            List<Distribution> distributions) {
        if (donations == null || recipients == null || distributions == null) {
            throw new IllegalArgumentException(
                    "Donation, recipient, and distribution data are required.");
        }

        Map<String, BigDecimal> availableByUnit = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        LocalDate today = LocalDate.now();
        for (Donation donation : donations.getDonations()) {
            if (donation.isAvailable(today)) {
                addQuantity(availableByUnit,
                        donation.getFoodItem().getUnit(), donation.getAvailableQuantity());
            }
        }

        Map<String, BigDecimal> outstandingByUnit = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        for (FoodRequest request : recipients.getRequests()) {
            addQuantity(outstandingByUnit, request.getUnit(), request.getRemainingQuantity());
        }

        Map<String, BigDecimal> distributedByUnit = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        for (Distribution distribution : distributions) {
            addQuantity(distributedByUnit,
                    distribution.getFoodUnit(), distribution.getQuantity());
        }

        return "  --- Record counts ---\n"
                + "  Donors: " + donations.getDonors().size() + "\n"
                + "  Recipients: " + recipients.getRecipients().size() + "\n"
                + "  Donation batches: " + donations.getDonations().size() + "\n"
                + "  Food requests: " + recipients.getRequests().size() + "\n"
                + "  Distributions: " + distributions.size() + "\n"
                + formatTotals("Available stock", availableByUnit)
                + formatTotals("Outstanding requests", outstandingByUnit)
                + formatTotals("Food distributed", distributedByUnit);
    }

    public void displayDistributions(List<Distribution> distributions) {
        System.out.println("  --- Distribution history ---");
        if (distributions.isEmpty()) {
            System.out.println("  No distributions recorded.");
            return;
        }

        for (Distribution distribution : distributions) {
            distribution.displayInfo();
        }
    }

    private void addQuantity(Map<String, BigDecimal> totals, String unit, double quantity) {
        if (quantity > 0) {
            totals.merge(unit, BigDecimal.valueOf(quantity), BigDecimal::add);
        }
    }

    private String formatTotals(String title, Map<String, BigDecimal> totals) {
        StringBuilder section = new StringBuilder("  --- ").append(title).append(" by unit ---");
        if (totals.isEmpty()) {
            return section.append("\n  None\n").toString();
        }

        for (Map.Entry<String, BigDecimal> entry : totals.entrySet()) {
            String amount = entry.getValue().stripTrailingZeros().toPlainString();
            section.append("\n  ").append(amount).append(" ").append(entry.getKey());
        }
        return section.append("\n").toString();
    }
}
