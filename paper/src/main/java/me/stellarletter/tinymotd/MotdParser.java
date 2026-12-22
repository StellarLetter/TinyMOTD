package me.stellarletter.tinymotd;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 轻量 MOTD 文本解析器（纯 Java，无 Minecraft 依赖，方便单元测试）。
 *
 * <p>支持：</p>
 * <ul>
 *   <li>原版 {@code &} / {@code §} 颜色与格式码（0-9、a-f、k-o、r）；</li>
 *   <li>十六进制颜色 {@code &#RRGGBB} / {@code &#RGB}（& 或 § 开头均可）；</li>
 *   <li>{@code <gradient:#RRGGBB:#RRGGBB[:...]>文本</gradient>} 逐字符渐变；</li>
 *   <li>{@code <rainbow>文本</rainbow>} 逐字符彩虹。</li>
 * </ul>
 *
 * <p>经典格式码的行为与原版一致：颜色码会重置格式，{@code &l} 等格式会一直保持到
 * 下一次颜色码或 {@code &r}。渐变/彩虹标签只负责颜色，不改变加粗等格式；
 * 标签必须成对且正确嵌套，未匹配的标签按普通文本输出。</p>
 */
public final class MotdParser {

    public static final int MAX_GRADIENT_STOPS = 8;

    private static final int[] LEGACY_COLORS = {
            0x000000, 0x0000AA, 0x00AA00, 0x00AAAA,
            0xAA0000, 0xAA00AA, 0xFFAA00, 0xAAAAAA,
            0x555555, 0x5555FF, 0x55FF55, 0x55FFFF,
            0xFF5555, 0xFF55FF, 0xFFFF55, 0xFFFFFF
    };

    /** 一段相同样式（颜色 + 五个格式开关）的文本。color 为 null 表示未设置颜色。 */
    public record Run(String text, Integer color, boolean bold, boolean italic,
                      boolean underlined, boolean strikethrough, boolean obfuscated) {
    }

    private record OpenTag(String name, int start, int end, int[] stops) {
    }

    private record CloseTag(String name, int end) {
    }

    private record Match(OpenTag open, int closeStart, int closeEnd, int total) {
    }

    private static final class Frame {
        private final int total;
        private final int[] stops; // null = rainbow
        private int consumed;

        private Frame(int total, int[] stops) {
            this.total = total;
            this.stops = stops;
        }

        private Integer color() {
            if (stops == null) {
                double t = total <= 0 ? 0.0 : consumed / (double) total;
                return hsvToRgb(t * 360.0, 1.0, 1.0);
            }
            if (total <= 1) {
                return stops[0];
            }
            double scaled = (consumed / (double) (total - 1)) * (stops.length - 1);
            int index = (int) Math.floor(scaled);
            if (index < 0) {
                index = 0;
            }
            if (index >= stops.length - 1) {
                return stops[stops.length - 1];
            }
            return lerpColor(stops[index], stops[index + 1], scaled - index);
        }
    }

    private static final class LegacyState {
        private Integer color;
        private boolean bold;
        private boolean italic;
        private boolean underlined;
        private boolean strikethrough;
        private boolean obfuscated;

        private void setColor(int rgb) {
            this.color = rgb;
            // 与原版一致：颜色码会清除之前的格式
            this.bold = false;
            this.italic = false;
            this.underlined = false;
            this.strikethrough = false;
            this.obfuscated = false;
        }

        private void reset() {
            this.color = null;
            this.bold = false;
            this.italic = false;
            this.underlined = false;
            this.strikethrough = false;
            this.obfuscated = false;
        }
    }

    private static final class RunBuilder {
        private final List<Run> runs = new ArrayList<>();
        private final StringBuilder text = new StringBuilder();
        private Integer color;
        private boolean bold;
        private boolean italic;
        private boolean underlined;
        private boolean strikethrough;
        private boolean obfuscated;

        private void append(int codePoint, Integer color, boolean bold, boolean italic,
                            boolean underlined, boolean strikethrough, boolean obfuscated) {
            if (text.length() > 0 && (!Objects.equals(this.color, color)
                    || this.bold != bold || this.italic != italic
                    || this.underlined != underlined || this.strikethrough != strikethrough
                    || this.obfuscated != obfuscated)) {
                flush();
            }
            if (text.length() == 0) {
                this.color = color;
                this.bold = bold;
                this.italic = italic;
                this.underlined = underlined;
                this.strikethrough = strikethrough;
                this.obfuscated = obfuscated;
            }
            text.appendCodePoint(codePoint);
        }

        private void flush() {
            if (text.length() > 0) {
                runs.add(new Run(text.toString(), color, bold, italic, underlined, strikethrough, obfuscated));
                text.setLength(0);
            }
        }

        private List<Run> finish() {
            flush();
            return List.copyOf(runs);
        }
    }

    private MotdParser() {
    }

    public static List<Run> parseRuns(String input) {
        if (input == null || input.isEmpty()) {
            return List.of();
        }

        Map<Integer, Match> openByStart = new HashMap<>();
        Map<Integer, Integer> closeEndByStart = new HashMap<>();
        for (Match match : findMatches(input)) {
            openByStart.put(match.open().start(), match);
            closeEndByStart.put(match.closeStart(), match.closeEnd());
        }

        RunBuilder out = new RunBuilder();
        Deque<Frame> frames = new ArrayDeque<>();
        LegacyState legacy = new LegacyState();
        int i = 0;
        int n = input.length();

        while (i < n) {
            char c = input.charAt(i);

            if (c == '<') {
                Match match = openByStart.get(i);
                if (match != null) {
                    frames.addLast(new Frame(match.total(), match.open().stops()));
                    i = match.open().end();
                    continue;
                }
                Integer closeEnd = closeEndByStart.get(i);
                if (closeEnd != null) {
                    if (!frames.isEmpty()) {
                        frames.removeLast();
                    }
                    i = closeEnd;
                    continue;
                }
            }

            if (c == '&' || c == '§') {
                int consumed = applyLegacy(input, i, legacy);
                if (consumed > 0) {
                    out.flush();
                    i += consumed;
                    continue;
                }
            }

            Integer color = legacy.color;
            if (color == null && !frames.isEmpty()) {
                color = frames.peekLast().color();
            }

            int codePoint = input.codePointAt(i);
            out.append(codePoint, color, legacy.bold, legacy.italic, legacy.underlined,
                    legacy.strikethrough, legacy.obfuscated);
            for (Frame frame : frames) {
                frame.consumed++;
            }
            i += Character.charCount(codePoint);
        }

        return out.finish();
    }

    /**
     * 第一遍：匹配成对的 gradient/rainbow 标签并计算每个标签内的可见字符数
     * （标签本身与颜色码不计入渐变长度）。
     */
    private static List<Match> findMatches(String s) {
        int n = s.length();
        Deque<OpenTag> stack = new ArrayDeque<>();
        List<Match> matches = new ArrayList<>();

        for (int i = 0; i < n; ) {
            if (s.charAt(i) != '<') {
                i++;
                continue;
            }
            OpenTag open = parseOpenTag(s, i);
            if (open != null) {
                stack.addLast(open);
                i = open.end();
                continue;
            }
            CloseTag close = parseCloseTag(s, i);
            if (close != null) {
                if (!stack.isEmpty() && stack.peekLast().name().equals(close.name())) {
                    OpenTag top = stack.removeLast();
                    matches.add(new Match(top, i, close.end(), 0));
                }
                i = close.end();
                continue;
            }
            i++;
        }

        Map<Integer, Integer> openEndsByStart = new HashMap<>();
        Map<Integer, Integer> closeEndsByStart = new HashMap<>();
        for (Match match : matches) {
            openEndsByStart.put(match.open().start(), match.open().end());
            closeEndsByStart.put(match.closeStart(), match.closeEnd());
        }

        List<Match> result = new ArrayList<>(matches.size());
        for (Match match : matches) {
            int total = visibleLength(s, match.open().end(), match.closeStart(),
                    openEndsByStart, closeEndsByStart);
            result.add(new Match(match.open(), match.closeStart(), match.closeEnd(), total));
        }
        return result;
    }

    private static int visibleLength(String s, int start, int end,
                                     Map<Integer, Integer> openEndsByStart,
                                     Map<Integer, Integer> closeEndsByStart) {
        int count = 0;
        for (int i = start; i < end; ) {
            char c = s.charAt(i);
            if (c == '<') {
                Integer next = openEndsByStart.get(i);
                if (next != null && next <= end) {
                    i = next;
                    continue;
                }
                Integer closeEnd = closeEndsByStart.get(i);
                if (closeEnd != null && closeEnd <= end) {
                    i = closeEnd;
                    continue;
                }
            }
            if (c == '&' || c == '§') {
                int length = legacyLength(s, i, end);
                if (length > 0) {
                    i += length;
                    continue;
                }
            }
            int codePoint = s.codePointAt(i);
            count++;
            i += Character.charCount(codePoint);
        }
        return count;
    }

    private static int applyLegacy(String s, int i, LegacyState state) {
        if (i + 1 >= s.length()) {
            return 0;
        }
        char marker = s.charAt(i);
        if (marker != '&' && marker != '§') {
            return 0;
        }
        char next = s.charAt(i + 1);

        if (next == '#') {
            int j = i + 2;
            int digits = 0;
            while (j < s.length() && isHexDigit(s.charAt(j))) {
                j++;
                digits++;
            }
            if (digits != 3 && digits != 6) {
                return 0;
            }
            Integer rgb = parseHexDigits(s, i + 2, digits);
            if (rgb == null) {
                return 0;
            }
            state.setColor(rgb);
            return 2 + digits;
        }

        char code = Character.toLowerCase(next);
        if (code >= '0' && code <= '9') {
            state.setColor(LEGACY_COLORS[code - '0']);
            return 2;
        }
        if (code >= 'a' && code <= 'f') {
            state.setColor(LEGACY_COLORS[10 + code - 'a']);
            return 2;
        }
        switch (code) {
            case 'k' -> state.obfuscated = true;
            case 'l' -> state.bold = true;
            case 'm' -> state.strikethrough = true;
            case 'n' -> state.underlined = true;
            case 'o' -> state.italic = true;
            case 'r' -> state.reset();
            default -> {
                return 0;
            }
        }
        return 2;
    }

    private static int legacyLength(String s, int i, int limit) {
        if (i + 1 >= limit) {
            return 0;
        }
        char marker = s.charAt(i);
        if (marker != '&' && marker != '§') {
            return 0;
        }
        char next = s.charAt(i + 1);
        if (next == '#') {
            int j = i + 2;
            int digits = 0;
            while (j < limit && isHexDigit(s.charAt(j))) {
                j++;
                digits++;
            }
            return digits == 3 || digits == 6 ? 2 + digits : 0;
        }
        char code = Character.toLowerCase(next);
        if ((code >= '0' && code <= '9') || (code >= 'a' && code <= 'f')
                || code == 'k' || code == 'l' || code == 'm'
                || code == 'n' || code == 'o' || code == 'r') {
            return 2;
        }
        return 0;
    }

    private static OpenTag parseOpenTag(String s, int i) {
        if (s.regionMatches(true, i, "<rainbow>", 0, 9)) {
            return new OpenTag("rainbow", i, i + 9, null);
        }
        final String prefix = "<gradient:";
        if (!s.regionMatches(true, i, prefix, 0, prefix.length())) {
            return null;
        }
        int gt = s.indexOf('>', i + prefix.length());
        if (gt < 0) {
            return null;
        }
        String[] parts = s.substring(i + prefix.length(), gt).split(":", -1);
        if (parts.length < 2 || parts.length > MAX_GRADIENT_STOPS) {
            return null;
        }
        int[] stops = new int[parts.length];
        for (int k = 0; k < parts.length; k++) {
            Integer rgb = parseHex(parts[k].trim());
            if (rgb == null) {
                return null;
            }
            stops[k] = rgb;
        }
        return new OpenTag("gradient", i, gt + 1, stops);
    }

    private static CloseTag parseCloseTag(String s, int i) {
        if (s.regionMatches(true, i, "</gradient>", 0, 11)) {
            return new CloseTag("gradient", i + 11);
        }
        if (s.regionMatches(true, i, "</rainbow>", 0, 10)) {
            return new CloseTag("rainbow", i + 10);
        }
        return null;
    }

    /** 解析 {@code #RGB} / {@code #RRGGBB}；非法返回 null。 */
    private static Integer parseHex(String raw) {
        if (raw == null || raw.length() < 4 || raw.charAt(0) != '#') {
            return null;
        }
        int digits = raw.length() - 1;
        if (digits != 3 && digits != 6) {
            return null;
        }
        return parseHexDigits(raw, 1, digits);
    }

    private static Integer parseHexDigits(String s, int start, int digits) {
        for (int i = start; i < start + digits; i++) {
            if (!isHexDigit(s.charAt(i))) {
                return null;
            }
        }
        int value;
        try {
            value = Integer.parseInt(s.substring(start, start + digits), 16);
        } catch (NumberFormatException e) {
            return null;
        }
        if (digits == 3) {
            int r = (value >> 8) & 0xF;
            int g = (value >> 4) & 0xF;
            int b = value & 0xF;
            value = (r * 17 << 16) | (g * 17 << 8) | (b * 17);
        }
        return value & 0xFFFFFF;
    }

    private static boolean isHexDigit(char c) {
        return (c >= '0' && c <= '9') || (c >= 'a' && c <= 'f') || (c >= 'A' && c <= 'F');
    }

    private static int lerpColor(int a, int b, double t) {
        int ar = (a >> 16) & 0xFF;
        int ag = (a >> 8) & 0xFF;
        int ab = a & 0xFF;
        int br = (b >> 16) & 0xFF;
        int bg = (b >> 8) & 0xFF;
        int bb = b & 0xFF;
        int r = (int) Math.round(ar + (br - ar) * t);
        int g = (int) Math.round(ag + (bg - ag) * t);
        int bl = (int) Math.round(ab + (bb - ab) * t);
        return (r << 16) | (g << 8) | bl;
    }

    private static int hsvToRgb(double hue, double saturation, double value) {
        double h = ((hue % 360.0) + 360.0) % 360.0;
        double c = value * saturation;
        double x = c * (1.0 - Math.abs((h / 60.0) % 2.0 - 1.0));
        double m = value - c;
        double r;
        double g;
        double b;
        if (h < 60) {
            r = c;
            g = x;
            b = 0;
        } else if (h < 120) {
            r = x;
            g = c;
            b = 0;
        } else if (h < 180) {
            r = 0;
            g = c;
            b = x;
        } else if (h < 240) {
            r = 0;
            g = x;
            b = c;
        } else if (h < 300) {
            r = x;
            g = 0;
            b = c;
        } else {
            r = c;
            g = 0;
            b = x;
        }
        int ri = (int) Math.round((r + m) * 255.0);
        int gi = (int) Math.round((g + m) * 255.0);
        int bi = (int) Math.round((b + m) * 255.0);
        return ((ri & 0xFF) << 16) | ((gi & 0xFF) << 8) | (bi & 0xFF);
    }
}
