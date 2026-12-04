package courier;

import courier.model.Shipment;
import courier.model.Zone;
import courier.service.QuoteService;
import courier.service.ServiceType;

import java.util.List;
import java.util.Scanner;

/**
 * Console front end for the Courier Service Type Selector.
 * All pricing and validation is delegated to the model/service classes.
 */
public final class Main {

    private static final Scanner INPUT = new Scanner(System.in);

    private Main() {
    }

    public static void main(String[] args) {
        System.out.println();
        System.out.println("==============================================");
        System.out.println("   WAYPOINT  |  SERVICE TYPE SELECTOR");
        System.out.println("   Logistics & Smart Transport");
        System.out.println("==============================================");

        boolean running = true;
        while (running) {
            printMenu();
            int choice = readInt("Choose an option (0-4): ", 0, 4);

            if (choice == 0) {
                running = false;
                break;
            }

            System.out.println();
            double weight = readWeight();
            Zone zone = readZone();

            if (choice == 4) {
                printComparison(weight, zone);
            } else {
                ServiceType type = switch (choice) {
                    case 1 -> ServiceType.STANDARD;
                    case 2 -> ServiceType.EXPRESS;
                    case 3 -> ServiceType.SAME_DAY;
                    default -> throw new IllegalStateException("Unexpected choice: " + choice);
                };
                printQuote(type, weight, zone);
            }

            System.out.print("\nGet another quote? (y/n): ");
            String answer = INPUT.nextLine().trim();
            running = answer.equalsIgnoreCase("y") || answer.equalsIgnoreCase("yes");
        }

        System.out.println("\nThank you for choosing Waypoint. Goodbye!");
    }

    private static void printMenu() {
        System.out.println();
        System.out.println("1. Standard  - 5-7 business days");
        System.out.println("2. Express   - 2-3 business days");
        System.out.println("3. Same-Day  - same day (Local/Regional, up to 25 kg)");
        System.out.println("4. Compare all services");
        System.out.println("0. Exit");
    }

    private static void printQuote(ServiceType type, double weight, Zone zone) {
        try {
            Shipment shipment = QuoteService.create(type, weight, zone);
            System.out.println("\n------------- YOUR QUOTE -------------");
            System.out.println("Service         : " + shipment.getServiceName());
            System.out.println("Parcel weight   : " + String.format("%.2f kg", shipment.getWeightKg()));
            System.out.println("Destination     : " + shipment.getZone().getLabel() + " zone");
            System.out.println("Delivery window : " + shipment.getEstimatedDelivery());
            System.out.println("Total charge    : " + shipment.getFormattedCharge());
            System.out.println("--------------------------------------");
        } catch (IllegalArgumentException ex) {
            System.out.println("\nCannot create quote: " + ex.getMessage());
        }
    }

    private static void printComparison(double weight, Zone zone) {
        List<Shipment> quotes = QuoteService.compare(weight, zone);

        System.out.println("\n----- SERVICE COMPARISON -----");
        System.out.printf("%-10s %-32s %12s%n", "SERVICE", "DELIVERY", "CHARGE");
        System.out.println("---------------------------------------------------------");
        for (Shipment shipment : quotes) {
            System.out.printf("%-10s %-32s %12s%n",
                    shipment.getServiceName(),
                    shipment.getEstimatedDelivery(),
                    shipment.getFormattedCharge());
        }
        System.out.println("---------------------------------------------------------");

        if (!QuoteService.isSameDayAvailable(weight, zone)) {
            System.out.println("Note: Same-Day is unavailable for this zone/weight.");
        }
        System.out.println("Charge = (base fee + weight x per-kg rate) x zone multiplier.");
    }

    private static double readWeight() {
        while (true) {
            System.out.print("Parcel weight in kg (0.1 - 100.0): ");
            String value = INPUT.nextLine().trim();
            try {
                double weight = Double.parseDouble(value);
                if (weight >= Shipment.MIN_WEIGHT_KG && weight <= Shipment.MAX_WEIGHT_KG) {
                    return weight;
                }
                System.out.printf("Weight must be between %.1f and %.1f kg.%n",
                        Shipment.MIN_WEIGHT_KG, Shipment.MAX_WEIGHT_KG);
            } catch (NumberFormatException ex) {
                System.out.println("Invalid number. Please try again.");
            }
        }
    }

    private static Zone readZone() {
        System.out.println("\nDestination zone:");
        System.out.println("1. Local");
        System.out.println("2. Regional");
        System.out.println("3. National");
        System.out.println("4. International");
        int choice = readInt("Choose a zone (1-4): ", 1, 4);
        return switch (choice) {
            case 1 -> Zone.LOCAL;
            case 2 -> Zone.REGIONAL;
            case 3 -> Zone.NATIONAL;
            default -> Zone.INTERNATIONAL;
        };
    }

    private static int readInt(String prompt, int min, int max) {
        while (true) {
            System.out.print(prompt);
            String value = INPUT.nextLine().trim();
            try {
                int number = Integer.parseInt(value);
                if (number >= min && number <= max) {
                    return number;
                }
                System.out.printf("Please enter a number from %d to %d.%n", min, max);
            } catch (NumberFormatException ex) {
                System.out.println("Invalid number. Please try again.");
            }
        }
    }
}
