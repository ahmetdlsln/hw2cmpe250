public class SkillProfile {
    // Technical, Communication, Creativity, Efficiency, Attention to Detail
    private int T;
    private int C;
    private int R;
    private int E;
    private int A;

    /**
     * Creates a new skill profile.
     * IMPORTANT: We assume caller has already validated that
     * 0 <= T,C,R,E,A <= 100 according to the project spec.
     */
    public SkillProfile(int T, int C, int R, int E, int A) {
        this.T = T;
        this.C = C;
        this.R = R;
        this.E = E;
        this.A = A;
    }

    // --- Getters ---

    public int getT() { return T; }
    public int getC() { return C; }
    public int getR() { return R; }
    public int getE() { return E; }
    public int getA() { return A; }

    // --- Basic setters (if you ever need them internally) ---

    // These keep values in [0,100] when *changing* skills after creation.
    public void setT(int T) { this.T = clampSkill(T); }
    public void setC(int C) { this.C = clampSkill(C); }
    public void setR(int R) { this.R = clampSkill(R); }
    public void setE(int E) { this.E = clampSkill(E); }
    public void setA(int A) { this.A = clampSkill(A); }

    /**
     * Set all five skills at once (used internally if needed).
     * Values are clamped into [0,100].
     */
    public void setAll(int T, int C, int R, int E, int A) {
        this.T = clampSkill(T);
        this.C = clampSkill(C);
        this.R = clampSkill(R);
        this.E = clampSkill(E);
        this.A = clampSkill(A);
    }

    /**
     * Apply the same delta to all skills.
     * Example: delta = -3 for "cancel by freelancer" penalty.
     * Values are clamped into [0,100].
     */
    public void applyUniformDelta(int delta) {
        this.T = clampSkill(this.T + delta);
        this.C = clampSkill(this.C + delta);
        this.R = clampSkill(this.R + delta);
        this.E = clampSkill(this.E + delta);
        this.A = clampSkill(this.A + delta);
    }

    /**
     * Decrease all skills by a positive amount, not going below 0.
     * This is a convenience wrapper for the cancellation penalty.
     */
    public void degradeAll(int amount) {
        if (amount <= 0) {
            return;
        }
        applyUniformDelta(-amount);
    }

    /**
     * Apply different deltas per skill.
     * This will be useful later for skill gains after completed jobs
     * (primary +2, secondary +1, etc.).
     */
    public void applyDeltas(int dT, int dC, int dR, int dE, int dA) {
        this.T = clampSkill(this.T + dT);
        this.C = clampSkill(this.C + dC);
        this.R = clampSkill(this.R + dR);
        this.E = clampSkill(this.E + dE);
        this.A = clampSkill(this.A + dA);
    }

    // Clamp helper: ensure 0 <= value <= 100
    private int clampSkill(int value) {
        if (value < 0) return 0;
        if (value > 100) return 100;
        return value;
    }

    /**
     * String format required in outputs: (T,C,R,E,A)
     */
    @Override
    public String toString() {
        return "(" + T + "," + C + "," + R + "," + E + "," + A + ")";
    }
    public void applyCompletionGains(ServiceType service) {
        // Only called when rating >= 4

        // 1) service requirements
        int[] s = { service.getT(), service.getC(), service.getR(),
                service.getE(), service.getA() };  // indices 0=T,1=C,2=R,3=E,4=A

        // 2) find primary + two secondary indices with tie-break T,C,R,E,A
        int primary = 0;
        for (int i = 1; i < 5; i++) {
            if (s[i] > s[primary]) primary = i;
        }

        // secondary: second and third largest, using T,C,R,E,A order on ties
        int second = -1, third = -1;
        for (int i = 0; i < 5; i++) {
            if (i == primary) continue;
            if (second == -1 || s[i] > s[second] ||
                    (s[i] == s[second] && i < second)) {
                third = second;
                second = i;
            } else if (third == -1 || s[i] > s[third] ||
                    (s[i] == s[third] && i < third)) {
                third = i;
            }
        }

        // helper to add and clamp
        for (int i = 0; i < 5; i++) {
            int delta = 0;
            if (i == primary) delta = 2;
            else if (i == second || i == third) delta = 1;

            if (delta != 0) {
                setByIndex(i, getByIndex(i) + delta);
            }
        }
    }

    public void applyFreelancerCancellationPenalty() {
        // -3 to all, min 0
        for (int i = 0; i < 5; i++) {
            int v = getByIndex(i) - 3;
            if (v < 0) v = 0;
            setByIndex(i, v);
        }
    }

    // convenient internal helpers
    private int getByIndex(int idx) {
        switch (idx) {
            case 0: return T;
            case 1: return C;
            case 2: return R;
            case 3: return E;
            case 4: return A;
        }
        return 0;
    }

    private void setByIndex(int idx, int value) {
        if (value > 100) value = 100;
        if (value < 0) value = 0;
        switch (idx) {
            case 0: T = value; break;
            case 1: C = value; break;
            case 2: R = value; break;
            case 3: E = value; break;
            case 4: A = value; break;
        }
    }
}

