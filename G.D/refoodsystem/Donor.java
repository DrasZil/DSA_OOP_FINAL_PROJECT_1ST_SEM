import java.util.EnumSet;
import java.util.Set;
import java.util.StringJoiner;

/** One registered donor can operate in several categories. */
public class Donor extends User {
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

    private EnumSet<Category> categories;

    public Donor(int id, String name, String contact, Set<Category> categories) {
        super(id, name, contact);
        setCategories(categories);
    }

    public Set<Category> getCategories() {
        return Set.copyOf(categories);
    }

    public final void setCategories(Set<Category> categories) {
        this.categories = checkedCategories(categories);
    }

    public void updateDetails(String name, String contact, Set<Category> categories) {
        EnumSet<Category> checked = checkedCategories(categories);
        super.updateDetails(name, contact);
        this.categories = checked;
    }

    private static EnumSet<Category> checkedCategories(Set<Category> categories) {
        if (categories == null || categories.isEmpty() || categories.stream().anyMatch(category -> category == null)) {
            throw new IllegalArgumentException("Choose at least one valid donor category.");
        }
        return EnumSet.copyOf(categories);
    }

    @Override
    public String getRole() {
        StringJoiner labels = new StringJoiner(", ");
        categories.forEach(category -> labels.add(category.toString()));
        return labels.toString();
    }
}
