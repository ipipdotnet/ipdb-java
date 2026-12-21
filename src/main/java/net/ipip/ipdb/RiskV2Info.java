package net.ipip.ipdb;

import java.util.Map;

public class RiskV2Info {

    private final String countryCode;
    private final String firstSeen;
    private final String lastSeen;
    private final String riskType;
    private final int riskScore;

    /**
     * Creates a V2 risk record. Missing strings default to empty strings;
     * a missing or empty risk_score defaults to zero.
     *
     * @param data database fields and values
     * @throws NumberFormatException if risk_score is not a valid Java int
     */
    public RiskV2Info(Map<String, String> data) {
        this.countryCode = getString(data, "country_code");
        this.firstSeen = getString(data, "first_seen");
        this.lastSeen = getString(data, "last_seen");
        this.riskType = getString(data, "risk_type");
        String score = getString(data, "risk_score");
        this.riskScore = score.isEmpty() ? 0 : Integer.parseInt(score);
    }

    public String getCountryCode() {
        return this.countryCode;
    }

    public String getFirstSeen() {
        return this.firstSeen;
    }

    public String getLastSeen() {
        return this.lastSeen;
    }

    public String getRiskType() {
        return this.riskType;
    }

    public int getRiskScore() {
        return this.riskScore;
    }

    private static String getString(Map<String, String> data, String field) {
        String value = data.get(field);
        return value == null ? "" : value;
    }
}
