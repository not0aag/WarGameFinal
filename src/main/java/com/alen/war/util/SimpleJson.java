package com.alen.war.util;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Tiny JSON reader/writer for stats files. Supports objects, arrays, strings, numbers,
 * booleans, and null — enough for this game's persistence without extra libraries.
 */
public final class SimpleJson {

    private SimpleJson() {}

    public static String stringify(Object value) {
        StringBuilder sb = new StringBuilder();
        write(sb, value, 0);
        sb.append('\n');
        return sb.toString();
    }

    public static Object parse(String json) {
        return new Parser(json).parseValue();
    }

    @SuppressWarnings("unchecked")
    public static Map<String, Object> parseObject(String json) {
        Object value = parse(json);
        if (!(value instanceof Map<?, ?> map)) {
            throw new IllegalArgumentException("Expected a JSON object");
        }
        return (Map<String, Object>) map;
    }

    private static void write(StringBuilder sb, Object value, int indent) {
        if (value == null) {
            sb.append("null");
        } else if (value instanceof String s) {
            sb.append('"').append(escape(s)).append('"');
        } else if (value instanceof Number || value instanceof Boolean) {
            sb.append(value);
        } else if (value instanceof Map<?, ?> map) {
            sb.append("{\n");
            int i = 0;
            for (Map.Entry<?, ?> entry : map.entrySet()) {
                indent(sb, indent + 1);
                sb.append('"').append(escape(String.valueOf(entry.getKey()))).append("\": ");
                write(sb, entry.getValue(), indent + 1);
                if (++i < map.size()) {
                    sb.append(',');
                }
                sb.append('\n');
            }
            indent(sb, indent);
            sb.append('}');
        } else if (value instanceof Iterable<?> iterable) {
            sb.append('[');
            int i = 0;
            List<Object> items = new ArrayList<>();
            iterable.forEach(items::add);
            if (!items.isEmpty()) {
                sb.append('\n');
            }
            for (Object item : items) {
                indent(sb, indent + 1);
                write(sb, item, indent + 1);
                if (++i < items.size()) {
                    sb.append(',');
                }
                sb.append('\n');
            }
            if (!items.isEmpty()) {
                indent(sb, indent);
            }
            sb.append(']');
        } else {
            sb.append('"').append(escape(String.valueOf(value))).append('"');
        }
    }

    private static void indent(StringBuilder sb, int indent) {
        sb.append("  ".repeat(indent));
    }

    private static String escape(String s) {
        return s.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n").replace("\r", "\\r");
    }

    private static final class Parser {
        private final String json;
        private int i;

        Parser(String json) {
            this.json = json == null ? "" : json;
        }

        Object parseValue() {
            skip();
            if (i >= json.length()) {
                throw new IllegalArgumentException("Unexpected end of JSON");
            }
            char c = json.charAt(i);
            return switch (c) {
                case '{' -> parseObject();
                case '[' -> parseArray();
                case '"' -> parseString();
                case 't' -> parseLiteral("true", Boolean.TRUE);
                case 'f' -> parseLiteral("false", Boolean.FALSE);
                case 'n' -> parseLiteral("null", null);
                default -> parseNumber();
            };
        }

        private Map<String, Object> parseObject() {
            expect('{');
            Map<String, Object> map = new LinkedHashMap<>();
            skip();
            if (peek('}')) {
                i++;
                return map;
            }
            while (true) {
                skip();
                String key = parseString();
                skip();
                expect(':');
                Object value = parseValue();
                map.put(key, value);
                skip();
                if (peek('}')) {
                    i++;
                    return map;
                }
                expect(',');
            }
        }

        private List<Object> parseArray() {
            expect('[');
            List<Object> list = new ArrayList<>();
            skip();
            if (peek(']')) {
                i++;
                return list;
            }
            while (true) {
                list.add(parseValue());
                skip();
                if (peek(']')) {
                    i++;
                    return list;
                }
                expect(',');
            }
        }

        private String parseString() {
            expect('"');
            StringBuilder sb = new StringBuilder();
            while (i < json.length()) {
                char c = json.charAt(i++);
                if (c == '"') {
                    return sb.toString();
                }
                if (c == '\\') {
                    if (i >= json.length()) {
                        break;
                    }
                    char e = json.charAt(i++);
                    sb.append(switch (e) {
                        case '"', '\\', '/' -> e;
                        case 'n' -> '\n';
                        case 'r' -> '\r';
                        case 't' -> '\t';
                        default -> e;
                    });
                } else {
                    sb.append(c);
                }
            }
            throw new IllegalArgumentException("Unterminated JSON string");
        }

        private Object parseNumber() {
            int start = i;
            if (peek('-')) {
                i++;
            }
            while (i < json.length() && (Character.isDigit(json.charAt(i)) || json.charAt(i) == '.')) {
                i++;
            }
            String raw = json.substring(start, i);
            if (raw.contains(".")) {
                return Double.parseDouble(raw);
            }
            long value = Long.parseLong(raw);
            if (value >= Integer.MIN_VALUE && value <= Integer.MAX_VALUE) {
                return (int) value;
            }
            return value;
        }

        private Object parseLiteral(String literal, Object value) {
            if (!json.startsWith(literal, i)) {
                throw new IllegalArgumentException("Invalid JSON literal at " + i);
            }
            i += literal.length();
            return value;
        }

        private void skip() {
            while (i < json.length() && Character.isWhitespace(json.charAt(i))) {
                i++;
            }
        }

        private boolean peek(char c) {
            return i < json.length() && json.charAt(i) == c;
        }

        private void expect(char c) {
            skip();
            if (!peek(c)) {
                throw new IllegalArgumentException("Expected '" + c + "' at " + i);
            }
            i++;
        }
    }
}
