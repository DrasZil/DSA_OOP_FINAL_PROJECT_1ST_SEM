import java.util.EnumSet;
import java.util.Set;
import java.util.StringJoiner;

/** One registered donor can operate in several categories. */
public class Donor extends User {
    private EnumSet<Category> categories;

    public enum Category {
            BAKERY("Bakery"),
            GROCERY("Grocery"),
            RESTAURANT("Restaurant");

            private final String label;

            Category(String label) {
                this.label = label;
            }

            @Override
            public String toString() {
                return label;
            }
        }
        
    public Donor(int id, String name, String contact, Set<Category> categories) {
        // User initializes the organization ID, name, and contact number.
        super(id, name, contact);
        setCategories(categories);
    }

    public Set<Category> getCategories() {
        return Set.copyOf(categories);
    }

    private void setCategories(Set<Category> categories) {
        this.categories = checkedCategories(categories);
    }

    public void updateDetails(String name, String contact, Set<Category> categories) {
        EnumSet<Category> checked = checkedCategories(categories);
        // User.updateDetails validates and saves the two shared organization fields.
        super.updateDetails(name, contact);
        this.categories = checked;
    }

    static String describeCategories(Set<Category> selectedCategories) {
        StringJoiner labels = new StringJoiner(", ");
        for (Category category : Category.values()) {
            if (selectedCategories.contains(category)) {
                labels.add(category.toString());
            }
        }

        return labels.toString();
    }

    private static EnumSet<Category> checkedCategories(Set<Category> selectedCategories) {
        if (selectedCategories == null || selectedCategories.isEmpty()) {
            throw new IllegalArgumentException("Choose at least one donor category.");
        }

        for (Category category : selectedCategories) {
            if (category == null) {
                throw new IllegalArgumentException("Choose a valid donor category.");
            }
        }

        return EnumSet.copyOf(selectedCategories);
    }

    @Override
    protected String getIdLabel() {
        return "Donor ID";
    }

    @Override
    public String getRole() {
        return describeCategories(categories);
    }

    
}
