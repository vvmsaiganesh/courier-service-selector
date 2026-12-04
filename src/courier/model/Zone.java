package courier.model;

/**
 * Destination zones with the multiplier applied to the base shipping charge.
 * Fixed sample data - no external lookup required.
 */
public enum Zone {
    LOCAL("Local", 1.00),
    REGIONAL("Regional", 1.30),
    NATIONAL("National", 1.60),
    INTERNATIONAL("International", 2.20);

    private final String label;
    private final double multiplier;

    Zone(String label, double multiplier) {
        this.label = label;
        this.multiplier = multiplier;
    }

    public String getLabel() {
        return label;
    }

    public double getMultiplier() {
        return multiplier;
    }

    @Override
    public String toString() {
        return label;
    }
}
