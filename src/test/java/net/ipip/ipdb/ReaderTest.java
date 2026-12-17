package net.ipip.ipdb;

import org.junit.Assert;
import org.junit.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;

public class ReaderTest {

    @Test
    public void testReader() {
        try {
            IDC db = new IDC("c:/work/ipdb/idc_list.ipdb");
            System.out.println(db.buildTime());
            System.out.println(db.languages());
            System.out.println(db.fields());
            System.out.println(db.isIPv4());
            System.out.println(db.isIPv6());
//            Thread.sleep(30 * 1000000L);
        } catch (IOException ioe) {
            ioe.printStackTrace();
        }
    }

    @Test
    public void testFindNodeStopsAtNodeCountForIPv4() throws Exception {
        int nodeCount = 97;
        int[][] tree = buildIPv4PrefixTree(nodeCount);
        int recordNode = nodeCount + 8;
        tree[96][0] = recordNode; // 0.0.0.0/1 -> hit
        tree[96][1] = nodeCount;  // 128.0.0.0/1 -> not found

        byte[] dbBytes = buildIpdb(1, tree, buildDataSectionWithTrap(recordNode, "China\tBeijing\tBeijing"));
        Reader reader = new Reader(new ByteArrayInputStream(dbBytes));

        Assert.assertArrayEquals(new String[]{"China", "Beijing", "Beijing"}, reader.find("0.0.0.1", "CN"));
        Assert.assertNull(reader.find("128.0.0.1", "CN"));
        Assert.assertNull(reader.find("255.255.255.255", "CN"));
    }

    @Test
    public void testFindNodeStopsWhenV4OffsetEqualsNodeCount() throws Exception {
        int nodeCount = 1;
        int[][] tree = new int[][]{{nodeCount, nodeCount}};
        int recordNode = nodeCount + 8;

        byte[] dbBytes = buildIpdb(1, tree, buildDataSectionWithTrap(recordNode, "China\tBeijing\tBeijing"));
        Reader reader = new Reader(new ByteArrayInputStream(dbBytes));

        Assert.assertNull(reader.find("1.1.1.1", "CN"));
    }

    @Test
    public void testFindNodeStopsAtNodeCountForIPv6() throws Exception {
        int nodeCount = 1;
        int recordNode = nodeCount + 8;
        int[][] tree = new int[][]{{recordNode, nodeCount}}; // ::/1 -> hit, 8000::/1 -> not found

        byte[] dbBytes = buildIpdb(2, tree, buildDataSectionWithTrap(recordNode, "China\tBeijing\tBeijing"));
        Reader reader = new Reader(new ByteArrayInputStream(dbBytes));

        Assert.assertArrayEquals(new String[]{"China", "Beijing", "Beijing"}, reader.find("2001:db8::1", "CN"));
        Assert.assertNull(reader.find("8000::1", "CN"));
    }

    @Test(expected = InvalidDatabaseException.class)
    public void testFindNodeRejectsNegativeNodeIndex() throws Exception {
        int nodeCount = 97;
        int[][] tree = buildIPv4PrefixTree(nodeCount);
        tree[96][0] = -1; // corrupted negative node pointer
        tree[96][1] = nodeCount;

        byte[] dbBytes = buildIpdb(1, tree, buildDataSectionWithTrap(nodeCount + 8, "China\tBeijing\tBeijing"));
        Reader reader = new Reader(new ByteArrayInputStream(dbBytes));

        reader.find("0.0.0.1", "CN");
    }

    @Test(expected = InvalidDatabaseException.class)
    public void testInitRejectsNegativeNodeIndexInV4Offset() throws Exception {
        int[][] tree = new int[][]{{-1, 1}};
        byte[] dbBytes = buildIpdb(1, tree, buildDataSectionWithTrap(9, "China\tBeijing\tBeijing"));

        new Reader(new ByteArrayInputStream(dbBytes));
    }

    private static int[][] buildIPv4PrefixTree(int nodeCount) {
        int[][] tree = new int[nodeCount][2];
        for (int i = 0; i < 80; i++) {
            tree[i][0] = i + 1;
            tree[i][1] = nodeCount;
        }
        for (int i = 80; i < 96; i++) {
            tree[i][0] = nodeCount;
            tree[i][1] = i + 1;
        }
        return tree;
    }

    private static byte[] buildDataSectionWithTrap(int trapNodeValue, String record) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        // Put trap node values at data offset 0..7 (where readNode(nodeCount, 0/1) would read)
        writeInt32(out, trapNodeValue);
        writeInt32(out, trapNodeValue);
        byte[] payload = record.getBytes(StandardCharsets.UTF_8);
        out.write((payload.length >> 8) & 0xFF);
        out.write(payload.length & 0xFF);
        out.write(payload);
        return out.toByteArray();
    }

    private static byte[] buildIpdb(int ipVersion, int[][] tree, byte[] dataSection) throws IOException {
        int nodeCount = tree.length;
        int totalSize = nodeCount * 8 + dataSection.length;
        String metaJson = "{\"build\":1700000000,\"ip_version\":" + ipVersion
                + ",\"languages\":{\"CN\":0},\"node_count\":" + nodeCount
                + ",\"total_size\":" + totalSize
                + ",\"fields\":[\"country_name\",\"region_name\",\"city_name\"]}";
        byte[] metaBytes = metaJson.getBytes(StandardCharsets.UTF_8);

        ByteArrayOutputStream out = new ByteArrayOutputStream();
        writeInt32(out, metaBytes.length);
        out.write(metaBytes);
        for (int[] node : tree) {
            writeInt32(out, node[0]);
            writeInt32(out, node[1]);
        }
        out.write(dataSection);
        return out.toByteArray();
    }

    private static void writeInt32(ByteArrayOutputStream out, int value) {
        out.write((value >>> 24) & 0xFF);
        out.write((value >>> 16) & 0xFF);
        out.write((value >>> 8) & 0xFF);
        out.write(value & 0xFF);
    }
}
