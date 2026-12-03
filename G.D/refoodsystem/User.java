/** Common registration fields for both donors and recipients. */
public abstract class User {

    static final String CONTACT_FORMAT_MESSAGE =
            "Enter an 11-digit contact number. You may use "
                    + "single spaces or dashes between the 4-3-4 digit groups.";

    private final int id;
    private String userName;
    private String contact;

    public User(int id, String userName, String contact) {
        if (id <= 0) {
            throw new IllegalArgumentException("User ID must be positive.");
        }

        this.id = id;
        updateDetails(userName, contact);
    }

    // Validate both inputs before committing an edit to a registered organization.
    public final void updateDetails(String name, String contact) {
        String checkedName = required(name);
        String checkedContact = checkedContact(contact);
        this.userName = checkedName;
        this.contact = checkedContact;
    }

    public int getId() {
        return id;
    }

    public String getUserName() {
        return userName;
    }

    public String getContact() {
        return contact;
    }

    // Donor and the two concrete recipient classes supply the role used by displayInfo().
    public abstract String getRole();

    protected abstract String getIdLabel();

    // Identity checks are scoped to records of the same type in each manager.
    boolean matchesOrganization(String name, String contactNumber) {
        return name != null && contactNumber != null
                && userName.equalsIgnoreCase(name.trim())
                && normalizeContact(contact).equals(normalizeContact(contactNumber));
    }

    public void displayInfo() {
        System.out.println("  --- Organization details ---");
        System.out.println("  Organization: " + getUserName());
        System.out.println("  " + getIdLabel() + ": " + getId());
        System.out.println("  Contact Number: " + getContact());
        System.out.println("  Role: " + getRole());
        System.out.println();
    }

    // Accept 11 digits, either together or grouped with spaces or dashes.
    static boolean isValidContact(String value) {
        if (value == null) {
            return false;
        }

        String contact = value.trim();
        return contact.matches("[0-9]{11}|[0-9]{4}-[0-9]{3}-[0-9]{4}"
                + "|[0-9]{4} [0-9]{3} [0-9]{4}");
    }

    // Keep the entered display format, but ignore spaces and dashes for duplicate checks.
    private static String normalizeContact(String value) {
        return value.replace(" ", "").replace("-", "");
    }

    private static String checkedContact(String value) {
        String contact = required(value);
        if (!isValidContact(contact)) {
            throw new IllegalArgumentException(CONTACT_FORMAT_MESSAGE);
        }

        return contact;
    }

    private static String required(String value) {
        if (value == null || value.trim().isEmpty()) {
            throw new IllegalArgumentException("Organization name and contact are required.");
        }

        return value.trim();
    }
}
