package com.example.decoder.tools;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.text.ParseException;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.logging.Logger;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;

import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

/**
 * Lightweight, safer refactor of a PeopleTools project reader.
 *
 * This parser reads a PeopleTools project XML file which may contain multiple
 * top-level <instance> elements (hence not a single well-formed XML document).
 * It wraps the file content in a synthetic root element and parses it, then
 * produces lists of peoplecode and sql entries as POJOs so higher-level code
 * can decide how to persist or process them.
 */
public final class ProjectXmlParser {

    private static final Logger logger = Logger.getLogger(ProjectXmlParser.class.getName());

    private static final DateTimeFormatter[] DATE_PATTERNS = new DateTimeFormatter[] {
            DateTimeFormatter.ofPattern("yyyy-MM-dd-HH.mm.ss.000000"), // legacy pattern
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH.mm.ss"),
            DateTimeFormatter.ofPattern("yyyy-MM-dd")
    };

    private ProjectXmlParser() {}

    public static ParseResult parse(File file) throws Exception {
        byte[] raw = Files.readAllBytes(file.toPath());
        // Wrap with root so we can parse multiple top-level <instance> blocks
        String wrapped = "<root>" + new String(raw, StandardCharsets.UTF_8) + "</root>";

        DocumentBuilderFactory dbf = DocumentBuilderFactory.newInstance();
        // Security best-practices to avoid XXE
        dbf.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
        dbf.setFeature("http://xml.org/sax/features/external-general-entities", false);
        dbf.setFeature("http://xml.org/sax/features/external-parameter-entities", false);
        dbf.setExpandEntityReferences(false);

        DocumentBuilder builder = dbf.newDocumentBuilder();
        try (ByteArrayInputStream in = new ByteArrayInputStream(wrapped.getBytes(StandardCharsets.UTF_8))) {
            Document doc = builder.parse(in);
            Element root = doc.getDocumentElement();
            NodeList instances = root.getElementsByTagName("instance");
            List<PeopleCodeEntry> people = new ArrayList<>();
            List<SqlEntry> sqls = new ArrayList<>();

            for (int i = 0; i < instances.getLength(); i++) {
                Node inst = instances.item(i);
                parseInstance(inst, people, sqls, file.getName());
            }

            return new ParseResult(people, sqls);
        }
    }

    private static void parseInstance(Node inst, List<PeopleCodeEntry> people, List<SqlEntry> sqls, String source) {
        String[] objectValues = new String[7];
        int[] objectIDs = new int[7];
        String lastUpdOprId = null;
        Instant lastUpd = null;
        String sqlId = null;
        String sqlType = null;
        String sqlMarket = "GBL";
        String sqlDbType = " ";

        NodeList children = inst.getChildNodes();
        for (int j = 0; j < children.getLength(); j++) {
            Node n = children.item(j);
            if (n.getNodeType() != Node.ELEMENT_NODE) continue;
            String name = n.getNodeName();
            String text = n.getTextContent();

            if (name.startsWith("szObjectValue_")) {
                int idx = parseIndex(name, "szObjectValue_");
                if (idx >= 0 && idx < objectValues.length) objectValues[idx] = text;
                continue;
            }
            if (name.startsWith("eObjectID_")) {
                int idx = parseIndex(name, "eObjectID_");
                try { if (idx >= 0 && idx < objectIDs.length) objectIDs[idx] = Integer.parseInt(text.trim()); } catch (NumberFormatException ex) {}
                continue;
            }

            switch (name) {
                case "szLastUpdDttm":
                    lastUpd = tryParseDate(text);
                    break;
                case "szLastUpdOprId":
                    lastUpdOprId = text;
                    break;
                case "szSqlId":
                    sqlId = text;
                    break;
                case "szSqlType":
                    sqlType = text;
                    break;
                case "szMarket":
                    sqlMarket = text == null || text.isEmpty() ? sqlMarket : text;
                    break;
                case "cDbType":
                    sqlDbType = text == null || text.trim().isEmpty() ? " " : text;
                    break;
                case "peoplecode_text":
                    PeopleCodeEntry p = new PeopleCodeEntry();
                    p.source = source;
                    p.objectIDs = Arrays.copyOf(objectIDs, objectIDs.length);
                    p.objectValues = Arrays.copyOf(objectValues, objectValues.length);
                    p.peopleCode = normalizeEOL(text);
                    p.lastUpdatedBy = lastUpdOprId;
                    p.lastUpdatedAt = lastUpd;
                    people.add(p);
                    break;
                case "lpszSqlText":
                    SqlEntry s = new SqlEntry();
                    s.source = source;
                    s.sqlType = sqlType;
                    s.recordName = sqlId;
                    s.sqlText = text;
                    s.lastUpdatedBy = lastUpdOprId;
                    s.lastUpdatedAt = lastUpd;
                    s.market = sqlMarket;
                    s.dbType = sqlDbType;
                    sqls.add(s);
                    break;
                default:
                    // ignore
            }
        }
    }

    private static int parseIndex(String name, String prefix) {
        try { return Integer.parseInt(name.substring(prefix.length())); } catch (Exception e) { return -1; }
    }

    private static String normalizeEOL(String in) {
        if (in == null) return null;
        // normalize to platform line endings and trim trailing whitespace on each line
        String[] lines = in.split("\r?\n");
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < lines.length; i++) {
            sb.append(lines[i].replaceAll("\\s+$", ""));
            if (i + 1 < lines.length) sb.append(System.lineSeparator());
        }
        return sb.toString();
    }

    private static Instant tryParseDate(String text) {
        if (text == null) return null;
        String s = text.trim();
        for (DateTimeFormatter f : DATE_PATTERNS) {
            try {
                if (f == DATE_PATTERNS[0]) {
                    // pattern contains literal .000000 suffix; attempt parse directly
                    try {
                        LocalDateTime dt = LocalDateTime.parse(s, f);
                        return dt.atZone(ZoneId.systemDefault()).toInstant();
                    } catch (DateTimeParseException ex) {
                        // fallthrough
                    }
                }
                try {
                    LocalDateTime dt = LocalDateTime.parse(s, f);
                    return dt.atZone(ZoneId.systemDefault()).toInstant();
                } catch (DateTimeParseException ex) {
                    // try parse as LocalDate
                    try {
                        LocalDate d = LocalDate.parse(s, f);
                        return d.atStartOfDay(ZoneId.systemDefault()).toInstant();
                    } catch (DateTimeParseException ex2) {
                        // continue
                    }
                }
            } catch (DateTimeParseException e) {
                // ignore and try next
            }
        }
        return null;
    }

    public static final class ParseResult {
        public final List<PeopleCodeEntry> peopleCodeEntries;
        public final List<SqlEntry> sqlEntries;

        ParseResult(List<PeopleCodeEntry> peopleCodeEntries, List<SqlEntry> sqlEntries) {
            this.peopleCodeEntries = peopleCodeEntries;
            this.sqlEntries = sqlEntries;
        }
    }

    public static final class PeopleCodeEntry {
        public String source;
        public int[] objectIDs;
        public String[] objectValues;
        public String peopleCode;
        public String lastUpdatedBy;
        public Instant lastUpdatedAt;
        @Override public String toString() {
            String key = "";
            if (objectValues != null) {
                String[] copy = Arrays.copyOf(objectValues, objectValues.length);
                for (int i = 0; i < copy.length; i++) if (copy[i] == null) copy[i] = "";
                key = String.join("-", copy);
            }
            return "PeopleCode[source="+source+", key="+key+"]";
        }
    }

    public static final class SqlEntry {
        public String source;
        public String sqlType;
        public String recordName;
        public String sqlText;
        public String lastUpdatedBy;
        public Instant lastUpdatedAt;
        public String market;
        public String dbType;
        @Override public String toString() {
            return "Sql[record="+recordName+", type="+sqlType+"]";
        }
    }
}
