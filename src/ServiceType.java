public enum ServiceType {
    PAINT("paint", 70, 60, 50, 85, 90),
    WEB_DEV("web_dev", 95, 75, 85, 80, 90),
    GRAPHIC_DESIGN("graphic_design", 75, 85, 95, 70, 85),
    DATA_ENTRY("data_entry", 50, 50, 30, 95, 95),
    TUTORING("tutoring", 80, 95, 70, 90, 75),
    CLEANING("cleaning", 40, 60, 40, 90, 85),
    WRITING("writing", 70, 85, 90, 80, 95),
    PHOTOGRAPHY("photography", 85, 80, 90, 75, 90),
    PLUMBING("plumbing", 85, 65, 60, 90, 85),
    ELECTRICAL("electrical", 90, 65, 70, 95, 95);

    // -----------------------------------------
    private final String text;        // name as written in input
    private final int T, C, R, E, A;  // default skill profile

    ServiceType(String text, int T, int C, int R, int E, int A) {
        this.text = text;
        this.T = T;
        this.C = C;
        this.R = R;
        this.E = E;
        this.A = A;
    }

    public String getText() { return text; }

    // default skill profile for new freelancers (Type1 output)
    public int getT() { return T; }
    public int getC() { return C; }
    public int getR() { return R; }
    public int getE() { return E; }
    public int getA() { return A; }

    /**
     * Convert input string to a valid ServiceType.
     * Returns null if invalid (so Platform can throw error).
     * Matching is case insensitive & ignores extra spaces.
     */
    public static ServiceType fromString(String s) {
        if (s == null) return null;
        // Accept both "web_dev" and "web dev" etc.
        String normalized = s.trim().toLowerCase().replace(' ', '_');

        for (ServiceType type : values()) {
            if (type.text.equals(normalized)) {
                return type;
            }
        }
        return null;
    }
}
