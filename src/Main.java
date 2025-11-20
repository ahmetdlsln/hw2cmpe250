import java.io.*;
import java.util.Locale;

/**
 * Main entry point for GigMatch Pro platform.
 */
public class Main {
    private static Platform platform = new Platform();

    public static void main(String[] args) {
        Locale.setDefault(Locale.US);
        if (args.length != 2) {
            System.err.println("Usage: java Main <input_file> <output_file>");
            System.exit(1);
        }

        String inputFile = args[0];
        String outputFile = args[1];

        try (BufferedReader reader = new BufferedReader(new FileReader(inputFile));
             BufferedWriter writer = new BufferedWriter(new FileWriter(outputFile))) {

            String line;
            while ((line = reader.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty()) {
                    continue;
                }

                processCommand(line, writer);
            }

        } catch (IOException e) {
            System.err.println("Error reading/writing files: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private static void processCommand(String command, BufferedWriter writer)
            throws IOException {

        String[] parts = command.split("\\s+");
        String operation = parts[0];

        try {
            String result = "";

            switch (operation) {
                case "register_customer":
                    if (parts.length != 2) {
                        result = "Some error occurred in register customer.";
                    } else {
                        String customerID = parts[1];
                        result = platform.registerCustomer(customerID);
                    }
                    // Format: register_customer customerID
                    break;

                case "register_freelancer":
                    if (parts.length != 9) {
                        result = "Some error occurred in register freelancer.";
                    } else {
                        String freelancerID = parts[1];
                        String serviceName = parts[2];      // e.g., "web_dev"
                        int basePrice = Integer.parseInt(parts[3]);
                        int T = Integer.parseInt(parts[4]);
                        int C = Integer.parseInt(parts[5]);
                        int R = Integer.parseInt(parts[6]);
                        int E = Integer.parseInt(parts[7]);
                        int A = Integer.parseInt(parts[8]);

                        result = platform.registerFreelancer(
                                freelancerID, serviceName, basePrice,
                                T, C, R, E, A
                        );
                    }
                    // Format: register_freelancer freelancerID serviceName basePrice T C R E A
                    break;

                case "request_job":

                    if (parts.length != 4) {
                        result = "Some error occurred in request job.";
                    } else {
                        String customerID = parts[1];
                        String serviceName = parts[2];
                        int topK;
                        try {
                            topK = Integer.parseInt(parts[3]);
                        } catch (NumberFormatException e) {
                            result = "Some error occurred in request job.";
                            break;
                        }
                        result = platform.requestJob(customerID, serviceName, topK);
                    }
                    // Format: request_job customerID serviceName topK
                    break;

                case "employ_freelancer":
                    if (parts.length != 3) {
                        result = "Some error occurred in employ.";
                    } else {
                        String customerID = parts[1];
                        String freelancerID = parts[2];
                        result = platform.employ(customerID, freelancerID);
                    }
                    // Format: employ_freelancer customerID freelancerID
                    break;

                case "complete_and_rate":
                    if (parts.length != 3) {
                        result = "Some error occurred in complete and rate.";
                    } else {
                        String freelancerID = parts[1];
                        int rating = Integer.parseInt(parts[2]);
                        result = platform.completeAndRate(freelancerID, rating);
                    }
                    // Format: complete_and_rate freelancerID rating
                    break;

                case "cancel_by_freelancer":
                    if (parts.length != 2) {
                        result = "Some error occurred in cancel by freelancer";
                    } else {
                        String freelancerID = parts[1];
                        result = platform.cancelByFreelancer(freelancerID);
                    }
                    // Format: cancel_by_freelancer freelancerID
                    break;

                case "cancel_by_customer":
                    if (parts.length != 3) {
                        result = "Some error occurred in cancel by customer.";
                    } else {
                        String customerID = parts[1];
                        String freelancerID = parts[2];
                        result = platform.cancelByCustomer(customerID, freelancerID);
                    }
                    // Format: cancel_by_customer customerID freelancerID
                    break;

                case "blacklist":
                    if (parts.length != 3) {
                        result = "Some error occurred in blacklist.";
                    } else {
                        String customerID = parts[1];
                        String freelancerID = parts[2];
                        result = platform.blacklist(customerID, freelancerID);
                    }
                    // Format: blacklist customerID freelancerID
                    break;

                case "unblacklist":
                    if (parts.length != 3) {
                        result = "Some error occurred in unblacklist.";
                    } else {
                        String customerID = parts[1];
                        String freelancerID = parts[2];
                        result = platform.unblacklist(customerID, freelancerID);
                    }
                    // Format: unblacklist customerID freelancerID
                    break;

                case "change_service":
                    if (parts.length != 4) {
                        result = "Some error occurred in change service.";
                    } else {
                        String freelancerID = parts[1];
                        String newService = parts[2];
                        int newPrice;
                        try {
                            newPrice = Integer.parseInt(parts[3]);
                        } catch (NumberFormatException e) {
                            result = "Some error occurred in change service.";
                            break;
                        }
                        result = platform.changeService(freelancerID, newService, newPrice);
                    }
                    // Format: change_service freelancerID newService newPrice
                    break;

                case "simulate_month":
                    result = platform.simulateMonth();
                    // Format: simulate_month
                    break;

                case "query_freelancer":
                    if (parts.length != 2) {
                        result = "Some error occurred in query freelancer.";
                    } else {
                        String freelancerID = parts[1];
                        result = platform.queryFreelancer(freelancerID);
                    }
                    // Format: query_freelancer freelancerID
                    break;

                case "query_customer":
                    if (parts.length != 2) {
                        result = "Some error occurred in query customer.";
                    } else {
                        String customerID = parts[1];
                        result = platform.queryCustomer(customerID);
                    }
                    // Format: query_customer customerID
                    break;

                case "update_skill":
                    // Format: update_skill freelancerID T C R E A
                    break;

                default:
                    result = "Unknown command: " + operation;
            }

            writer.write(result);
            writer.newLine();

        } catch (Exception e) {
            writer.write("Error processing command: " + command);
            writer.newLine();
        }
    }
}