import java.util.ArrayList;
import java.util.List;

/** Provides sorted copies of donations and requests without changing manager order. */
public class SortingManager {

    public List<Donation> sortDonationsByExpiry(List<Donation> donations) {
        List<Donation> sorted = new ArrayList<>(donations);
        sorted.sort(SortingManager::compareDonations);
        return List.copyOf(sorted);
    }

    public List<FoodRequest> sortRequestsByDate(List<FoodRequest> requests) {
        List<FoodRequest> sorted = new ArrayList<>(requests);
        sorted.sort(SortingManager::compareRequests);
        return List.copyOf(sorted);
    }

    // Comparison rules: List.sort calls these methods to order records and break ties.
    private static int compareDonations(Donation first, Donation second) {
        FoodItem firstFood = first.getFoodItem();
        FoodItem secondFood = second.getFoodItem();
        int expiryOrder = firstFood.getExpiryDate().compareTo(secondFood.getExpiryDate());
        if (expiryOrder != 0) {
            return expiryOrder;
        }

        return firstFood.getName().compareToIgnoreCase(secondFood.getName());
    }

    private static int compareRequests(FoodRequest first, FoodRequest second) {
        int dateOrder = first.getRequestDate().compareTo(second.getRequestDate());
        if (dateOrder != 0) {
            return dateOrder;
        }

        // IDs can be reused after a delete, so submission order breaks same-day ties.
        return Integer.compare(first.getSubmissionOrder(), second.getSubmissionOrder());
    }
}
