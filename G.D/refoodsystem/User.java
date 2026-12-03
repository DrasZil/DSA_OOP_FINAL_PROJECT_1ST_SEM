/** Common registration fields for both donors and recipients. */
public abstract class User {

    static final String CONTACT_FORMAT_MESSAGE =
            "Contact number may only contain digits, spaces, dashes, dots, parentheses,"
                    + " and a leading +.";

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
                && userName.equalsIgnoreCase(name.trim()) && contact.equals(contactNumber.trim());
    }

    public void displayInfo() {
        System.out.println("  --- Organization details ---");
        System.out.println("  Organization: " + getUserName());
        System.out.println("  " + getIdLabel() + ": " + getId());
        System.out.println("  Contact Number: " + getContact());
        System.out.println("  Role: " + getRole());
        System.out.println();
    }

    // Digits plus the usual separators; the length is deliberately not restricted.
    static boolean isValidContact(String value) {
        if (value == null) {
            return false;
        }

        String contact = value.trim();
        return contact.matches("\\+?[0-9 ()\\-.]+") && contact.matches(".*[0-9].*");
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
