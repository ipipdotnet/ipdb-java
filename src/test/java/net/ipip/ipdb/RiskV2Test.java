package net.ipip.ipdb;

import org.junit.Assert;
import org.junit.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Collections;

public class RiskV2Test {

    private static final String[] V2_FIELDS = {
            "country_code", "first_seen", "last_seen", "risk_type", "risk_score"
    };

    @Test
    public void testFindV2InfoForIPv4AndIPv6() throws Exception {
        Risk db = database(V2_FIELDS, "CN\t2024-01-01\t2024-06-01\tproxy\t85");
        for (String addr : new String[]{"1.1.1.1", "2001:db8::1"}) {
            RiskV2Info info = db.findV2Info(addr);
            Assert.assertNotNull(info);
            Assert.assertEquals("CN", info.getCountryCode());
            Assert.assertEquals("2024-01-01", info.getFirstSeen());
            Assert.assertEquals("2024-06-01", info.getLastSeen());
            Assert.assertEquals("proxy", info.getRiskType());
            Assert.assertEquals(85, info.getRiskScore());
        }
    }

    @Test
    public void testFieldsAreMappedByName() throws Exception {
        Risk db = database(new String[]{"risk_score", "risk_type", "last_seen", "first_seen", "country_code"},
                "42\t扫描\t2024-06-01\t2024-01-01\tCN");
        RiskV2Info info = db.findV2Info("1.1.1.1");
        Assert.assertEquals(42, info.getRiskScore());
        Assert.assertEquals("扫描", info.getRiskType());
        Assert.assertEquals("2024-06-01", info.getLastSeen());
        Assert.assertEquals("2024-01-01", info.getFirstSeen());
        Assert.assertEquals("CN", info.getCountryCode());
    }

    @Test
    public void testMissingFieldsDefaultToEmptyAndZero() throws Exception {
        RiskV2Info info = new RiskV2Info(Collections.<String, String>emptyMap());
        Assert.assertEquals("", info.getCountryCode());
        Assert.assertEquals("", info.getFirstSeen());
        Assert.assertEquals("", info.getLastSeen());
        Assert.assertEquals("", info.getRiskType());
        Assert.assertEquals(0, info.getRiskScore());

        Risk db = database(new String[]{"country_code"}, "US");
        Assert.assertEquals(0, db.findV2Info("1.1.1.1").getRiskScore());
    }

    @Test
    public void testEmptyScoreDefaultsToZero() throws Exception {
        Risk db = database(V2_FIELDS, "US\t2024-02-01\t2024-02-02\tscanner\t");
        Assert.assertEquals(0, db.findV2Info("1.1.1.1").getRiskScore());
    }

    @Test
    public void testInvalidScoresFailDuringLookup() throws Exception {
        for (String score : new String[]{"bad_score", "1.5", " 85", "2147483648", "-2147483649"}) {
            Risk db = database(V2_FIELDS, "JP\t2024-03-01\t2024-03-02\tbot\t" + score);
            try {
                db.findV2Info("1.1.1.1");
                Assert.fail("Expected NumberFormatException for " + score);
            } catch (NumberFormatException expected) {
                // The lookup must reject malformed scores before returning an info object.
            }
        }
    }

    @Test
    public void testSignedIntegerScoresAreNotClamped() throws Exception {
        for (int score : new int[]{Integer.MIN_VALUE, -1, 0, Integer.MAX_VALUE}) {
            Risk db = database(V2_FIELDS, "CN\t2024-01-01\t2024-06-01\tproxy\t" + score);
            Assert.assertEquals(score, db.findV2Info("1.1.1.1").getRiskScore());
        }
    }

    @Test
    public void testMissingAddressReturnsNull() throws Exception {
        Risk db = database(V2_FIELDS, "CN\t2024-01-01\t2024-06-01\tproxy\t85");
        Assert.assertNull(db.findV2Info("8000::1"));
    }

    @Test(expected = IPFormatException.class)
    public void testInvalidAddressPropagatesError() throws Exception {
        database(V2_FIELDS, "CN\t2024-01-01\t2024-06-01\tproxy\t85").findV2Info("not-an-ip");
    }

    @Test
    public void testLegacyFindInfoRemainsCompatible() throws Exception {
        Risk db = database(new String[]{"score", "behavior", "country_code"}, "75\tproxy\tCN");
        RiskInfo info = db.findInfo("1.1.1.1");
        Assert.assertEquals(75, info.getScore());
        Assert.assertEquals("proxy", info.getBehavior());
        Assert.assertEquals("CN", info.getCountryCode());
        Assert.assertNull(db.findInfo("8000::1"));
    }

    private static Risk database(String[] fields, String record) throws Exception {
        byte[] payload = record.getBytes(StandardCharsets.UTF_8);
        StringBuilder fieldJson = new StringBuilder();
        for (String field : fields) {
            if (fieldJson.length() > 0) {
                fieldJson.append(',');
            }
            fieldJson.append('"').append(field).append('"');
        }
        // One node: ::/1 (including IPv4-mapped addresses) hits the record;
        // 8000::/1 terminates at nodeCount and has no record.
        String metadata = "{\"build\":1700000000,\"ip_version\":3,\"languages\":{\"CN\":0},"
                + "\"node_count\":1,\"total_size\":" + (8 + 16 + 2 + payload.length)
                + ",\"fields\":[" + fieldJson + "]}";
        byte[] meta = metadata.getBytes(StandardCharsets.UTF_8);
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        DataOutputStream out = new DataOutputStream(bytes);
        out.writeInt(meta.length);
        out.write(meta);
        out.writeInt(1 + 16);
        out.writeInt(1);
        out.write(new byte[16]);
        out.writeShort(payload.length);
        out.write(payload);
        out.flush();
        return new Risk(new ByteArrayInputStream(bytes.toByteArray()));
    }
}
