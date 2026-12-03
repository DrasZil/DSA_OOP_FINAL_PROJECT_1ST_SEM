import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Owns recipient registrations and the requests they submit. */
public class RecipientManager {

    private final List<Recipient> recipients = new ArrayList<>();
    private final List<FoodRequest> requests = new ArrayList<>();

    // Recipient directory: the menu choice determines which Recipient subclass is created.
    public Recipient registerRecipient(int type, String name, String contact,
            String contactPerson) {
        int id = lowestFreeRecipientId();
        Recipient recipient = switch (type) {
            case 1 -> new CommunityPantry(id, name, contact, contactPerson);
            case 2 -> new CharityOrganization(id, name, contact, contactPerson);
            default -> throw new IllegalArgumentException("Unknown organization type.");
        };

        requireUniqueRecipient(recipient.getUserName(), recipient.getContact(), null);
        recipients.add(recipient);
        // Keep the directory in ID order, since a reused ID can be lower than existing ones.
        recipients.sort(Comparator.comparingInt(Recipient::getId));
        return recipient;
    }

    // A deleted recipient's ID is free again. Recipients with requests can't be deleted, so no
    // request ever ends up pointing at a reused ID.
    private int lowestFreeRecipientId() {
        int id = 1;
        while (isRecipientIdUsed(id)) {
            id++;
        }

        return id;
    }

    private boolean isRecipientIdUsed(int id) {
        for (Recipient recipient : recipients) {
            if (recipient.getId() == id) {
                return true;
            }
        }

        return false;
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
        // The ID is only a label. The request order puts a new request at the back of the queue.
        FoodRequest request = new FoodRequest(lowestFreeRequestId(), findRecipient(recipientId),
                food, quantity, unit, LocalDate.now(), requests.size() + 1);
        requests.add(request);
        return request;
    }

    // A deleted request's ID is free again. A request with distributions can't be deleted,
    // so no distribution ever ends up pointing at a reused ID.
    private int lowestFreeRequestId() {
        int id = 1;
        while (isRequestIdUsed(id)) {
            id++;
        }

        return id;
    }

    private boolean isRequestIdUsed(int id) {
        for (FoodRequest request : requests) {
            if (request.getId() == id) {
                return true;
            }
        }

        return false;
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

    public void updateRequest(int id, int recipientId, String food, double quantity,
            String unit) {
        FoodRequest original = findRequest(id);
        if (original.hasAllocations()) {
            throw new IllegalArgumentException(FoodRequest.EDIT_LOCK_MESSAGE);
        }

        // Preserve the ID, creation date, request order, and list position when replacing an
        // unallocated request.
        FoodRequest updated = new FoodRequest(id, findRecipient(recipientId), food, quantity,
                unit, original.getRequestDate(), original.getRequestOrder());
        requests.set(requests.indexOf(original), updated);
    }

    public void deleteRequest(int id) {
        FoodRequest request = findRequest(id);
        // Distribution history keeps pointing at this request, so it must stay.
        if (request.hasAllocations()) {
            throw new IllegalArgumentException(FoodRequest.DELETE_LOCK_MESSAGE);
        }

        requests.remove(request);
        // Close the gap in the queue: every later request moves up one spot.
        for (FoodRequest later : requests) {
            if (later.getRequestOrder() > request.getRequestOrder()) {
                later.moveUpOneSpot();
            }
        }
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
