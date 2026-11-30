import java.time.LocalDate;

public class FoodRequest {
    private final int ID;
    private final Recipient RECIPIENT;
    private final String FOOD_NAME;
    private final double QUANTITY;
    private final String UNIT;
    private final LocalDate REQUEST_DATE;
    private double remainingQuantity;

    public FoodRequest(int id, Recipient recipient, String foodName, double quantity, String unit, LocalDate requestDate) {
        if (id <= 0){
            throw new IllegalArgumentException("ID must be a positive number.");
        }

        if (recipient == null) {
            throw new IllegalArgumentException("Select a recipient organization.");
        }

        if (foodName == null || foodName.trim().isEmpty()) {
            throw new IllegalArgumentException("Food name cannot be empty.");
        }

        if (unit == null || unit.trim().isEmpty()) {
            throw new IllegalArgumentException("Unit cannot be empty.");
        }

        if (!Double.isFinite(quantity) || quantity <= 0) {
            throw new IllegalArgumentException("Quantity must be a positive number.");
        }
        if (requestDate == null) {
            throw new IllegalArgumentException("Request date is required.");
        }
        // Preserve the original demand while allocations reduce the outstanding balance.
        this.ID = id;
        this.RECIPIENT = recipient;
        this.FOOD_NAME = foodName.trim();
        this.QUANTITY = quantity;
        this.UNIT = unit.trim();
        this.REQUEST_DATE = requestDate;
        this.remainingQuantity = quantity;
    }

    public int getId() {
        return ID;
    }

    public Recipient getRecipient() {
        return RECIPIENT;
    }

    public String getFoodName() {
        return FOOD_NAME;
    }

    public double getQuantity() {
        return QUANTITY;
    }

    /** Compatibility with the original prototype getter. */
    @Deprecated
    public double getQuantitiy() {
        return getQuantity();
    }

    public String getUnit() {
        return UNIT;
    }

    public LocalDate getRequestDate() {
        return REQUEST_DATE;
    }

    public double getRemainingQuantity() {
        return remainingQuantity;
    }

    public void reduceRemaining(double amount){
        if (!Double.isFinite(amount) || amount <= 0 || amount > remainingQuantity) {
            throw new IllegalArgumentException(
                "Amount must be a positive number and less than or equal to the remaining quantity."
            );
        }
        remainingQuantity = java.math.BigDecimal.valueOf(remainingQuantity)
                .subtract(java.math.BigDecimal.valueOf(amount)).doubleValue();
    }

    public void displayInfo() {
        System.out.println("Food Request ID: " + ID);
        System.out.println("Recipient: " + RECIPIENT.getUserName());
        System.out.println("Food Name: " + FOOD_NAME);
        System.out.println("Quantity: " + QUANTITY + " " + UNIT);
        System.out.println("Request Date: " + REQUEST_DATE);
        System.out.println("Remaining Quantity: " + remainingQuantity + " " + UNIT);
    }
}
