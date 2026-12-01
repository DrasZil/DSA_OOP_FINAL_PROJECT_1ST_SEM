/** Represents a charity that can submit multiple food requests. */
public class CharityOrganization extends Recipient {

    public CharityOrganization(int id, String userName, String contact, String contactPerson) {
        super(id, userName, contact, contactPerson);
    }

    @Override
    public String getRole() {
        return "Charity Organization Recipient";
    }
}
