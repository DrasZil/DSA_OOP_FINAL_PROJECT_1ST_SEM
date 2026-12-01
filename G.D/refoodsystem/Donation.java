import java.math.BigDecimal;
import java.time.LocalDate;

/** A donor offers one food batch. Its quantity is the available stock. */
public class Donation {

    private final int id;
    private Donor donor;
    private FoodItem foodItem;

    public Donation(Donor donor, FoodItem foodItem, int id) {
        if (id <= 0) {
            throw new IllegalArgumentException("Donation ID must be positive.");
        }

        this.id = id;
        setDonor(donor);
        setFoodItem(foodItem);
    }

    public int getId() {
        return id;
    }

    public double getAvailableQuantity() {
        return foodItem.getQuantity();
    }

    public boolean isAvailable(LocalDate today) {
        return getAvailableQuantity() > 0 && !foodItem.getExpiryDate().isBefore(today);
    }

    public Donor getDonor() {
        return donor;
    }

    final void setDonor(Donor donor) {
        if (donor == null) {
            throw new IllegalArgumentException("A registered donor is required.");
        }

        this.donor = donor;
    }

    public FoodItem getFoodItem() {
        return foodItem;
    }

    final void setFoodItem(FoodItem foodItem) {
        if (foodItem == null) {
            throw new IllegalArgumentException("A food batch is required.");
        }

        this.foodItem = foodItem;
    }

    public void reduceQuantity(double amount) {
        if (!Double.isFinite(amount) || amount <= 0 || amount > foodItem.getQuantity()) {
            throw new IllegalArgumentException(
                    "Amount must be positive and no greater than the available quantity.");
        }

        foodItem.setQuantity(BigDecimal.valueOf(foodItem.getQuantity())
                .subtract(BigDecimal.valueOf(amount)).doubleValue());
    }

    public void displayInfo() {
        System.out.println("=========Donation=========");
        System.out.println("Donation ID: " + getId());
        System.out.println("Donor ID: " + donor.getId() + " (" + donor.getUserName() + ")");
        System.out.println("Food Name: " + foodItem.getName());
        System.out.println("Food Type: " + foodItem.getFoodType());
        System.out.println("Available Quantity: " + getAvailableQuantity()
                + " " + foodItem.getUnit());
        System.out.println("Expiration Date: " + foodItem.getExpirationDate());
        System.out.println("Remaining Shelf Life: " + foodItem.describeShelfLife());
        System.out.println("==========================");
    }
}
