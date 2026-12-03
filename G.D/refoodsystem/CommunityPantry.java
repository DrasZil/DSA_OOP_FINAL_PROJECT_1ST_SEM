/** Represents a community pantry that can be selected as a food request recipient. */
public class CommunityPantry extends Recipient {

    public CommunityPantry(int id, String userName, String contact, String contactPerson) {
        // Recipient stores the contact person and passes the organization details to User.
        super(id, userName, contact, contactPerson);
    }

    @Override
    public String getRole() {
        return "Community Pantry Recipient";
    }
}
