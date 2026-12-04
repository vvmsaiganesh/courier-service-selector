package courier.service;

/** The three services offered by the courier office. */
public enum ServiceType {
    STANDARD("Standard"),
    EXPRESS("Express"),
    SAME_DAY("Same-Day");

    private final String label;

    ServiceType(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    /** Converts form/console input such as "same_day" into an enum value. */
    public static ServiceType fromCode(String code) {
        if (code == null || code.isBlank()) {
            throw new IllegalArgumentException("Please select a courier service.");
        }
        try {
            return ServiceType.valueOf(code.trim().toUpperCase().replace('-', '_'));
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("Unknown courier service: " + code);
        }
    }
}
