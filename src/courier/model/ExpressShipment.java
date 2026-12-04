package courier.model;

/** Priority courier service: faster delivery for a higher charge. */
public final class ExpressShipment extends Shipment {

    public ExpressShipment(double weightKg, Zone zone) {
        super(weightKg, zone);
    }

    @Override
    public String getServiceName() {
        return "Express";
    }

    @Override
    protected double getBaseFee() {
        return 120.0;
    }

    @Override
    protected double getPerKgRate() {
        return 35.0;
    }

    @Override
    public String getEstimatedDelivery() {
        return "2-3 business days";
    }
}
