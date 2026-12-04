package courier.service;

import courier.model.ExpressShipment;
import courier.model.SameDayShipment;
import courier.model.Shipment;
import courier.model.StandardShipment;
import courier.model.Zone;

import java.util.ArrayList;
import java.util.List;

/**
 * Central place that turns a service selection plus parcel details into a
 * concrete {@link Shipment}. Keeping this in one class means the console and
 * the web front end always use exactly the same business rules.
 */
public final class QuoteService {

    private QuoteService() {
        // Utility class - no instances needed.
    }

    public static Shipment create(ServiceType type, double weightKg, Zone zone) {
        if (type == null) {
            throw new IllegalArgumentException("Please select a courier service.");
        }
        return switch (type) {
            case STANDARD -> new StandardShipment(weightKg, zone);
            case EXPRESS -> new ExpressShipment(weightKg, zone);
            case SAME_DAY -> new SameDayShipment(weightKg, zone);
        };
    }

    /**
     * Quotes every service that is valid for the given parcel. Same-Day is
     * skipped automatically when its zone/weight restrictions are not met.
     */
    public static List<Shipment> compare(double weightKg, Zone zone) {
        List<Shipment> quotes = new ArrayList<>();
        quotes.add(create(ServiceType.STANDARD, weightKg, zone));
        quotes.add(create(ServiceType.EXPRESS, weightKg, zone));
        try {
            quotes.add(create(ServiceType.SAME_DAY, weightKg, zone));
        } catch (IllegalArgumentException ignored) {
            // Same-Day is simply not offered for this parcel.
        }
        return quotes;
    }

    public static boolean isSameDayAvailable(double weightKg, Zone zone) {
        return (zone == Zone.LOCAL || zone == Zone.REGIONAL)
                && weightKg <= SameDayShipment.MAX_SAME_DAY_WEIGHT_KG;
    }
}
