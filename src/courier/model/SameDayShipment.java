package courier.model;

/**
 * Premium same-day service. Business rules are enforced in the constructor:
 * only Local/Regional zones and parcels up to 25 kg are accepted.
 */
public final class SameDayShipment extends Shipment {

    public static final double MAX_SAME_DAY_WEIGHT_KG = 25.0;

    public SameDayShipment(double weightKg, Zone zone) {
        super(weightKg, zone);

        if (zone != Zone.LOCAL && zone != Zone.REGIONAL) {
            throw new IllegalArgumentException(
                    "Same-Day service is available only for Local and Regional zones.");
        }
        if (weightKg > MAX_SAME_DAY_WEIGHT_KG) {
            throw new IllegalArgumentException(String.format(
                    "Same-Day service supports parcels up to %.1f kg.",
                    MAX_SAME_DAY_WEIGHT_KG));
        }
    }

    @Override
    public String getServiceName() {
        return "Same-Day";
    }

    @Override
    protected double getBaseFee() {
        return 250.0;
    }

    @Override
    protected double getPerKgRate() {
        return 60.0;
    }

    @Override
    public String getEstimatedDelivery() {
        return "Same day (by 8:00 PM today)";
    }
}
