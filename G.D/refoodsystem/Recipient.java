/** A registered organization with a named point of contact. */
public abstract class Recipient extends User {

    private String contactPerson;

    public Recipient(int id, String name, String contact, String contactPerson) {
        // User initializes the organization ID, name, and contact number.
        super(id, name, contact);
        setContactPerson(contactPerson);
    }

    public String getContactPerson() {
        return contactPerson;
    }

    public final void setContactPerson(String contactPerson) {
        this.contactPerson = checkedContactPerson(contactPerson);
    }

    public void updateDetails(String name, String contact, String contactPerson) {
        String checked = checkedContactPerson(contactPerson);
        // User.updateDetails validates and saves the two shared organization fields.
        super.updateDetails(name, contact);
        this.contactPerson = checked;
    }

    private static String checkedContactPerson(String contactPerson) {
        if (contactPerson == null || contactPerson.isBlank()) {
            throw new IllegalArgumentException("Contact person is required.");
        }

        return contactPerson.trim();
    }

    @Override
    protected String getIdLabel() {
        return "Recipient ID";
    }

    @Override
    public void displayInfo() {
        // User.displayInfo prints shared fields and calls the concrete recipient's getRole().
        super.displayInfo();
        System.out.println("  Contact Person: " + contactPerson);
    }
}
