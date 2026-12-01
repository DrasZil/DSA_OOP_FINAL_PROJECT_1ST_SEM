import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Provides sorted copies of donations and requests without changing manager order. */
public class SortingManager {
    public List<Donation> sortDonationsByExpiry(List<Donation> donations) {
        List<Donation> sorted = new ArrayList<>(donations);
        sorted.sort(Comparator.comparing((Donation donation) -> donation.getFoodItem().getExpiryDate())
                .thenComparing(donation -> donation.getFoodItem().getName(), String.CASE_INSENSITIVE_ORDER));
        return List.copyOf(sorted);
    }

    public List<FoodRequest> sortRequestsByDate(List<FoodRequest> requests) {
        List<FoodRequest> sorted = new ArrayList<>(requests);
        sorted.sort(Comparator.comparing(FoodRequest::getRequestDate)
                .thenComparingInt(FoodRequest::getId));
        return List.copyOf(sorted);
    }
}
