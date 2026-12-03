import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/** Records original demand and tracks how much food has yet to be distributed. */
public class FoodRequest {
    // Main and RecipientManager explain the same rule when an allocated request is edited.
    static final String EDIT_LOCK_MESSAGE =
            "This food request has already received food and cannot be edited.";
    static final String DELETE_LOCK_MESSAGE =
            "This food request has already received food and cannot be deleted.";


    private final int id;
    private final Recipient recipient;
    private final String foodName;
    private final double quantity;
    private final String unit;
    private final LocalDate requestDate;
    // Place in the request queue (1 is first). Unlike the ID, it closes gaps after a deletion.
    private int requestOrder;
    private double remainingQuantity;
    private boolean hasReceivedAllocation;

    public FoodRequest(int id, Recipient recipient, String foodName, double quantity, String unit,
            LocalDate requestDate, int requestOrder) {
        if (id <= 0) {
            throw new IllegalArgumentException("Food Request ID must be a positive number.");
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

        if (requestOrder <= 0) {
            throw new IllegalArgumentException("Request order must be positive.");
        }

        // Preserve the original demand while allocations reduce the outstanding balance.
        this.id = id;
        this.recipient = recipient;
        this.foodName = foodName.trim();
        this.quantity = quantity;
        this.unit = FoodItem.normalizeUnit(unit);
        this.requestDate = requestDate;
        this.requestOrder = requestOrder;
        this.remainingQuantity = quantity;
    }

    public int getId() {
        return id;
    }

    public Recipient getRecipient() {
        return recipient;
    }

    public String getFoodName() {
        return foodName;
    }

    public double getQuantity() {
        return quantity;
    }

    public String getUnit() {
        return unit;
    }

    public LocalDate getRequestDate() {
        return requestDate;
    }

    public int getRequestOrder() {
        return requestOrder;
    }

    // RecipientManager calls this when an earlier request is deleted, so the queue has no gap.
    void moveUpOneSpot() {
        requestOrder--;
    }

    // MatchingEngine compares this key with the key from the donated FoodItem.
    List<String> getStockKey() {
        return FoodItem.stockKey(foodName, unit);
    }

    public double getRemainingQuantity() {
        return remainingQuantity;
    }

    public boolean hasAllocations() {
        return hasReceivedAllocation;
    }

    public void reduceRemaining(double amount) {
        if (!Double.isFinite(amount) || amount <= 0 || amount > remainingQuantity) {
            throw new IllegalArgumentException(
                    "Amount must be positive and no greater than the remaining quantity.");
        }

        remainingQuantity = BigDecimal.valueOf(remainingQuantity)
                .subtract(BigDecimal.valueOf(amount)).doubleValue();
        hasReceivedAllocation = true;
    }

    public void displayInfo() {
        System.out.println("  --- Food request details ---");
        System.out.println("  Food Request ID: " + id);
        System.out.println("  Recipient ID: " + recipient.getId()
                + " (" + recipient.getUserName() + ")");
        System.out.println("  Food Name: " + foodName);
        System.out.println("  Quantity: " + quantity + " " + unit);
        System.out.println("  Request Date: " + FoodItem.formatDate(requestDate));
        System.out.println("  Request Order: " + requestOrder);
        System.out.println("  Remaining Quantity: " + remainingQuantity + " " + unit);
        System.out.println();
    }

}
