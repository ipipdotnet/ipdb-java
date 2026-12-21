# ipdb-java
IPIP.net officially supported IP database ipdb format parsing library

## Risk database V2

```java
Risk db = new Risk("/path/to/risk-v2.ipdb");
RiskV2Info info = db.findV2Info("1.1.1.1");
if (info != null) {
    System.out.println(info.getCountryCode());
    System.out.println(info.getFirstSeen());
    System.out.println(info.getLastSeen());
    System.out.println(info.getRiskType());
    System.out.println(info.getRiskScore());
}
```

`findV2Info` uses the `CN` language fields, mapping `country_code`, `first_seen`,
`last_seen`, `risk_type`, and `risk_score` to the getters above. Missing string
fields default to empty strings. A missing or empty score defaults to `0`;
an invalid Java `int` (including overflow) throws `NumberFormatException` during
lookup. A missing address or unsupported `CN` language returns `null`.
Callers must handle `IOException` from construction, and `IPFormatException`
and `InvalidDatabaseException` from lookup. The existing `findInfo()` / `RiskInfo`
API remains unchanged.
