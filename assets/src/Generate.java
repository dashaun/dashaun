// Generates the profile README artwork in ../ as self-contained SVGs.
// Text is converted to vector paths (JetBrains Mono), so GitHub renders
// every glyph exactly, with no web font to load.
//
// Run from the repo root:
//   java assets/src/Generate.java [path/to/JetBrains/Mono/fonts/dir]

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.font.FontRenderContext;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.*;
import java.util.*;

public class Generate {

    // Palette, sampled from the native-image log in the header photo.
    static final String BG = "#2C2525";       // warm terminal charcoal
    static final String EDGE = "#4A3E3E";     // 1px panel edge, visible on GitHub dark
    static final String TEXT = "#E9E2E0";     // log text
    static final String DIM = "#A99C9A";      // secondary log text (5.6:1 on BG)
    static final String STEP = "#F38D70";     // the [n/7] step labels
    static final String SPRING = "#6DB33F";   // Spring green, success
    static final String HEAD = "#FFF8F5";     // display text

    static Path fontDir;
    static final Map<String, Font> fonts = new HashMap<>();
    static final FontRenderContext FRC = new FontRenderContext(null, true, true);

    static Font font(String weight, float size) throws Exception {
        Font base = fonts.get(weight);
        if (base == null) {
            base = Font.createFont(Font.TRUETYPE_FONT, fontDir.resolve("JetBrainsMono-" + weight + ".ttf").toFile());
            fonts.put(weight, base);
        }
        return base.deriveFont(size);
    }

    /** A run of text in one weight and color. */
    record Run(String text, String weight, String color) {}

    static Run r(String t, String w, String c) { return new Run(t, w, c); }

    static double advance(Run run, float size) throws Exception {
        return font(run.weight, size).createGlyphVector(FRC, run.text).getLogicalBounds().getWidth();
    }

    static double width(float size, Run... runs) throws Exception {
        double w = 0;
        for (Run run : runs) w += advance(run, size);
        return w;
    }

    static String pathData(Shape shape) {
        StringBuilder d = new StringBuilder();
        double[] c = new double[6];
        for (PathIterator it = shape.getPathIterator(null); !it.isDone(); it.next()) {
            switch (it.currentSegment(c)) {
                case PathIterator.SEG_MOVETO -> d.append('M').append(n(c[0])).append(' ').append(n(c[1]));
                case PathIterator.SEG_LINETO -> d.append('L').append(n(c[0])).append(' ').append(n(c[1]));
                case PathIterator.SEG_QUADTO -> d.append('Q').append(n(c[0])).append(' ').append(n(c[1]))
                        .append(' ').append(n(c[2])).append(' ').append(n(c[3]));
                case PathIterator.SEG_CUBICTO -> d.append('C').append(n(c[0])).append(' ').append(n(c[1]))
                        .append(' ').append(n(c[2])).append(' ').append(n(c[3]))
                        .append(' ').append(n(c[4])).append(' ').append(n(c[5]));
                case PathIterator.SEG_CLOSE -> d.append('Z');
            }
        }
        return d.toString();
    }

    static String n(double v) {
        String s = String.format(Locale.ROOT, "%.1f", v);
        return s.endsWith(".0") ? s.substring(0, s.length() - 2) : s;
    }

    /** Renders runs as paths starting at (x, baseline y). */
    static String text(double x, double y, float size, Run... runs) throws Exception {
        StringBuilder out = new StringBuilder();
        for (Run run : runs) {
            if (!run.text.isBlank()) {
                Shape outline = font(run.weight, size).createGlyphVector(FRC, run.text).getOutline((float) x, (float) y);
                out.append("<path fill=\"").append(run.color).append("\" d=\"").append(pathData(outline)).append("\"/>");
            }
            x += advance(run, size);
        }
        return out.toString();
    }

    static String textRight(double right, double y, float size, Run... runs) throws Exception {
        return text(right - width(size, runs), y, size, runs);
    }

    static String svg(int w, int h, String title, String style, String body) {
        return """
                <svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 %d %d" width="%d" height="%d" role="img" aria-label="%s">
                <title>%s</title>
                %s
                <rect x="1" y="1" width="%d" height="%d" rx="20" fill="%s" stroke="%s" stroke-width="2"/>
                %s
                </svg>
                """.formatted(w, h, w, h, title, title, style == null ? "" : "<style>" + style + "</style>",
                w - 2, h - 2, BG, EDGE, body);
    }

    static void write(String name, String content) throws Exception {
        Path out = Path.of("assets", name);
        Files.writeString(out, content);
        System.out.printf("%-28s %6.1f KB%n", out, Files.size(out) / 1024.0);
    }

    // ---------------------------------------------------------------- hero

    static void boot() throws Exception {
        int W = 1600, H = 780, X = 72, R = W - 72;
        float log = 32f, display = 68f;
        StringBuilder b = new StringBuilder();

        b.append("<g class=\"l l1\">")
                .append(text(X, 104, log, r("[7/7]", "Bold", STEP), r(" Creating image...", "Regular", TEXT)))
                .append(text(760, 104, log, r("[****]", "Regular", DIM)))
                .append(textRight(R, 104, log, r("(0.9s @ 0.42GB)", "Regular", DIM)))
                .append("</g>");
        b.append("<rect class=\"l l2\" x=\"").append(X).append("\" y=\"138\" width=\"").append(R - X)
                .append("\" height=\"2\" fill=\"").append(DIM).append("\" opacity=\".45\"/>");
        b.append("<g class=\"l l3\">")
                .append(text(X, 200, log, r("Finished generating ", "Regular", SPRING), r("'dashaun'", "Bold", TEXT),
                        r(" in 41.2s.", "Regular", TEXT)))
                .append("</g>");
        b.append("<g class=\"l l4\">")
                .append(text(X, 292, log, r("$", "Bold", SPRING), r(" ./dashaun", "Regular", TEXT)))
                .append("</g>");

        String[] tagline = {"Deliberately practicing to build,", "run, and manage better software,", "faster."};
        double lh = 92, y0 = 406;
        double charW = advance(r("M", "ExtraBold", HEAD), display);
        b.append("<clipPath id=\"panel\"><rect x=\"1\" y=\"1\" width=\"").append(W - 2).append("\" height=\"").append(H - 2)
                .append("\" rx=\"20\"/></clipPath><g clip-path=\"url(#panel)\">");
        double delay = 1.3;
        for (int i = 0; i < tagline.length; i++) {
            double y = y0 + i * lh;
            b.append(text(X, y, display, r(tagline[i], "ExtraBold", HEAD)));
            int chars = tagline[i].length();
            double dur = chars * 0.035;
            // A charcoal shutter steps right one character at a time, revealing the line.
            // Its resting position is off the text, so the line is visible without animation.
            b.append("<rect class=\"type\" style=\"--d:").append(n(chars * charW)).append("px;animation-duration:")
                    .append(String.format(Locale.ROOT, "%.2fs", dur)).append(";animation-delay:")
                    .append(String.format(Locale.ROOT, "%.2fs", delay)).append(";animation-timing-function:steps(")
                    .append(chars).append(",end)\" x=\"").append(X).append("\" y=\"").append(n(y - 64))
                    .append("\" width=\"").append(W).append("\" height=\"").append(n(lh)).append("\" fill=\"").append(BG)
                    .append("\" transform=\"translate(").append(n(chars * charW)).append(" 0)\"/>");
            delay += dur + 0.12;
        }
        b.append("</g>");
        double cx = X + "faster.".length() * charW + 10;
        b.append("<rect class=\"cursor\" style=\"animation-delay:").append(String.format(Locale.ROOT, "%.2fs", delay))
                .append("\" x=\"").append(n(cx)).append("\" y=\"").append(n(y0 + 2 * lh - 54)).append("\" width=\"")
                .append(n(charW * .62)).append("\" height=\"64\" fill=\"").append(SPRING).append("\"/>");

        b.append("<g class=\"l l5\" style=\"animation-delay:").append(String.format(Locale.ROOT, "%.2fs", delay + .25)).append("\">")
                .append(text(X, 706, log, r("Started ", "Regular", SPRING), r("DaShaun", "Bold", TEXT),
                        r(" in 0.042 seconds (process running for 0.044)", "Regular", DIM)))
                .append("</g>");

        String style = """
                .l{animation:in .5s cubic-bezier(.16,1,.3,1) backwards}
                .l1{animation-delay:.1s}.l2{animation-delay:.35s}.l3{animation-delay:.6s}.l4{animation-delay:.95s}
                @keyframes in{from{opacity:0;transform:translateY(6px)}}
                .type{animation-name:type;animation-fill-mode:backwards}
                @keyframes type{from{transform:translate(0,0)}to{transform:translate(var(--d),0)}}
                .cursor{animation:blink 1.1s steps(1,end) 7 backwards}
                @keyframes blink{0%{opacity:0}50%{opacity:1}}
                @media (prefers-reduced-motion:reduce){*{animation:none!important}}
                """;
        write("boot.svg", svg(W, H,
                "[7/7] Creating image. Finished generating dashaun. $ ./dashaun. Deliberately practicing to build, run, and manage better software, faster. Started DaShaun in 0.042 seconds.",
                style, b.toString()));
    }

    // ---------------------------------------------------------------- section headers

    static void step(int i, int of, String slug, String title, String detail) throws Exception {
        int W = 1600, H = 124, X = 64, R = W - 64;
        float size = 46f;
        double y = 80;
        StringBuilder b = new StringBuilder();
        b.append(text(X, y, size, r("[" + i + "/" + of + "]", "Bold", STEP), r(" " + title, "Bold", TEXT),
                r("...", "Regular", DIM)));
        String bar = "[" + "*".repeat(i) + " ".repeat(of - i) + "]";
        b.append(text(860, y, size, r(bar, "Regular", i == of ? SPRING : DIM)));
        b.append(textRight(R, y, size, r(detail, "Regular", DIM)));
        write("step-" + slug + ".svg", svg(W, H, "[" + i + "/" + of + "] " + title + " " + detail, null, b.toString()));
    }

    // ---------------------------------------------------------------- link keys

    static void key(String slug, String label, boolean primary) throws Exception {
        float size = 30f;
        Run arrow = r("→ ", "Bold", primary ? BG : STEP);
        Run text = r(label, primary ? "Bold" : "Medium", primary ? BG : TEXT);
        int pad = 30, H = 72;
        int W = (int) Math.ceil(width(size, arrow, text) + pad * 2);
        String fill = primary ? SPRING : BG;
        String stroke = primary ? SPRING : EDGE;
        String body = text(pad, 47, size, arrow, text);
        write("key-" + slug + ".svg", """
                <svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 %d %d" width="%d" height="%d" role="img" aria-label="%s">
                <title>%s</title>
                <rect x="1" y="1" width="%d" height="%d" rx="16" fill="%s" stroke="%s" stroke-width="2"/>
                %s
                </svg>
                """.formatted(W, H, W, H, label, label, W - 2, H - 2, fill, stroke, body));
    }

    // ---------------------------------------------------------------- header photo

    /** Rounds the header photo's corners so it reads as the same panel family. */
    static void header() throws Exception {
        BufferedImage src = ImageIO.read(new File("code-native-compile.png"));
        int w = src.getWidth(), h = src.getHeight();
        BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = out.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.fill(new RoundRectangle2D.Double(0, 0, w, h, 48, 48));
        g.setComposite(AlphaComposite.SrcIn);
        g.drawImage(src, 0, 0, null);
        g.dispose();
        File png = new File(System.getProperty("java.io.tmpdir"), "header-rounded.png");
        ImageIO.write(out, "png", png);
        Process p = new ProcessBuilder("cwebp", "-quiet", "-q", "86", "-alpha_q", "100", png.getPath(), "-o", "assets/header.webp")
                .inheritIO().start();
        if (p.waitFor() != 0) throw new IllegalStateException("cwebp failed");
        System.out.printf("%-28s %6.1f KB%n", "assets/header.webp", Files.size(Path.of("assets/header.webp")) / 1024.0);
    }

    public static void main(String[] args) throws Exception {
        fontDir = Path.of(args.length > 0 ? args[0] : System.getProperty("user.home") + "/Library/Fonts");
        header();
        boot();
        step(1, 5, "now", "Working on now", "(4 threads)");
        step(2, 5, "interests", "Interests", "(6 reachable)");
        step(3, 5, "shows", "Shows", "(2 live)");
        step(4, 5, "book", "Pro Spring Boot 4", "(Apress)");
        step(5, 5, "find-me", "Find me", "(6 endpoints)");
        key("site", "dashaun.com", false);
        key("youtube", "YouTube", false);
        key("bluesky", "Bluesky", false);
        key("linkedin", "LinkedIn", false);
        key("x", "X", false);
        key("book-time", "Book time with me", true);
    }
}
