import java.time.LocalDate;

/** Records a quantity of donated food allocated to a recipient's request. */
public class Distribution {

    private final int id;
    private final Donation donation;
    private final FoodRequest request;
    private final double quantity;
    private final LocalDate distributionDate;
    private final String foodName;
    private final String foodUnit;
    private final String recipientName;

    public Distribution(int id, Donation donation, FoodRequest request, double quantity,
            LocalDate distributionDate) {
        if (id <= 0) {
            throw new IllegalArgumentException("Distribution ID must be positive.");
        }

        if (donation == null || request == null) {
            throw new IllegalArgumentException("A donation and food request are required.");
        }

        if (!Double.isFinite(quantity) || quantity <= 0) {
            throw new IllegalArgumentException(
                    "Distribution quantity must be positive and finite.");
        }

        if (distributionDate == null) {
            throw new IllegalArgumentException("Distribution date is required.");
        }

        this.id = id;
        this.donation = donation;
        this.request = request;
        this.quantity = quantity;
        this.distributionDate = distributionDate;
        this.foodName = donation.getFoodItem().getName();
        this.foodUnit = donation.getFoodItem().getUnit();
        this.recipientName = request.getRecipient().getUserName();
    }

    public int getId() {
        return id;
    }

    public Donation getDonation() {
        return donation;
    }

    public FoodRequest getRequest() {
        return request;
    }

    public double getQuantity() {
        return quantity;
    }

    public String getFoodUnit() {
        return foodUnit;
    }

    public LocalDate getDistributionDate() {
        return distributionDate;
    }

    public void displayInfo() {
        System.out.println("  --- Distribution details ---");
        System.out.println("  Distribution ID: " + id);
        System.out.println("  Donation ID: " + donation.getId());
        System.out.println("  Food Request ID: " + request.getId());
        System.out.println("  Recipient ID: " + request.getRecipient().getId()
                + " (" + recipientName + ")");
        System.out.println("  Food: " + foodName);
        System.out.println("  Quantity: " + quantity + " " + foodUnit);
        System.out.println("  Distribution Date: " + FoodItem.formatDate(distributionDate));
        System.out.println();
    }
}
