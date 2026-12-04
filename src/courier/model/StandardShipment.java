package courier.model;

/** Economy courier service: lowest price, slowest delivery window. */
public final class StandardShipment extends Shipment {

    public StandardShipment(double weightKg, Zone zone) {
        super(weightKg, zone);
    }

    @Override
    public String getServiceName() {
        return "Standard";
    }

    @Override
    protected double getBaseFee() {
        return 50.0;
    }

    @Override
    protected double getPerKgRate() {
        return 20.0;
    }

    @Override
    public String getEstimatedDelivery() {
        return "5-7 business days";
    }
}
