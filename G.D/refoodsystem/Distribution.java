import java.time.LocalDate;

/** Records a quantity of donated food allocated to a recipient's request. */
public class Distribution {
    private final int ID;
    private final Donation DONATION;
    private final FoodRequest REQUEST;
    private final double QUANTITY;
    private final LocalDate DISTRIBUTION_DATE;
    private final String FOOD_NAME;
    private final String FOOD_UNIT;
    private final String RECIPIENT_NAME;

    public Distribution(int id, Donation donation, FoodRequest request, double quantity, LocalDate distributionDate) {
        if (id <= 0) {
            throw new IllegalArgumentException("Distribution ID must be positive.");
        }
        if (donation == null || request == null) {
            throw new IllegalArgumentException("A donation and food request are required.");
        }
        if (!Double.isFinite(quantity) || quantity <= 0) {
            throw new IllegalArgumentException("Distribution quantity must be positive and finite.");
        }
        if (distributionDate == null) {
            throw new IllegalArgumentException("Distribution date is required.");
        }
        this.ID = id;
        this.DONATION = donation;
        this.REQUEST = request;
        this.QUANTITY = quantity;
        this.DISTRIBUTION_DATE = distributionDate;
        this.FOOD_NAME = donation.getFoodItem().getName();
        this.FOOD_UNIT = donation.getFoodItem().getUnit();
        this.RECIPIENT_NAME = request.getRecipient().getUserName();
    }

    public int getId() {
        return ID;
    }

    public Donation getDonation() {
        return DONATION;
    }

    public FoodRequest getRequest() {
        return REQUEST;
    }

    public double getQuantity() {
        return QUANTITY;
    }

    public String getFoodUnit() {
        return FOOD_UNIT;
    }

    public LocalDate getDistributionDate() {
        return DISTRIBUTION_DATE;
    }

    public void displayInfo() {
        System.out.println("Distribution ID: " + ID);
        System.out.println("Donation ID: " + DONATION.getId());
        System.out.println("Recipient: " + RECIPIENT_NAME);
        System.out.println("Food: " + FOOD_NAME);
        System.out.println("Quantity: " + QUANTITY + " " + FOOD_UNIT);
        System.out.println("Date: " + DISTRIBUTION_DATE);
    }
}
