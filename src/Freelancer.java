public class Freelancer implements Identifiable {

    private final String id;

    private ServiceType serviceType;
    private int price;
    private SkillProfile skills;
    private int jobsCompletedThisMonth;

    // queued change_service request (applied at simulate month)
    private ServiceType pendingServiceType;
    private Integer pendingPrice;

    // rating & counters
    private double averageRating;    // current average rating
    private int ratingCount;         // number of ratings (includes implicit 5★)
    private int completedCount;      // completed jobs
    private int cancelledCount;      // total cancelled jobs (customer + freelancer)
    private int freelancerCancelCount;   // count of cancellations initiated by this freelancer
    private boolean platformBanned;
    // availability & employment
    private boolean available;
    private boolean burnout;         // Type1: always false
    private String currentCustomerId; // null if not employed

    public Freelancer(String id, ServiceType serviceType, int price, SkillProfile skills) {
        this.id = id;
        this.serviceType = serviceType;
        this.price = price;
        this.skills = skills;

        // Initial implicit 5★ rating
        this.averageRating = 5.0;
        this.ratingCount = 1;

        this.completedCount = 0;
        this.cancelledCount = 0;
        this.freelancerCancelCount = 0;
        this.platformBanned = false;

        this.available = true;
        this.burnout = false;
        this.currentCustomerId = null;
        this.jobsCompletedThisMonth = 0;
        this.pendingServiceType = null;
        this.pendingPrice = null;
    }

    // --- Basic getters ---

    @Override
    public String getId() {
        return id;
    }

    public ServiceType getServiceType() {
        return serviceType;
    }

    public int getPrice() {
        return price;
    }

    public SkillProfile getSkills() {
        return skills;
    }

    public double getAverageRating() {
        return averageRating;
    }

    public int getCompletedCount() {
        return completedCount;
    }

    public int getCancelledCount() {
        return cancelledCount;
    }
    public int getFreelancerCancelCount() {
        return freelancerCancelCount;
    }

    public boolean isPlatformBanned() {
        return platformBanned;
    }

    public void markPlatformBanned() {
        this.platformBanned = true;
    }

    public boolean isAvailable() {
        return available;
    }

    public boolean isBurnout() {
        return burnout;
    }

    public String getCurrentCustomerId() {
        return currentCustomerId;
    }

    // (For later Type2)
    public void setServiceType(ServiceType newType) {
        this.serviceType = newType;
    }

    public void setPrice(int newPrice) {
        this.price = newPrice;
    }

    public void setSkills(SkillProfile newSkills) {
        this.skills = newSkills;
    }

    // --- Employment management ---

    public void startEmployment(String customerId) {
        this.available = false;
        this.currentCustomerId = customerId;
    }

    private void endEmployment() {
        this.available = true;
        this.currentCustomerId = null;
    }

    // --- Job outcomes ---

    /**
     * Completed job with rating in [0..5].
     * Updates:
     *  - averageRating with implicit initial 5★ taken into account
     *  - completedCount
     *  - skills (if rating ≥ 4)
     *  - availability (back to true)
     */
    public void applyCompletion(int rating) {
        // n = completed + freelancer-cancelled so far
        int n = ratingCount;
        this.averageRating = ((this.averageRating * n) + rating) / (n + 1.0);
        this.ratingCount++;
        this.completedCount++;
        this.jobsCompletedThisMonth++;

        // skill gains if rating >= 4
        if (rating >= 4) {
            applySkillGainsFromServiceProfile(); // your existing method
        }

        endEmployment();
    }

    /**
     * Customer cancels:
     *  - cancelledCount++
     *  - NO rating change
     *  - employment ends
     */
    public void applyCustomerCancellation() {
        //this.cancelledCount++;
        endEmployment();
    }

    /**
     * Freelancer cancels:
     *  - adds a 0-star rating to average
     *  - cancelledCount++
     *  - all skills -3 (not below 0)
     *  - employment ends
     */
    public void applyFreelancerCancellation() {
        int n = ratingCount;
        this.averageRating = ((this.averageRating * n) + 0.0) / (n + 1.0);
        this.ratingCount++;

        this.cancelledCount++;
        this.freelancerCancelCount++;

        this.skills.degradeAll(3);

        endEmployment();
    }


    // ----- Type 2: composite score for a requested service -----
    public int computeCompositeScore(ServiceType requestedService) {
        // 1) Skill score
        int Tf = skills.getT();
        int Cf = skills.getC();
        int Rf = skills.getR();
        int Ef = skills.getE();
        int Af = skills.getA();

        int Ts = requestedService.getT();
        int Cs = requestedService.getC();
        int Rs = requestedService.getR();
        int Es = requestedService.getE();
        int As = requestedService.getA();

        int dot = Tf * Ts + Cf * Cs + Rf * Rs + Ef * Es + Af * As;
        int sumS = Ts + Cs + Rs + Es + As;

        double skillScore = 0.0;
        if (sumS > 0) {
            skillScore = (double) dot / (100.0 * (double) sumS);
        }

        // 2) Rating score
        double ratingScore = averageRating / 5.0;

        // 3) Reliability score
        int totalJobs = completedCount + cancelledCount;
        double reliabilityScore;
        if (totalJobs == 0) {
            reliabilityScore = 1.0;
        } else {
            reliabilityScore = 1.0 - ((double) cancelledCount / (double) totalJobs);
        }

        // 4) Burnout penalty
        double burnoutPenalty = burnout ? 0.45 : 0.0;

        // 5) Composite
        double combined = 0.55 * skillScore
                + 0.25 * ratingScore
                + 0.20 * reliabilityScore
                - burnoutPenalty;

        // Clamp to [0,1] just in case of rounding drift
        if (combined < 0.0) combined = 0.0;
        if (combined > 1.0) combined = 1.0;

        int composite = (int) Math.floor(10000.0 * combined);
        if (composite < 0) composite = 0;
        if (composite > 10000) composite = 10000;

        return composite;
    }

    public void queueServiceChange(ServiceType newType, int newPrice) {
        this.pendingServiceType = newType;
        this.pendingPrice = newPrice;
    }
    public ServiceType getPendingServiceType() {
        return pendingServiceType;
    }

    public void applyMonthlySimulation() {
        // Burnout trigger / recovery
        if (!burnout) {
            // trigger if >=5 jobs this month and previously not burned out
            if (jobsCompletedThisMonth >= 5) {
                burnout = true;
            }
        } else {
            // recovery if <=2 jobs this month
            if (jobsCompletedThisMonth <= 2) {
                burnout = false;
            }
        }

        // Apply queued service change if any
        if (pendingServiceType != null) {
            this.serviceType = pendingServiceType;
            if (pendingPrice != null) {
                this.price = pendingPrice;
            }
            pendingServiceType = null;
            pendingPrice = null;
            // Skills stay whatever they are – spec does NOT say to auto-reset them
        }

        // Reset monthly job counter
        jobsCompletedThisMonth = 0;
    }


    // --- Internal: skill gain logic (when rating ≥ 4) ---

    private void applySkillGainsFromServiceProfile() {
        int[] serviceVals = new int[] {
                serviceType.getT(),
                serviceType.getC(),
                serviceType.getR(),
                serviceType.getE(),
                serviceType.getA()
        };
        int[] order = {0, 1, 2, 3, 4};

        // selection-sort by descending value, tie-break by lower index
        for (int i = 0; i < 5; i++) {
            int best = i;
            for (int j = i + 1; j < 5; j++) {
                int idxBest = order[best];
                int idxJ = order[j];
                int valBest = serviceVals[idxBest];
                int valJ = serviceVals[idxJ];

                if (valJ > valBest ||
                        (valJ == valBest && idxJ < idxBest)) {
                    best = j;
                }
            }
            int tmp = order[i];
            order[i] = order[best];
            order[best] = tmp;
        }

        int primary = order[0];
        int secondary1 = order[1];
        int secondary2 = order[2];

        int[] deltas = new int[5];
        deltas[primary] += 2;
        deltas[secondary1] += 1;
        deltas[secondary2] += 1;

        skills.applyDeltas(
                deltas[0], // T
                deltas[1], // C
                deltas[2], // R
                deltas[3], // E
                deltas[4]  // A
        );
    }
}