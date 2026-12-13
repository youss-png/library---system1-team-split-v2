// FILE:  backend/src/util/Json.java
// OWNER: Member 1 (Team Lead: GitHub setup + backend core + login)
// WHAT IT DOES:
//   Helpers that build JSON text by hand (string escaping, arrays, ok/error replies).

package util;

import java.util.List;

/** Tiny helpers for building JSON text by hand (no external libraries). */
public final class Json {
    private Json() {}

    public static String str(String s) {
        if (s == null) return "null";
        StringBuilder sb = new StringBuilder("\"");
        for (char c : s.toCharArray()) {
            switch (c) {
                case '"':  sb.append("\\\""); break;
                case '\\': sb.append("\\\\"); break;
                case '\n': sb.append("\\n"); break;
                case '\r': sb.append("\\r"); break;
                case '\t': sb.append("\\t"); break;
                default:
                    if (c < 0x20) sb.append(String.format("\\u%04x", (int) c));
                    else sb.append(c);
            }
        }
        return sb.append('"').toString();
    }

    public static String array(List<String> jsonItems) {
        return "[" + String.join(",", jsonItems) + "]";
    }

    public static String ok() { return "{\"ok\":true}"; }

    public static String error(String message) { return "{\"error\":" + str(message) + "}"; }
}
