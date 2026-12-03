import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Locale;

/** Validates shared product details for stocking and sorting. */
public abstract class FoodItem {

    private static final DateTimeFormatter DATE_FORMAT =
            DateTimeFormatter.ofPattern("MM/dd/uuuu").withResolverStyle(ResolverStyle.STRICT);

    private String name;
    private double quantity;
    private String unit;
    private LocalDate expirationDate;

    public FoodItem(String name, double quantity, String unit, String expirationDate) {
        setName(name);
        setQuantity(quantity);
        setUnit(unit);
        setExpirationDate(expirationDate);
    }

    public String getName() {
        return name;
    }

    public final void setName(String name) {
        if (name == null || name.trim().isEmpty()) {
            throw new IllegalArgumentException("Food name is required.");
        }

        this.name = name.trim();
    }

    public double getQuantity() {
        return quantity;
    }

    public final void setQuantity(double quantity) {
        // Zero is valid after the last portion of a donation is allocated.
        if (!Double.isFinite(quantity) || quantity < 0) {
            throw new IllegalArgumentException("Quantity must be finite and nonnegative.");
        }

        this.quantity = quantity;
    }

    public String getUnit() {
        return unit;
    }

    public final void setUnit(String unit) {
        this.unit = normalizeUnit(unit);
    }

    static String normalizeUnit(String unit) {
        if (unit == null || unit.trim().isEmpty()) {
            throw new IllegalArgumentException("Food unit is required.");
        }

        String cleanedUnit = unit.trim().toLowerCase(Locale.ROOT);
        return switch (cleanedUnit) {
            case "kg", "kgs", "kilogram", "kilograms" -> "kg";
            case "g", "gram", "grams" -> "g";
            case "l", "liter", "liters", "litre", "litres" -> "L";
            case "ml", "milliliter", "milliliters", "millilitre", "millilitres" ->
                    "mL";
            case "pc", "pcs", "piece", "pieces" -> "pieces";
            case "pack", "packs" -> "packs";
            case "box", "boxes" -> "boxes";
            case "can", "cans" -> "cans";
            case "bottle", "bottles" -> "bottles";
            case "bag", "bags" -> "bags";
            default -> throw new IllegalArgumentException("Unsupported unit. Use kg, g, L, mL, "
                    + "pieces, packs, boxes, cans, bottles, or bags.");
        };
    }

    public String getExpirationDate() {
        return formatDate(expirationDate);
    }

    public final void setExpirationDate(String value) {
        expirationDate = parseExpirationDate(value);
    }

    static LocalDate parseExpirationDate(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Expiration date is required. Use MM/DD/YYYY.");
        }

        String date = value.trim();

        if (date.length() != 10) {
            throw new IllegalArgumentException("Use MM/DD/YYYY, for example 05/17/2028.");
        }

        try {
            LocalDate parsedDate = LocalDate.parse(date, DATE_FORMAT);
            if (parsedDate.getYear() < 1) {
                throw new IllegalArgumentException("Use a year from 0001 to 9999.");
            }
            return parsedDate;
        } catch (DateTimeParseException error) {
            throw new IllegalArgumentException("Enter a valid calendar date in MM/DD/YYYY.", error);
        }
    }

    static String formatDate(LocalDate date) {
        return date.format(DATE_FORMAT);
    }

    // PerishableFood and NonPerishableFood supply the label used when displaying a batch.
    public abstract String getFoodType();

    List<String> getStockKey() {
        return stockKey(name, unit);
    }

    static List<String> stockKey(String name, String unit) {
        String normalizedName = name.trim().replaceAll("\\s+", " ").toLowerCase(Locale.ROOT);
        String normalizedUnit = normalizeUnit(unit).toLowerCase(Locale.ROOT);
        return List.of(normalizedName, normalizedUnit);
    }

    // Matching and sorting can compare actual dates while the console uses formatted text.
    public LocalDate getExpiryDate() {
        return expirationDate;
    }

    public String describeShelfLife() {
        return describeShelfLife(LocalDate.now());
    }

    String describeShelfLife(LocalDate today) {
        // A negative interval means the expiration date has already passed.
        long remainingDays = ChronoUnit.DAYS.between(today, expirationDate);
        if (remainingDays == 0) {
            return "Expires today (0 days remaining)";
        }

        if (remainingDays < 0) {
            long daysExpired = -remainingDays;
            if (daysExpired == 1) {
                return "Expired 1 day ago";
            }
            return "Expired " + daysExpired + " days ago";
        }

        if (remainingDays == 1) {
            return "1 day remaining";
        }

        return remainingDays + " days remaining";
    }

    public void displayInfo() {
        System.out.println("  --- Food details ---");
        System.out.println("  Food Type: " + getFoodType());
        System.out.println("  Food Name: " + getName());
        System.out.println("  Quantity: " + getQuantity());
        System.out.println("  Unit: " + getUnit());
        System.out.println("  Remaining Shelf Life: " + describeShelfLife());
        System.out.println("  Expiration Date: " + getExpirationDate());
    }
}
