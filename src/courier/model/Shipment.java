package courier.model;

/**
 * Base class for every courier service.
 *
 * <p>Encapsulation: the parcel weight and destination zone are private and can
 * only be read through public getters. Validation happens once in the
 * constructor, so an invalid Shipment can never exist.</p>
 *
 * <p>Polymorphism: {@link #calculateCharge()} uses the rates supplied by each
 * subclass, and each subclass overrides the service-specific methods.</p>
 */
public abstract class Shipment {

    public static final double MIN_WEIGHT_KG = 0.1;
    public static final double MAX_WEIGHT_KG = 100.0;

    private final double weightKg;
    private final Zone zone;

    protected Shipment(double weightKg, Zone zone) {
        if (zone == null) {
            throw new IllegalArgumentException("Please select a destination zone.");
        }
        if (Double.isNaN(weightKg) || Double.isInfinite(weightKg)
                || weightKg < MIN_WEIGHT_KG || weightKg > MAX_WEIGHT_KG) {
            throw new IllegalArgumentException(String.format(
                    "Parcel weight must be between %.1f kg and %.1f kg.",
                    MIN_WEIGHT_KG, MAX_WEIGHT_KG));
        }
        this.weightKg = weightKg;
        this.zone = zone;
    }

    public final double getWeightKg() {
        return weightKg;
    }

    public final Zone getZone() {
        return zone;
    }

    /** Human-readable service name, e.g. "Express". */
    public abstract String getServiceName();

    /** Fixed handling fee for the service. */
    protected abstract double getBaseFee();

    /** Charge added for every kilogram of parcel weight. */
    protected abstract double getPerKgRate();

    /** Fixed delivery window shown to the customer. */
    public abstract String getEstimatedDelivery();

    /**
     * Template method: every service shares the same pricing formula but
     * supplies its own rates through overriding.
     *
     * <pre>charge = (base fee + weight x per-kg rate) x zone multiplier</pre>
     */
    public double calculateCharge() {
        double raw = (getBaseFee() + weightKg * getPerKgRate()) * zone.getMultiplier();
        return Math.round(raw * 100.0) / 100.0;
    }

    public final String getFormattedCharge() {
        return "\u20B9" + String.format("%.2f", calculateCharge());
    }

    @Override
    public String toString() {
        return String.format("%s | %.2f kg | %s | %s | %s",
                getServiceName(), weightKg, zone.getLabel(),
                getEstimatedDelivery(), getFormattedCharge());
    }
}
