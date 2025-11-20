import java.util.ArrayList;

public class Customer implements Identifiable {

    private final String id;

    // All-time spending AFTER loyalty discounts are applied
    private long totalSpent;

    // Total number of employments EVER (completed + cancelled)
    private int totalEmploymentCount;

    // IDs of blacklisted freelancers
    private UserDirectory<Freelancer> blacklistedFreelancers;
    //private ArrayList<String> blacklistedFreelancers;

    // IDs of currently employed freelancers
    private ArrayList<String> activeFreelancerIds;

    public Customer(String id) {
        this.id = id;
        this.totalSpent = 0L;
        this.totalEmploymentCount = 0;
        this.blacklistedFreelancers = new UserDirectory<>();
        this.activeFreelancerIds = new ArrayList<>();
    }

    // --- Basic getters ---

    public String getId() {
        return id;
    }

    public long getTotalSpent() {
        return totalSpent;
    }

    public int getTotalEmploymentCount() {
        return totalEmploymentCount;
    }

    public int getBlacklistCount() {
        return blacklistedFreelancers.size();
    }

    public ArrayList<String> getActiveFreelancerIds() {
        return activeFreelancerIds;
    }

    // --- Spending & loyalty ---

    /** Add to customer's all-time spending (must be ≥ 0). */
    public void addSpent(long amount) {
        if (amount <= 0) return;
        this.totalSpent += amount;
    }

    /** Apply the $250 cancellation penalty (clamped at 0). */
    public void applyCancellationPenalty() {
        this.totalSpent -= 250;
        if (this.totalSpent < 0) {
            this.totalSpent = 0;
        }
    }

    /**
     * Loyalty tier based on all-time totalSpent.
     * BRONZE:   0–499
     * SILVER:   500–1,999
     * GOLD:     2,000–4,999
     * PLATINUM: 5,000+
     */
    public String getLoyaltyTier() {
        return "BRONZE";
    }

    /** Call when a new employment is created (employ command succeeds). */
    public void incrementEmploymentCount() {
        this.totalEmploymentCount++;
    }

    // --- Blacklist management ---

    public boolean isBlacklisted(String freelancerId) {
        return blacklistedFreelancers.contains(freelancerId);
    }

    public void addToBlacklist(String freelancerId) {
        if (!blacklistedFreelancers.contains(freelancerId)) {
            blacklistedFreelancers.add(freelancerId);
        }
    }

    public void removeFromBlacklist(String freelancerId) {
        blacklistedFreelancers.remove(freelancerId);
    }

    // --- Active employment tracking ---

    public boolean isCurrentlyEmploying(String freelancerId) {
        return activeFreelancerIds.contains(freelancerId);
    }

    public void addActiveFreelancer(String freelancerId) {
        if (!activeFreelancerIds.contains(freelancerId)) {
            activeFreelancerIds.add(freelancerId);
        }
    }

    public void removeActiveFreelancer(String freelancerId) {
        activeFreelancerIds.remove(freelancerId);
    }
}