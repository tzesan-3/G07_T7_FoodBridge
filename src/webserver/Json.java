package webserver;

/**
 * Minimal JSON parser and writer for the web layer.
 *
 * Course rules: no Java Collections, so this class uses plain arrays
 * and recursion only. It supports exactly what the API contract needs:
 * objects, arrays, strings, numbers, booleans and null.
 *
 * Parsed values are represented as:
 *   JSONObject -> String[] keys + Object[] values (parallel arrays)
 *   JSONArray  -> Object[] items
 *   everything else -> String / Double / Boolean / null
 */
public final class Json {

    // ---------- Writer ----------

    public static String escape(String s) {
        if (s == null) {
            return "null";
        }
        StringBuilder b = new StringBuilder(s.length() + 8);
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '"') {
                b.append("\\\"");
            } else if (c == '\\') {
                b.append("\\\\");
            } else if (c == '\n') {
                b.append("\\n");
            } else if (c == '\r') {
                b.append("\\r");
            } else if (c == '\t') {
                b.append("\\t");
            } else if (c < 32) {
                b.append(String.format("\\u%04x", (int) c));
            } else {
                b.append(c);
            }
        }
        return b.toString();
    }

    public static String str(String s) {
        return s == null ? "null" : "\"" + escape(s) + "\"";
    }

    public static String num(long n) {
        return String.valueOf(n);
    }

    /** Serializes a String[][] (rows of key/value pairs) into a JSON object. */
    public static String object(String[][] pairs) {
        StringBuilder b = new StringBuilder("{");
        if (pairs != null) {
            for (int i = 0; i < pairs.length; i++) {
                if (i > 0) {
                    b.append(',');
                }
                b.append(str(pairs[i][0])).append(':')
                        .append(pairs[i][1]);
            }
        }
        return b.append('}').toString();
    }

    /** Serializes an array of pre-serialized JSON strings. */
    public static String array(String[] items) {
        StringBuilder b = new StringBuilder("[");
        if (items != null) {
            for (int i = 0; i < items.length; i++) {
                if (i > 0) {
                    b.append(',');
                }
                b.append(items[i]);
            }
        }
        return b.append(']').toString();
    }

    public static String array(String itemsJoined) {
        return "[" + (itemsJoined == null ? "" : itemsJoined) + "]";
    }

    // ---------- Parser ----------

    private final String src;
    private int pos;

    private Json(String src) {
        this.src = src == null ? "" : src;
    }

    public static Object parse(String json) {
        Json p = new Json(json);
        p.skip();
        Object v = p.readValue();
        return v;
    }

    private void skip() {
        while (pos < src.length()) {
            char c = src.charAt(pos);
            if (c == ' ' || c == '\t' || c == '\n' || c == '\r') {
                pos++;
            } else {
                break;
            }
        }
    }

    private char peek() {
        skip();
        return pos < src.length() ? src.charAt(pos) : '\0';
    }

    private Object readValue() {
        char c = peek();
        if (c == '{') {
            return readObject();
        }
        if (c == '[') {
            return readArray();
        }
        if (c == '"') {
            return readString();
        }
        if (c == 't') {
            pos += 4;
            return Boolean.TRUE;
        }
        if (c == 'f') {
            pos += 5;
            return Boolean.FALSE;
        }
        if (c == 'n') {
            pos += 4;
            return null;
        }
        return readNumber();
    }

    private JsonObj readObject() {
        pos++; // consume '{'
        JsonObj obj = new JsonObj();
        skip();
        if (peek() == '}') {
            pos++;
            return obj;
        }
        while (true) {
            skip();
            String key = readString();
            skip();
            if (peek() != ':') {
                throw error("expected ':'");
            }
            pos++;
            Object value = readValue();
            obj.put(key, value);
            skip();
            char c = peek();
            if (c == ',') {
                pos++;
            } else if (c == '}') {
                pos++;
                return obj;
            } else {
                throw error("expected ',' or '}'");
            }
        }
    }

    private Object[] readArray() {
        pos++; // consume '['
        Object[] tmp = new Object[64];
        int n = 0;
        skip();
        if (peek() == ']') {
            pos++;
            return new Object[0];
        }
        while (true) {
            if (n == tmp.length) {
                Object[] bigger = new Object[tmp.length * 2];
                for (int i = 0; i < n; i++) {
                    bigger[i] = tmp[i];
                }
                tmp = bigger;
            }
            tmp[n++] = readValue();
            skip();
            char c = peek();
            if (c == ',') {
                pos++;
            } else if (c == ']') {
                pos++;
                Object[] result = new Object[n];
                for (int i = 0; i < n; i++) {
                    result[i] = tmp[i];
                }
                return result;
            } else {
                throw error("expected ',' or ']'");
            }
        }
    }

    private String readString() {
        if (peek() != '"') {
            throw error("expected string");
        }
        pos++;
        StringBuilder b = new StringBuilder();
        while (pos < src.length()) {
            char c = src.charAt(pos++);
            if (c == '"') {
                return b.toString();
            }
            if (c == '\\' && pos < src.length()) {
                char e = src.charAt(pos++);
                if (e == 'n') {
                    b.append('\n');
                } else if (e == 'r') {
                    b.append('\r');
                } else if (e == 't') {
                    b.append('\t');
                } else if (e == 'b') {
                    b.append('\b');
                } else if (e == 'f') {
                    b.append('\f');
                } else if (e == 'u' && pos + 4 <= src.length()) {
                    b.append((char) Integer.parseInt(src.substring(pos, pos + 4), 16));
                    pos += 4;
                } else {
                    b.append(e);
                }
            } else {
                b.append(c);
            }
        }
        throw error("unterminated string");
    }

    private Object readNumber() {
        skip();
        int start = pos;
        while (pos < src.length()) {
            char c = src.charAt(pos);
            if ((c >= '0' && c <= '9') || c == '-' || c == '+'
                    || c == '.' || c == 'e' || c == 'E') {
                pos++;
            } else {
                break;
            }
        }
        if (start == pos) {
            throw error("unexpected character");
        }
        try {
            return Double.valueOf(src.substring(start, pos));
        } catch (NumberFormatException e) {
            throw error("invalid number");
        }
    }

    private IllegalArgumentException error(String msg) {
        return new IllegalArgumentException(
                "Malformed JSON at position " + pos + ": " + msg);
    }

    /** Mutable parsed JSON object with parallel key/value arrays. */
    public static final class JsonObj {

        private String[] keys = new String[8];
        private Object[] values = new Object[8];
        private int size;

        public void put(String key, Object value) {
            for (int i = 0; i < size; i++) {
                if (keys[i].equals(key)) {
                    values[i] = value;
                    return;
                }
            }
            if (size == keys.length) {
                String[] k2 = new String[keys.length * 2];
                Object[] v2 = new Object[values.length * 2];
                for (int i = 0; i < size; i++) {
                    k2[i] = keys[i];
                    v2[i] = values[i];
                }
                keys = k2;
                values = v2;
            }
            keys[size] = key;
            values[size] = value;
            size++;
        }

        public boolean has(String key) {
            for (int i = 0; i < size; i++) {
                if (keys[i].equals(key)) {
                    return true;
                }
            }
            return false;
        }

        public Object get(String key) {
            for (int i = 0; i < size; i++) {
                if (keys[i].equals(key)) {
                    return values[i];
                }
            }
            return null;
        }

        public String getString(String key) {
            Object v = get(key);
            return v == null ? null : v.toString();
        }

        public String getString(String key, String fallback) {
            String v = getString(key);
            return v == null ? fallback : v;
        }

        public int getInt(String key, int fallback) {
            Object v = get(key);
            if (v instanceof Double) {
                return (int) Math.round((Double) v);
            }
            if (v instanceof String) {
                try {
                    return (int) Math.round(Double.parseDouble((String) v));
                } catch (NumberFormatException e) {
                    return fallback;
                }
            }
            return fallback;
        }

        public String serialize() {
            StringBuilder b = new StringBuilder("{");
            for (int i = 0; i < size; i++) {
                if (i > 0) {
                    b.append(',');
                }
                b.append('"').append(escape(keys[i])).append("\":");
                b.append(serializeValue(values[i]));
            }
            return b.append('}').toString();
        }

        private static String serializeValue(Object v) {
            if (v == null) {
                return "null";
            }
            if (v instanceof String) {
                return str((String) v);
            }
            if (v instanceof Boolean) {
                return v.toString();
            }
            if (v instanceof Double) {
                double d = (Double) v;
                if (d == Math.rint(d) && !Double.isInfinite(d)) {
                    return String.valueOf((long) d);
                }
                return v.toString();
            }
            if (v instanceof Object[]) {
                StringBuilder b = new StringBuilder("[");
                Object[] arr = (Object[]) v;
                for (int i = 0; i < arr.length; i++) {
                    if (i > 0) {
                        b.append(',');
                    }
                    b.append(serializeValue(arr[i]));
                }
                return b.append(']').toString();
            }
            if (v instanceof JsonObj) {
                return ((JsonObj) v).serialize();
            }
            return str(v.toString());
        }
    }
}
