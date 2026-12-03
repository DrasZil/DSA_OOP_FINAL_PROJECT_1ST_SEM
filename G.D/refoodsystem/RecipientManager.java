import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** Owns recipient registrations and the requests they submit. */
public class RecipientManager {

    private final List<Recipient> recipients = new ArrayList<>();
    private final List<FoodRequest> requests = new ArrayList<>();

    private int nextRequestId = 1;
    private int nextRecipientId = 1;

    // Recipient directory: the menu choice determines which Recipient subclass is created.
    public Recipient registerRecipient(int type, String name, String contact,
            String contactPerson) {
        Recipient recipient = switch (type) {
            case 1 -> new CommunityPantry(nextRecipientId, name, contact, contactPerson);
            case 2 -> new CharityOrganization(nextRecipientId, name, contact, contactPerson);
            default -> throw new IllegalArgumentException("Unknown organization type.");
        };

        requireUniqueRecipient(recipient.getUserName(), recipient.getContact(), null);
        recipients.add(recipient);
        nextRecipientId++;
        return recipient;
    }

    public Recipient findRecipient(int id) {
        for (Recipient recipient : recipients) {
            if (recipient.getId() == id) {
                return recipient;
            }
        }

        throw new IllegalArgumentException("Recipient ID " + id + " was not found.");
    }

    public void displayRecipients() {
        if (recipients.isEmpty()) {
            System.out.println("  No recipients registered.");
        }

        for (Recipient recipient : recipients) {
            recipient.displayInfo();
        }
    }

    public List<Recipient> getRecipients() {
        return List.copyOf(recipients);
    }

    public void updateRecipient(int id, String name, String contact, String contactPerson) {
        Recipient recipient = findRecipient(id);
        requireUniqueRecipient(name, contact, recipient);
        recipient.updateDetails(name, contact, contactPerson);
    }

    public void deleteRecipient(int id) {
        Recipient record = findRecipient(id);

        for (FoodRequest request : requests) {
            if (request.getRecipient() == record) {
                throw new IllegalArgumentException("Cannot delete Recipient ID " + id
                        + " while food requests reference it."
                        + " Delete or reassign those requests first.");
            }
        }

        recipients.remove(record);
    }

    // Food requests: Main records demand here. MatchingEngine later reduces the outstanding amount.
    public FoodRequest createRequest(int recipientId, String food, double quantity, String unit) {
        FoodRequest request = new FoodRequest(nextRequestId, findRecipient(recipientId), food,
                quantity, unit, LocalDate.now());
        requests.add(request);
        nextRequestId++;
        return request;
    }

    public FoodRequest findRequest(int id) {
        for (FoodRequest request : requests) {
            if (request.getId() == id) {
                return request;
            }
        }

        throw new IllegalArgumentException("Food Request ID " + id + " was not found.");
    }

    public List<FoodRequest> getRequests() {
        return List.copyOf(requests);
    }

    public void updateRequest(int id, int recipientId, String food, double quantity, String unit) {
        FoodRequest original = findRequest(id);
        if (original.hasAllocations()) {
            throw new IllegalArgumentException(FoodRequest.EDIT_LOCK_MESSAGE);
        }

        // Preserve the ID and creation date when replacing an unallocated request.
        FoodRequest updated = new FoodRequest(id, findRecipient(recipientId), food, quantity,
                unit, original.getRequestDate());
        requests.set(requests.indexOf(original), updated);
    }

    public void deleteRequest(int id) {
        requests.remove(findRequest(id));
    }

    private void requireUniqueRecipient(String name, String contact, Recipient current) {
        for (Recipient recipient : recipients) {
            if (recipient != current && recipient.matchesOrganization(name, contact)) {
                throw new IllegalArgumentException(
                        "That organization and contact are already registered as Recipient ID "
                                + recipient.getId()
                                + ". Use its existing record or enter different details.");
            }
        }
    }
}
