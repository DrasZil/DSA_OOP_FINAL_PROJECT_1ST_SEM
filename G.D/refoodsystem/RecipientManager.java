import java.util.ArrayList;
import java.util.List;

public class RecipientManager {
    private final List<Recipient> RECIPIENTS = new ArrayList<>();
    private final List<FoodRequest> REQUESTS = new ArrayList<>();
    private int nextRequestId = 1;
    private int nextRecipientId = 1;

    public Recipient registerRecipient(int type, String name, String contact) {
        Recipient recipient = switch (type) {
            case 1 -> new CommunityPantry(nextRecipientId, name, contact);
            case 2 -> new CharityOrganization(nextRecipientId, name, contact);
            default -> throw new IllegalArgumentException("Unknown organization type.");
        };
        RECIPIENTS.add(recipient);
        nextRecipientId++;
        return recipient;
    }

    public Recipient findRecipient(int id) {
        for (Recipient recipient : RECIPIENTS) {
            if (recipient.getId() == id) {
                return recipient;
            }
        }
        throw new IllegalArgumentException("Recipient ID " + id + " was not found.");
    }

    public void displayRecipients() {
        if (RECIPIENTS.isEmpty()) {
            System.out.println("No recipients registered.");
        }
        for (Recipient recipient : RECIPIENTS) {
            recipient.displayInfo();
        }
    }

    public List<Recipient> getRecipients() {
        return List.copyOf(RECIPIENTS);
    }

    public void updateRecipient(int id, String name, String contact) {
        findRecipient(id).updateDetails(name, contact);
    }

    public void deleteRecipient(int id) {
        Recipient record = findRecipient(id);
        for (FoodRequest request : REQUESTS) {
            if (request.getRecipient() == record) {
                throw new IllegalArgumentException("Delete this recipient's requests first.");
            }
        }
        RECIPIENTS.remove(record);
    }

    public FoodRequest createRequest(int recipientId, String food, double quantity, String unit) {
        FoodRequest request = new FoodRequest(nextRequestId, findRecipient(recipientId), food,
                quantity, unit, java.time.LocalDate.now());
        REQUESTS.add(request);
        nextRequestId++;
        return request;
    }

    public FoodRequest findRequest(int id) {
        for (FoodRequest request : REQUESTS) {
            if (request.getId() == id) {
                return request;
            }
        }
        throw new IllegalArgumentException("Request ID " + id + " was not found.");
    }

    public List<FoodRequest> getRequests() {
        return List.copyOf(REQUESTS);
    }

    public void updateRequest(int id, int recipientId, String food, double quantity, String unit) {
        FoodRequest original = findRequest(id);
        // Validate the replacement before swapping it into the same position.
        FoodRequest updated = new FoodRequest(id, findRecipient(recipientId), food, quantity,
                unit, original.getRequestDate());
        REQUESTS.set(REQUESTS.indexOf(original), updated);
    }

    public void deleteRequest(int id) {
        REQUESTS.remove(findRequest(id));
    }
}
