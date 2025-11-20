import java.util.ArrayList;

public class Platform {

    private UserDirectory<Customer> customers;
    private UserDirectory<Freelancer> freelancers;

    // OPTIMIZATION: Group freelancers by service type to avoid O(N) scan in requestJob.
    // Index = ServiceType.ordinal(). Value = List of freelancers for that service.
    // We use an array of ArrayLists instead of a Map to comply with restrictions.
    private ArrayList<Freelancer>[] serviceIndex;

    @SuppressWarnings("unchecked")
    public Platform() {
        this.customers = new UserDirectory<>();
        this.freelancers = new UserDirectory<>();

        // Initialize the service index buckets
        // There are exactly 10 service types, but using values().length is safer
        int numServices = ServiceType.values().length;
        this.serviceIndex = (ArrayList<Freelancer>[]) new ArrayList[numServices];
        for (int i = 0; i < numServices; i++) {
            this.serviceIndex[i] = new ArrayList<>();
        }
    }

    // ----- Helper: ID uniqueness across both dirs -----

    private boolean idExistsAnywhere(String id) {
        if (id == null) return false;
        return customers.containsId(id) || freelancers.containsId(id);
    }

    // ----- register customer -----

    public String registerCustomer(String customerID) {
        if (customerID == null || customerID.isEmpty() || idExistsAnywhere(customerID)) {
            return "Some error occurred in register customer.";
        }

        Customer c = new Customer(customerID);
        if (!customers.add(c)) {
            return "Some error occurred in register customer.";
        }

        return "registered customer " + customerID;
    }

    // ----- register freelancer -----

    public String registerFreelancer(String freelancerID,
                                     String serviceTypeName,
                                     int price,
                                     int T, int C, int R, int E, int A) {

        if (freelancerID == null || freelancerID.isEmpty() || idExistsAnywhere(freelancerID)) {
            return "Some error occurred in register freelancer.";
        }

        ServiceType serviceType = ServiceType.fromString(serviceTypeName);
        if (serviceType == null) {
            return "Some error occurred in register freelancer.";
        }

        if (price <= 0) {
            return "Some error occurred in register freelancer.";
        }

        if (!isValidSkill(T) || !isValidSkill(C) || !isValidSkill(R)
                || !isValidSkill(E) || !isValidSkill(A)) {
            return "Some error occurred in register freelancer.";
        }

        SkillProfile skills = new SkillProfile(T, C, R, E, A);
        Freelancer f = new Freelancer(freelancerID, serviceType, price, skills);

        if (!freelancers.add(f)) {
            return "Some error occurred in register freelancer.";
        }

        // OPTIMIZATION: Add to the specific bucket for this service
        // This allows O(1) access to the list of relevant freelancers later
        serviceIndex[serviceType.ordinal()].add(f);

        return "registered freelancer " + freelancerID;
    }

    // ----- employ -----

    public String employ(String customerID, String freelancerID) {
        if (customerID == null || customerID.isEmpty()
                || freelancerID == null || freelancerID.isEmpty()) {
            return "Some error occurred in employ.";
        }

        Customer customer = customers.getById(customerID);
        Freelancer freelancer = freelancers.getById(freelancerID);

        if (customer == null || freelancer == null) {
            return "Some error occurred in employ.";
        }

        if (customer.isBlacklisted(freelancerID)) {
            return "Some error occurred in employ.";
        }

        if (!freelancer.isAvailable()) {
            return "Some error occurred in employ.";
        }

        // Create employment relationship
        freelancer.startEmployment(customerID);
        customer.addActiveFreelancer(freelancerID);
        customer.incrementEmploymentCount();  // count every employment once

        String serviceText = freelancer.getServiceType().getText();
        return customerID + " employed " + freelancerID + " for " + serviceText;
    }

    // ----- cancel by customer -----

    public String cancelByCustomer(String customerID, String freelancerID) {
        if (customerID == null || customerID.isEmpty()
                || freelancerID == null || freelancerID.isEmpty()) {
            return "Some error occurred in cancel by customer.";
        }

        Customer customer = customers.getById(customerID);
        Freelancer freelancer = freelancers.getById(freelancerID);

        if (customer == null || freelancer == null) {
            return "Some error occurred in cancel by customer.";
        }

        if (!customer.isCurrentlyEmploying(freelancerID)
                || !customerID.equals(freelancer.getCurrentCustomerId())) {
            return "Some error occurred in cancel by customer.";
        }

        // no rating change, just cancellation count and availability
        freelancer.applyCustomerCancellation();
        customer.removeActiveFreelancer(freelancerID);
        //customer.applyCancellationPenalty(); // Penalty is applied here per spec

        return "cancelled by customer: " + customerID + " cancelled " + freelancerID;
    }

    // ----- cancel by freelancer -----

    public String cancelByFreelancer(String freelancerID) {
        if (freelancerID == null || freelancerID.isEmpty()) {
            return "Some error occurred in cancel by freelancer";
        }

        Freelancer freelancer = freelancers.getById(freelancerID);
        if (freelancer == null) {
            return "Some error occurred in cancel by freelancer";
        }

        String customerID = freelancer.getCurrentCustomerId();
        if (customerID == null) {
            return "Some error occurred in cancel by freelancer";
        }

        Customer customer = customers.getById(customerID);
        if (customer == null || !customer.isCurrentlyEmploying(freelancerID)) {
            return "Some error occurred in cancel by freelancer";
        }

        // Apply freelancer-side cancellation: rating update (0★), skills -3, availability reset
        freelancer.applyFreelancerCancellation();

        // Remove from customer's active list
        customer.removeActiveFreelancer(freelancerID);

        // Base log line
        String result = "cancelled by freelancer: " + freelancerID + " cancelled " + customerID;

        // Check for platform-level ban: 5 or more freelancer-initiated cancellations
        int cancels = freelancer.getFreelancerCancelCount();
        if (!freelancer.isPlatformBanned() && cancels >= 5) {
            // Mark as banned so we don't log again for this freelancer
            freelancer.markPlatformBanned();
            // Append required log on a new line
            result += System.lineSeparator() + "platform banned freelancer: " + freelancerID;
        }

        return result;
    }


    // ----- complete and rate -----

    public String completeAndRate(String freelancerID, int rating) {
        if (freelancerID == null || freelancerID.isEmpty()) {
            return "Some error occurred in complete and rate.";
        }
        if (rating < 0 || rating > 5) {
            return "Some error occurred in complete and rate.";
        }

        Freelancer freelancer = freelancers.getById(freelancerID);
        if (freelancer == null) {
            return "Some error occurred in complete and rate.";
        }

        String customerID = freelancer.getCurrentCustomerId();
        if (customerID == null) {
            return "Some error occurred in complete and rate.";
        }

        Customer customer = customers.getById(customerID);
        if (customer == null || !customer.isCurrentlyEmploying(freelancerID)) {
            return "Some error occurred in complete and rate.";
        }

        // Loyalty discount based on current tier BEFORE this payment
        String tier = customer.getLoyaltyTier();
        double subsidy;
        switch (tier) {
            case "SILVER":
                subsidy = 0.05;
                break;
            case "GOLD":
                subsidy = 0.10;
                break;
            case "PLATINUM":
                subsidy = 0.15;
                break;
            case "BRONZE":
            default:
                subsidy = 0.0;
                break;
        }

        int price = freelancer.getPrice();
        long customerPayment = (long) Math.floor(price * (1.0 - subsidy));
        if (customerPayment < 0) customerPayment = 0;

        // Add the discounted amount, not full price
        customer.addSpent(customerPayment);

        customer.removeActiveFreelancer(freelancerID);

        freelancer.applyCompletion(rating);

        return freelancerID + " completed job for " + customerID + " with rating " + rating;
    }

    // ------------- Type 2: request job -------------

    public String requestJob(String customerID, String serviceTypeName, int numCandidates) {
        // Basic validation
        if (customerID == null || customerID.isEmpty()
                || serviceTypeName == null || serviceTypeName.isEmpty()
                || numCandidates <= 0) {
            return "Some error occurred in request job.";
        }

        Customer customer = customers.getById(customerID);
        ServiceType service = ServiceType.fromString(serviceTypeName);

        if (customer == null || service == null) {
            return "Some error occurred in request job.";
        }

        // OPTIMIZATION: Get only freelancers for the specific service from the index
        // This is O(1) to retrieve the list, and O(M) to iterate, where M << N.
        // This avoids the O(N) scan of the entire directory.
        ArrayList<Freelancer> candidates = serviceIndex[service.ordinal()];

        // Top-K selection without sorting the whole list
        int K = numCandidates;
        Freelancer[] best = new Freelancer[K];
        int[] bestScore = new int[K];
        for (int i = 0; i < K; i++) {
            best[i] = null;
            bestScore[i] = -1; // "empty"
        }

        // Scan ONLY candidates for this service
        for (Freelancer f : candidates) {
            if (!f.isAvailable()) continue;
            if (f.isPlatformBanned()) continue; // Important: Skip banned users

            // OPTIMIZATION: customer.isBlacklisted is now O(1) due to HashSet in Customer.java
            if (customer.isBlacklisted(f.getId())) continue;

            int score = f.computeCompositeScore(service);

            // Insert into top-K array in descending order by score, then lexicographically by id
            for (int i = 0; i < K; i++) {
                if (best[i] == null) {
                    // empty slot: put here
                    best[i] = f;
                    bestScore[i] = score;
                    break;
                } else {
                    int curScore = bestScore[i];
                    Freelancer curF = best[i];

                    if (score > curScore ||
                            (score == curScore && f.getId().compareTo(curF.getId()) < 0)) {
                        // Shift down from the end to make room at position i
                        for (int j = K - 1; j > i; j--) {
                            best[j] = best[j - 1];
                            bestScore[j] = bestScore[j - 1];
                        }
                        best[i] = f;
                        bestScore[i] = score;
                        break;
                    }
                }
            }
        }

        // Count how many non-null entries we actually have
        int actualCount = 0;
        for (int i = 0; i < K; i++) {
            if (best[i] != null) actualCount++;
        }

        if (actualCount == 0) {
            return "no freelancers available";
        }

        StringBuilder sb = new StringBuilder();
        sb.append("available freelancers for ")
                .append(service.getText())
                .append(" (top ").append(numCandidates).append("):\n");

        // Print up to numCandidates but only for non-null entries
        int printed = 0;
        for (int i = 0; i < K && printed < actualCount; i++) {
            Freelancer f = best[i];
            if (f == null) continue;
            int composite = bestScore[i];
            String ratingStr = String.format("%.1f", f.getAverageRating());

            sb.append(f.getId())
                    .append(" - composite: ").append(composite)
                    .append(", price: ").append(f.getPrice())
                    .append(", rating: ").append(ratingStr);

            printed++;
            if (printed < actualCount) {
                sb.append("\n");
            }
        }

        // Auto-employ BEST (best[0])
        Freelancer bestFreelancer = best[0];
        // sanity check: should not be null here
        if (bestFreelancer != null) {
            bestFreelancer.startEmployment(customerID);
            customer.addActiveFreelancer(bestFreelancer.getId());
            customer.incrementEmploymentCount();

            sb.append("\nauto-employed best freelancer: ")
                    .append(bestFreelancer.getId())
                    .append(" for customer ").append(customerID);
        }

        return sb.toString();
    }

    public String changeService(String freelancerID, String newServiceName, int newPrice) {
        if (freelancerID == null || freelancerID.isEmpty()
                || newServiceName == null || newServiceName.isEmpty()
                || newPrice <= 0) {
            return "Some error occurred in change service.";
        }

        Freelancer f = freelancers.getById(freelancerID);
        if (f == null) {
            return "Some error occurred in change service.";
        }

        ServiceType newType = ServiceType.fromString(newServiceName);
        if (newType == null) {
            return "Some error occurred in change service.";
        }

        ServiceType oldType = f.getServiceType();

        // Queue the change for next simulate month
        f.queueServiceChange(newType, newPrice);

        return "service change for " + freelancerID
                + " queued from " + oldType.getText()
                + " to " + newType.getText();
    }

    public String simulateMonth() {
        // OPTIMIZATION: Rebuild the entire service index from scratch.
        // Removing items from ArrayLists one by one is slow if many change.
        // Rebuilding is cleaner and ensures consistency.

        // 1. Clear all buckets in the index
        for (ArrayList<Freelancer> bucket : serviceIndex) {
            bucket.clear();
        }

        // 2. Process all freelancers
        for (Freelancer f : freelancers.getAll()) {
            // Apply burnout logic and actually switch service type if queued
            f.applyMonthlySimulation();

            // Now that the freelancer has their correct service type for the new month,
            // add them to the corresponding bucket in the index.
            serviceIndex[f.getServiceType().ordinal()].add(f);
        }

        return "month complete";
    }

    // ----- blacklist / unblacklist -----

    public String blacklist(String customerID, String freelancerID) {
        if (customerID == null || customerID.isEmpty()
                || freelancerID == null || freelancerID.isEmpty()) {
            return "Some error occurred in blacklist.";
        }

        Customer customer = customers.getById(customerID);
        if (customer == null) {
            return "Some error occurred in blacklist.";
        }

        Freelancer freelancer = freelancers.getById(freelancerID);
        if (freelancer == null) {
            return "Some error occurred in blacklist.";
        }

        customer.addToBlacklist(freelancerID);
        return customerID + " blacklisted " + freelancerID;
    }

    public String unblacklist(String customerID, String freelancerID) {
        if (customerID == null || customerID.isEmpty()) {
            return "Some error occurred in unblacklist.";
        }

        Customer customer = customers.getById(customerID);
        if (customer == null) {
            return "Some error occurred in unblacklist.";
        }

        // must actually be blacklisted
        if (!customer.isBlacklisted(freelancerID)) {
            return "Some error occurred in unblacklist.";
        }

        customer.removeFromBlacklist(freelancerID);
        return customerID + " unblacklisted " + freelancerID;
    }

    // ----- queries -----

    public String queryFreelancer(String freelancerID) {
        if (freelancerID == null || freelancerID.isEmpty()) {
            return "Some error occurred in query freelancer.";
        }

        Freelancer f = freelancers.getById(freelancerID);
        if (f == null) {
            return "Some error occurred in query freelancer.";
        }

        String service = f.getServiceType().getText();
        int price = f.getPrice();
        String ratingStr = String.format("%.1f", f.getAverageRating());
        int completed = f.getCompletedCount();
        int cancelled = f.getCancelledCount();
        String skillsStr = f.getSkills().toString();
        String availableStr = f.isAvailable() ? "yes" : "no";
        String burnoutStr = f.isBurnout() ? "yes" : "no";

        return freelancerID + ": " + service
                + ", price: " + price
                + ", rating: " + ratingStr
                + ", completed: " + completed
                + ", cancelled: " + cancelled
                + ", skills: " + skillsStr
                + ", available: " + availableStr
                + ", burnout: " + burnoutStr;
    }

    public String queryCustomer(String customerID) {
        if (customerID == null || customerID.isEmpty()) {
            return "Some error occurred in query customer.";
        }

        Customer c = customers.getById(customerID);
        if (c == null) {
            return "Some error occurred in query customer.";
        }

        long spent = c.getTotalSpent();
        String tier = c.getLoyaltyTier();
        int blacklistCount = c.getBlacklistCount();
        int totalEmpCount = c.getTotalEmploymentCount();

        return customerID

                + ": total spent: $" + spent
                + ", loyalty tier: " + tier
                + ", blacklisted freelancer count: " + blacklistCount
                + ", total employment count: " + totalEmpCount;
    }

    // ----- skill validation -----

    private boolean isValidSkill(int x) {
        return x >= 0 && x <= 100;
    }
}
