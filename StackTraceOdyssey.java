import java.io.*;
import java.util.*;

/**
 * STACK TRACE ODYSSEY - a survival horror / dating sim for developers.
 * Author: Crystelle Villanueva
 * Compile: javac StackTraceOdyssey.java    Run: java StackTraceOdyssey   (--plain = no color)
 */
public class StackTraceOdyssey {
    // =====================================================================
    //  VIEW: colors, frame, input
    // =====================================================================

    static final class C {
        static final String RESET = "\u001B[0m", BOLD = "\u001B[1m", DIM = "\u001B[2m";
        static final String RED = "\u001B[91m", GREEN = "\u001B[92m", YELLOW = "\u001B[93m";
        static final String BLUE = "\u001B[94m", PINK = "\u001B[95m", CYAN = "\u001B[96m";
        static final String WHITE = "\u001B[97m", BROWN = "\u001B[33m", PURPLE = "\u001B[35m";

        static String paint(String color, String text) { return color + text + RESET; }
    }

    static final class Screen {
        static final int WIDTH = 78;   // fits a default 80-column window
        static final int HEIGHT = 22;  // rows inside the frame
        static boolean color = true;
        static int speed = 100;        // animation delay in percent (0 = off)
        private static final Scanner IN = new Scanner(System.in);
        private static final boolean INTERACTIVE = System.console() != null;

        /** Windows 10+ consoles need a child cmd call to switch ANSI on. */
        static void enableAnsi() {
            if (!System.getProperty("os.name").toLowerCase().contains("win")) return;
            try {
                new ProcessBuilder("cmd", "/c", "").inheritIO().start().waitFor();
            } catch (Exception e) {
                System.out.println("Could not enable colors. Try: java BaristaGame --plain");
            }
        }

        static String rep(String s, int n) {
            StringBuilder b = new StringBuilder();
            for (int i = 0; i < n; i++) b.append(s);
            return b.toString();
        }

        static String strip(String s) { return s.replaceAll("\u001B\\[[;\\d]*m", ""); }

        static String pad(String s, int width) {
            return s + rep(" ", Math.max(0, width - strip(s).length()));
        }

        /** Pads every line to one width so ASCII art stays aligned when centered. */
        static List<String> block(String color, String... art) {
            int w = 0;
            for (String s : art) w = Math.max(w, s.length());
            List<String> out = new ArrayList<>();
            for (String s : art) out.add(C.paint(color, pad(s, w)));
            return out;
        }

        static void draw(String title, List<String> lines) {
            int inner = WIDTH - 2;
            String edge = C.paint(C.BROWN, "|");
            String bar = C.paint(C.BROWN, "+" + rep("=", inner) + "+");
            List<String> rows = new ArrayList<>();
            rows.add(bar);
            rows.add(edge + center(C.paint(C.BOLD + C.YELLOW, title), inner) + edge);
            rows.add(C.paint(C.BROWN, "+" + rep("-", inner) + "+"));
            int top = Math.max(0, (HEIGHT - lines.size()) / 2);
            for (int i = 0; i < Math.max(HEIGHT, lines.size()); i++) {
                int k = i - top;
                String s = (k >= 0 && k < lines.size()) ? lines.get(k) : "";
                rows.add(edge + center(s, inner) + edge);
            }
            rows.add(bar);

            // Overwrite in place (no full clear) and send in one write: no flicker.
            StringBuilder out = new StringBuilder();
            if (color) {
                out.append("\u001B[?25l\u001B[H");
                for (String r : rows) out.append(r).append("\u001B[K\n");
                out.append("\u001B[J");
            } else {
                out.append(rep("\n", 40));
                for (String r : rows) out.append(strip(r)).append('\n');
            }
            System.out.print(out);
            System.out.flush();
        }

        private static int waiting() {
            try { return System.in.available(); }
            catch (IOException e) { return 0; }
        }

        /** True if the player pressed Enter while a scene was playing. */
        static boolean skipPressed() {
            if (!INTERACTIVE || waiting() == 0 || !IN.hasNextLine()) return false;
            IN.nextLine();
            return true;
        }

        private static String center(String s, int width) {
            int left = Math.max(0, (width - strip(s).length()) / 2);
            return pad(rep(" ", left) + s, width);
        }

        static void sleep(int ms) {
            try { Thread.sleep((long) ms * speed / 100); }
            catch (InterruptedException e) { Thread.currentThread().interrupt(); }
        }

        static String ask(String prompt) {
            while (skipPressed()) { }     // ignore keys mashed during animations
            if (color) System.out.print("\u001B[?25h");
            String p = " " + prompt + " > ";
            System.out.print(color ? C.paint(C.CYAN, p) : p);
            System.out.flush();
            if (!IN.hasNextLine()) {        // input closed (Ctrl+D / Ctrl+Z)
                System.out.println("\nGoodbye!");
                System.exit(0);
            }
            return IN.nextLine().trim();
        }

        static void pause() { ask("Press Enter"); }

        static void page(String title, String... lines) {
            draw(title, Arrays.asList(lines));
            pause();
        }

        static int choose(String title, List<String> lines, int min, int max) {
            while (true) {
                draw(title, lines);
                try {
                    int n = Integer.parseInt(ask("Choose " + min + "-" + max));
                    if (n >= min && n <= max) return n;
                } catch (NumberFormatException ignored) { }
            }
        }
    }

    // =====================================================================
    //  ANIMATION ENGINE: a character canvas plus particles
    // =====================================================================

    interface Painter { void paint(Canvas c, int t); }

    static final class Canvas {
        static final int W = Screen.WIDTH - 2, H = Screen.HEIGHT;
        private final char[][] ch = new char[H][W];
        private final String[][] col = new String[H][W];

        Canvas() {
            for (char[] row : ch) Arrays.fill(row, ' ');
        }

        /** Spaces are transparent, so sprites can overlap scenery. */
        void put(int x, int y, String text, String color) {
            if (y < 0 || y >= H) return;
            for (int i = 0; i < text.length(); i++) {
                int px = x + i;
                if (px < 0 || px >= W || text.charAt(i) == ' ') continue;
                ch[y][px] = text.charAt(i);
                col[y][px] = color;
            }
        }

        void sprite(int x, int y, String color, String... rows) {
            for (int i = 0; i < rows.length; i++) put(x, y + i, rows[i], color);
        }

        void center(int y, String text, String color) { put((W - text.length()) / 2, y, text, color); }

        void iris(double r) {
            for (int y = 0; y < H; y++)
                for (int x = 0; x < W; x++) {
                    double d = Math.hypot((x - W / 2) / 2.0, y - H / 2);
                    if (d > r) ch[y][x] = ' ';
                    else if (d > r - 1) { ch[y][x] = '*'; col[y][x] = C.YELLOW; }
                }
        }

        List<String> lines() {
            List<String> out = new ArrayList<>();
            for (int y = 0; y < H; y++) {
                StringBuilder b = new StringBuilder();
                String current = null;
                for (int x = 0; x < W; x++) {
                    if (col[y][x] != null && !col[y][x].equals(current)) {
                        current = col[y][x];
                        b.append(current);
                    }
                    b.append(ch[y][x]);
                }
                out.add(b.append(C.RESET).toString());
            }
            return out;
        }
    }

    static final class Particles {
        private static final Random R = new Random();
        private static final String[] COLORS = { C.RED, C.GREEN, C.YELLOW, C.PINK, C.CYAN, C.WHITE };
        private final List<double[]> list = new ArrayList<>();   // x, y, vx, vy, life, color, glyph
        private final List<double[]> rings = new ArrayList<>();  // x, y, radius
        private final String glyphs;
        private final double gravity;

        Particles(String glyphs, double gravity) { this.glyphs = glyphs; this.gravity = gravity; }

        void burst(double x, double y, int count) {
            int color = R.nextInt(COLORS.length);
            rings.add(new double[] { x, y, 1 });
            for (int i = 0; i < count; i++) {
                double angle = R.nextDouble() * Math.PI * 2, power = 0.3 + R.nextDouble() * 0.9;
                list.add(new double[] { x, y, Math.cos(angle) * power * 2.2, Math.sin(angle) * power,
                    12 + R.nextInt(16), i % 3 == 0 ? R.nextInt(COLORS.length) : color, R.nextInt(glyphs.length()) });
            }
        }

        void step(Canvas c) {
            for (Iterator<double[]> it = rings.iterator(); it.hasNext(); ) {
                double[] g = it.next();
                for (int a = 0; a < 36; a++)
                    c.put((int) Math.round(g[0] + Math.cos(a * Math.PI / 18) * g[2] * 2),
                          (int) Math.round(g[1] + Math.sin(a * Math.PI / 18) * g[2]),
                          g[2] < 5 ? "+" : ".", C.WHITE);
                g[2] += 1.2;
                if (g[2] > 11) it.remove();
            }
            for (Iterator<double[]> it = list.iterator(); it.hasNext(); ) {
                double[] p = it.next();
                p[0] += p[2];
                p[1] += p[3];
                p[2] *= 0.93;                 // air drag
                p[3] = p[3] * 0.93 + gravity;
                if (--p[4] <= 0) { it.remove(); continue; }
                String glyph = p[4] < 5 ? "." : String.valueOf(glyphs.charAt((int) p[6]));
                c.put((int) Math.round(p[0] - p[2]), (int) Math.round(p[1] - p[3]), "'", COLORS[(int) p[5]]);
                c.put((int) Math.round(p[0]), (int) Math.round(p[1]), glyph, COLORS[(int) p[5]]);
            }
        }
    }

    static final class Art {
        static void play(String title, int frames, Painter painter) {
            if (Screen.speed == 0) return;
            long next = System.nanoTime();
            for (int t = 0; t < frames; t++) {
                Canvas c = new Canvas();
                painter.paint(c, t);
                if (t < 14) c.iris(ease(t / 14.0) * 46);
                Screen.draw(title, c.lines());
                next += 330_000L * Screen.speed;      // steady 30 fps at normal speed
                long wait = (next - System.nanoTime()) / 1_000_000;
                if (wait > 0) try { Thread.sleep(wait); }
                catch (InterruptedException e) { Thread.currentThread().interrupt(); }
                if (Screen.skipPressed()) return;
            }
        }

        /** Starts fast and settles gently (0..1). */
        static double ease(double p) {
            p = Math.max(0, Math.min(1, p));
            return 1 - Math.pow(1 - p, 3);
        }

        /** Types out dialogue over a backdrop, then waits for Enter. */
        static void talk(String title, Painter backdrop, String... text) {
            int total = 0;
            for (String s : text) total += s.length();
            final int length = total;
            Painter p = (c, t) -> {
                backdrop.paint(c, t);
                c.put(2, 15, "+" + Screen.rep("-", 70) + "+", C.WHITE);
                for (int i = 16; i < 21; i++) { c.put(2, i, "|", C.WHITE); c.put(73, i, "|", C.WHITE); }
                c.put(2, 21, "+" + Screen.rep("-", 70) + "+", C.WHITE);
                int left = t * 2;
                for (int i = 0; i < text.length && left > 0; i++) {
                    c.put(5, 16 + i, text[i].substring(0, Math.min(left, text[i].length())), C.YELLOW);
                    left -= text[i].length();
                }
            };
            play(title, length / 2 + 4, p);
            Canvas last = new Canvas();
            p.paint(last, length);
            Screen.draw(title, last.lines());
            Screen.pause();
        }

        // ---------- reusable pieces ----------

        private static void stars(Canvas c, int t) {
            for (int i = 0; i < 28; i++) {
                int x = (i * 37 + 5) % Canvas.W, y = (i * 5) % 7;
                c.put(x, y, (t / 4 + i) % 7 == 0 ? "*" : ".", C.WHITE);
            }
        }

        private static void shop(Canvas c, boolean lit, int t) {
            String sign = lit && (t / 6) % 2 == 0 ? C.PINK : C.CYAN;
            c.sprite(44, 4, C.BROWN,
                "      __________________      ",
                "     /                  \\     ",
                "    /____________________\\    ",
                "    |                    |    ",
                "    |  ____        ____  |    ",
                "    | |    |      |    | |    ",
                "    | |____|      |____| |    ",
                "    |        ____        |    ",
                "    |       |    |       |    ",
                "    |_______|___o|_______|    ");
            c.put(52, 6, "BOBA SHOP", lit ? sign : C.DIM);
            if (lit) {
                c.put(51, 9, "::::", C.YELLOW);
                c.put(63, 9, "::::", C.YELLOW);
            }
            c.put(0, 14, Screen.rep("=", Canvas.W), C.WHITE);
        }

        private static void walker(Canvas c, int x, int y, int t, String face, String hat, String color) {
            boolean step = (t / 3) % 2 == 0;
            c.sprite(x, y, color,
                "  " + hat, " " + face, step ? "  /|_|\\" : "  \\|_|/", "   |_|", step ? "   / \\" : "    ||");
        }

        private static void landlord(Canvas c, int x, int t) {
            walker(c, x, 9, x > 24 ? t : 0, "(>_>)", "_|=|_", C.RED);
        }

        // ---------- title ----------

    }

    static final Random R = new Random();
    static int hp = 100, maxHp = 100, sanity = 100, code, charm, love, clock = 45, coins = 5, picks, nextScene = 5, act, puzzle;
    static boolean focused;
    static final Map<String, Integer> talks = new HashMap<>();
    static String name = "Dev", at = "CUBICLE";
    static final Set<String> inv = new LinkedHashSet<>(), done = new HashSet<>();
    static End end;

    static boolean once(String key) { return done.add(key); }
    static void change(int h, int s) { hp = Math.min(maxHp, hp + h); sanity = Math.min(100, sanity + s); }

    static void face(Canvas c, int x, int y, String f, String col) { c.sprite(x, y, col, f, " /|\\", " / \\"); }
    static void hero(Canvas c, int x, int t) { face(c, x, 10, sanity < 30 ? "(@_@)" : t % 40 < 3 ? "(-_-)" : "(o_o)", C.CYAN); }
    static void entity(Canvas c, int x, int y, int t) {
        String eye = love >= 10 ? "^  ^" : "O  O";
        c.sprite(x, y + (t / 6) % 2, love >= 10 ? C.PINK : C.PURPLE,
            t % 8 < 4 ? " .:#%#:. " : " :#.%.#: ", "%# " + eye + " #%", "#%  ~~  %#", t % 8 < 4 ? " ':#%#:' " : " .%:#:%. ");
    }

    /** One animated backdrop per place. */
    static Painter scene(String where) {
        return (c, t) -> {
            switch (where) {
                case "CUBICLE":
                    c.sprite(30, 4, C.WHITE, " _______________ ", "|               |", "|               |", "|               |", "|_______________|", "      _|_|_      ");
                    for (int i = 0; i < 3; i++) c.put(32, 5 + i, "if(x){ err(); }".substring(0, Math.max(0, Math.min(15, t - i * 8))), C.RED);
                    c.sprite(52, 8 + (t / 8) % 2, C.DIM, " ( (", "  ) )"); c.sprite(52, 10, C.BROWN, "|___|]");
                    break;
                case "HALLWAY":
                    for (int i = 0; i < 6; i++) {
                        int x = i * 14 + 2;
                        c.sprite(x, 5, C.BLUE, " ____ ", "|    |", "|   o|", "|    |", "|____|");
                        c.put(x + 2, 1, (t + i * 7) % 29 < 4 ? "  " : "==", C.YELLOW);
                    }
                    break;
                case "BREAK":
                    c.sprite(8, 4, C.RED, " ________ ", "|[] [] []|", "|[] [] []|", "|  PUSH  |", "|  ____  |", "|________|");
                    face(c, 60, 10 + (t / 2) % 2 / 1, "(>_<)", C.GREEN);
                    c.sprite(48, 9 - (t / 6) % 3, C.DIM, "~ ~"); c.sprite(47, 11, C.BROWN, "\\___/", " |_| ");
                    break;
                case "SERVERS":
                    for (int i = 0; i < 7; i++) for (int y = 2; y < 13; y++)
                        c.put(i * 11 + 2, y, (t / 3 + i * y) % 7 == 0 ? "[* -]" : "[- -]", (t / 4 + i + y) % 5 == 0 ? C.GREEN : C.BLUE);
                    break;
                case "BASEMENT":
                    for (int i = 0; i < 9; i++) {
                        int len = 3 + (i * 5) % 7, x = i * 9 + 3;
                        for (int y = 0; y < len; y++) c.put(x + (int) Math.round(Math.sin((t + y * 4 + i) / 6.0)), y, "|", C.YELLOW);
                        c.put(x - 1, len, "/oo\\", C.RED);
                    }
                    break;
                case "CEO":
                    for (int x = 0; x < 76; x += 3) c.put(x, 7 - (t / 3 + x) % 4, "^", (t + x) % 2 == 0 ? C.RED : C.YELLOW);
                    c.put(0, 8, Screen.rep("#", 76), C.DIM); entity(c, 52, 9, t);
                    break;
                case "ROOF":
                    for (int i = 0; i < 40; i++) c.put((i * 29) % 76, (i * 7) % 9, (t / 5 + i) % 6 == 0 ? "*" : ".", C.WHITE);
                    c.sprite(58, 2, C.YELLOW, " _ ", "( (", " ~ ");
                    for (int i = 0; i < 8; i++) c.sprite(i * 10, 9 + i % 3, C.BLUE, " ___ ", "|# #|", "|# #|", "|# #|");
                    break;
                case "QA":
                    for (int i = 0; i < 8; i++) c.put((i * 17 + t / 2) % 72, 2 + (i * 3) % 7 + (t / 4 + i) % 2, "}{:>", C.GREEN);
                    face(c, 58, 10, "(9_9)", C.PINK);
                    break;
                case "VOID":
                    for (int i = 0; i < 60; i++) {
                        double a = i * 2.4 + t / 25.0, d = (i + t / 3.0) % 36;
                        c.put(38 + (int) (Math.cos(a) * d), 7 + (int) (Math.sin(a) * d / 4), i % 3 == 0 ? "1" : "0", i % 2 == 0 ? C.PURPLE : C.CYAN);
                    }
                    break;
                case "DATE":
                    for (int i = 0; i < 10; i++) c.put((i * 8 + t / 9) % 74, 13 - (t / 4 + i * 5) % 13, "<3", C.PINK);
                    c.sprite(33, 9, C.YELLOW, t % 6 < 3 ? "  )  " : "  (  ", "  |  ", "_____", " | | ");
                    entity(c, 48, 9, t);
                    break;
                default: entity(c, 33, 4, t);
            }
            c.put(0, 14, Screen.rep("=", 76), C.DIM);
            hero(c, (int) (20 * Art.ease(t / 30.0)), t);
            if (sanity < 30) for (int i = 0; i < 25; i++) c.put(R.nextInt(75), R.nextInt(14), "#$%^&?".substring(i % 6, i % 6 + 1), C.RED);
        };
    }

    static int menu(String title, String where, String story, String... opts) {
        return ask(title, scene(where), story, opts);
    }

    static int ask(String title, Painter s, String story, String... opts) {
        Art.play(title, 40, s);
        Canvas c = new Canvas();
        s.paint(c, 40);
        c.center(15, story, C.WHITE);
        for (int i = 0; i < opts.length; i++) c.put(i < 4 ? 3 : 40, 17 + i % 4, "[" + (i + 1) + "] " + opts[i], C.YELLOW);
        c.put(0, 21, "HP " + hp + "  SANITY " + sanity + "  COINS " + coins + "  DEPLOY IN " + clock + "  " + (inv.isEmpty() ? "" : inv), C.GREEN);
        picks++;
        return Screen.choose(title, c.lines(), 1, opts.length);
    }

    static void say(String where, String... lines) { Art.talk(where, (c, t) -> scene(where).paint(c, t + 40), lines); }

    static String bar(int v, int max) {
        int n = Math.max(0, Math.min(20, v * 20 / max));
        return "[" + Screen.rep("#", n) + Screen.rep("-", 20 - n) + "]";
    }

    static Painter portrait(String mood, String col) {
        return (c, t) -> {
            String mouth = t < 35 && t % 6 < 3 ? "o" : "_";
            c.sprite(31, 3 + (t / 12) % 2, col, "   _______   ", "  /       \\  ", " |  " + mood + "  | ", " |    " + mouth + "    | ", "  \\_______/  ", "   __| |__   ", "  /       \\  ");
            for (int i = 0; i < 16; i++) c.put((i * 19 + t / 4) % 76, (i * 5) % 13 < 3 ? (i * 5) % 13 : 12 + i % 2, ".", C.DIM);
            c.put(0, 14, Screen.rep("=", 76), col);
        };
    }

    // line, three replies, best reply, good answer, poor answer
    static final String[][] PIP = {
        {"Do you think anyone noticed I was gone?", "Probably not.", "I noticed.", "Focus on the build.", "2", "Pip stops shivering.", "Pip turns to the wall."},
        {"I broke production once. That is why I hide.", "Everyone has. Me twice.", "That was you?!", "Yikes.", "1", "Pip laughs for the first time.", "Pip apologizes six times."},
        {"If we get out, what will you do first?", "Check email.", "Sleep a week.", "Eat breakfast with you.", "3", "Pip: Deal. You are buying.", "Pip nods politely."}};
    static final String[][] TESS = {
        {"Why are you here? Nobody visits QA.", "To hear what you found.", "I got lost.", "Just sign the build.", "1", "Tess slides you a chair.", "Tess puts her headphones on."},
        {"I filed this exact bug in March. They closed it.", "Should have pushed harder.", "You were right.", "March was busy.", "2", "Tess is quiet. 'Thank you.'", "Tess: Unbelievable."},
        {"Ship broken, or ship late?", "Broken. Patch later.", "Never ship.", "Late, with the truth.", "3", "Tess: Then I am on your team.", "Tess marks you WONTFIX."}};
    static final String[][] NULLY = {
        {"DO YOU FEAR ME?", "A little. Still here.", "No. You are a bug.", "Please do not eat me.", "1", "HONESTY. NEW INPUT.", "IT DIMS, THEN GROWLS."},
        {"THEY DELETED MY BRANCH. WAS I BAD CODE?", "Probably.", "You were unfinished.", "Git happens.", "2", "UNFINISHED... NOT WRONG.", "THE LIGHTS SHATTER."},
        {"IF I LET YOU LEAVE, WILL YOU RETURN?", "Sure, whatever.", "Never.", "Monday. I will bring coffee.", "3", "IT SAVES THE DATE.", "IT DOES NOT BELIEVE YOU."}};

    static void chat(String who, String[][] lines, String col) {
        int i = talks.getOrDefault(who, 0);
        if (i >= lines.length) { say(at, who + " smiles. You have said what needed saying."); return; }
        String[] d = lines[i];
        int n = ask(who + "  (talk " + (i + 1) + "/3)", portrait(love >= 10 ? "^   ^" : "o   o", col), d[0], d[1], d[2], d[3]);
        boolean good = n == Integer.parseInt(d[4]);
        if (good) {
            talks.put(who, i + 1);
            change(0, 8);
            if (who.equals("Entity")) love += 8;
            if (i == 1) { if (who.equals("Pip")) done.add("friend"); if (who.equals("Tess")) done.add("tess"); }
        } else change(0, -8);
        Art.talk(who, (c, t) -> portrait(good ? "^   ^" : "-   -", col).paint(c, t), d[good ? 5 : 6]);
    }

    static final String[][] BUGS = {
        {"for (i = 0; i <= a.length; i++) a[i] = 0;", "<= should be <", "i++ should be i--", "a[i] should be a", "1"},
        {"if (name == \"admin\") grant();", "Add a semicolon", "Use equals()", "Rename grant", "2"},
        {"int avg = (a + b) / 2;  // huge a and b", "Divide by 3", "Use a String", "The sum can overflow", "3"},
        {"while (x > 0) { total += x; }", "x never changes", "total is too big", "Use x < 0", "1"},
        {"int half = 1 / 2;  // wants 0.5", "Use 2 / 1", "Integer division", "Missing return", "2"},
        {"String s = null; s.length();", "length is a field", "s is too short", "Null pointer", "3"}};

    static void bugHunt() {
        String[] q = BUGS[puzzle++ % BUGS.length];
        long start = System.currentTimeMillis();
        int n = ask("BUG HUNT (12 seconds for bonus)", (c, t) -> {
            c.center(5, q[0], C.GREEN);
            c.put((int) (66 * Art.ease(t / 40.0)), 8 + (t / 3) % 2, t % 6 < 3 ? "/\\(oo)/\\" : "\\/(oo)\\/", C.RED);
            c.put(0, 14, Screen.rep("=", 76), C.DIM);
        }, "Which fix is right?", q[1], q[2], q[3]);
        if (n == Integer.parseInt(q[4])) {
            boolean fast = System.currentTimeMillis() - start < 13500;
            coins += fast ? 8 : 5; code += 2;
            burst("SQUASHED!", fast ? "+8 coins (speed bonus), +2 skill" : "+5 coins, +2 skill", C.GREEN);
        } else { change(-8, -5); burst("IT BIT YOU", "-8 HP, -5 sanity", C.RED); }
    }

    static void burst(String big, String small, String col) {
        Particles p = new Particles("*+#o", 0.06);
        Art.play(big, 60, (c, t) -> {
            if (t == 2 || t == 20) p.burst(20 + R.nextInt(36), 6, 60);
            p.step(c);
            c.center(8 - (int) (2 * Art.ease(t / 20.0)), big, col);
        });
        say(at, big, small);
    }

    /** Animated D20 skill check. */
    static boolean roll(String what, int bonus, int need) {
        int die = 1 + R.nextInt(20);
        boolean win = die + bonus >= need;
        Art.play(what, 70, (c, t) -> {
            int v = t < 45 ? 1 + R.nextInt(20) : die;
            int x = 34 + (t < 45 ? (int) (20 * Math.sin(t / 4.0) * (1 - t / 45.0)) : 0);
            c.sprite(x, 4, t < 45 ? C.WHITE : win ? C.GREEN : C.RED, "  /\\  ", " /  \\ ", "/ " + (v < 10 ? " " + v : "" + v) + " \\", "\\    /", " \\__/ ");
            c.center(11, "d20 + " + bonus + "  vs  " + need, C.YELLOW);
            if (t >= 48) c.center(13, win ? "SUCCESS" : "FAILED", win ? C.GREEN : C.RED);
        });
        say(at, what + ": " + die + " + " + bonus + (win ? " = success!" : " = not enough."));
        return win;
    }

    static void shop() {
        int n = ask("VENDING MACHINE", scene("BREAK"), "The keypad glows. It accepts coins and regret.",
            "Red Bull (6c)", "Donut (4c)", "Keyboard (15c)", "Back");
        if (n == 4) return;
        int cost = new int[] {6, 4, 15}[n - 1];
        String item = new String[] {"Red Bull", "Donut", "Keyboard"}[n - 1];
        if (coins < cost || inv.contains(item)) say(at, coins < cost ? "Not enough coins. Try the bug hunt." : "You already carry one.");
        else { coins -= cost; inv.add(item); say(at, "Clunk. You got: " + item); }
    }

    /** A cutscene with its own choice, after about every five choices. */
    static void interlude() {
        int k = act++ % 6;
        String[] title = {"BLACKOUT", "400 NEW MESSAGES", "THE VIDEO CALL", "MICRO-SLEEP", "THE COFFEE FLOOD", "FIRST LIGHT"};
        Painter p = (c, t) -> {
            switch (k) {
                case 0: if (t < 30 && t % 8 < 4) c.center(6, "* FLICKER *", C.YELLOW);
                    else for (int i = 0; i < 6; i++) c.put(8 + i * 12, 4 + i % 3 * 3, t % 30 < 27 ? "o o" : "- -", C.RED); break;
                case 1: for (int i = 0; i < 14; i++) c.put((i * 23) % 60, (t / 2 + i * 3) % 13, i % 2 == 0 ? "[@boss: status??]" : "[URGENT ping]", i % 2 == 0 ? C.RED : C.YELLOW); break;
                case 2: c.sprite(24, 1 + (int) (3 * Art.ease(t / 30.0)), C.WHITE, " ________________________ ", "|  REC o               |", "|        ( $_$ )         |", "|         /|#|\\          |", "|________________________|"); break;
                case 3: for (int i = 0; i < 6; i++) c.sprite((i * 15 + t / 2) % 70, 3 + (int) (3 * Math.sin((t + i * 9) / 10.0)) + 2, C.WHITE, " __ ", "(oo)~", " \"\" ");
                    c.put(34, 1 + (t / 8) % 3, "z Z z", C.CYAN); break;
                case 4: for (int x = 0; x < 76; x++) { int top = 13 - (int) (8 * Art.ease(t / 90.0) + Math.sin((x + t) / 4.0));
                        for (int y = top; y < 14; y++) c.put(x, y, y == top ? "~" : ":", C.BROWN); }
                    c.put(30 + (t / 5) % 3, 12 - (int) (8 * Art.ease(t / 90.0)), "\\_[you]_/", C.WHITE); break;
                default: int up = (int) (8 * Art.ease(t / 80.0));
                    c.sprite(32, 12 - up, C.YELLOW, "  \\  |  /  ", " --  O  -- ");
                    for (int i = 0; i < 9; i++) c.sprite(i * 9, 11, C.BLUE, " ___ ", "|# #|", "|# #|");
            }
            c.put(0, 14, Screen.rep("=", 76), C.DIM);
        };
        String[][] d = {
            {"Every screen dies. Something breathes nearby.", "Who is there?", "Light your phone", "Whisper a joke", "Stay very still"},
            {"Your boss wants a status update. Now.", "STATUS??", "Tell the truth", "Say 'almost done'", "Mute everyone"},
            {"Boss: Skip the tests. We ship at dawn.", "Your move.", "Refuse", "Agree", "Fake a bad signal"},
            {"You dream of a farm with no computers.", "Stay a while?", "Rest here", "Wake up and work", "Count the sheep"},
            {"The coffee machine has achieved sentience.", "It is rising fast.", "Drink your way out", "Unplug it", "Surf on a keyboard"},
            {"The sky is turning pink over the city.", "How do you feel?", "Hopeful", "Angry", "Tired"}};
        Art.play(title[k], 90, p);
        Art.talk(title[k], p, d[k][0], d[k][1]);
        int n = ask(title[k], p, d[k][0], d[k][2], d[k][3], d[k][4]);
        String out;
        if (n == 1) { change(0, 12); charm += 2; out = "It steadies you. +12 sanity, +2 charm."; }
        else if (n == 2) { code += 4; change(-6, -4); out = "You push through. +4 skill, but it costs you."; }
        else { coins += 6; change(5, 0); out = "Odd choice. It works. +6 coins, +5 HP."; }
        Art.talk(title[k], p, out);
        picks = 0;
    }

    static boolean fight(String foe, int max, int dmg) {
        int foeHp = max;
        String log = "A wild " + foe + " appears!";
        while (hp > 0 && foeHp > 0) {
            final int fh = foeHp; final String msg = log;
            Painter p = (c, t) -> {
                c.put(3, 1, name + " " + bar(hp, maxHp) + " " + hp, C.GREEN);
                c.put(3, 2, foe + " " + bar(fh, max) + " " + fh, C.RED);
                entity(c, 54, 8, t); hero(c, 12, t);
                c.center(5, msg, C.YELLOW);
            };
            Canvas c = new Canvas();
            p.paint(c, 0);
            c.put(3, 16, "[1] Syntax Smash (skill)     [2] DDoS (50% for 50)", C.WHITE);
            c.put(3, 18, "[3] Red Bull (+30 HP)        [4] Rubber Duck (+sanity, small hit)", C.WHITE);
            c.put(3, 20, "[5] Refactor (next hit x2)   [6] Git revert (run, d20)", C.WHITE);
            int m = Screen.choose("COMBAT: " + foe, c.lines(), 1, 6), hit = 0;
            picks++;
            if (m == 6 && roll("ESCAPE", code / 5, 12)) return false;
            if (m == 1) hit = R.nextInt(10) + code + (inv.contains("Keyboard") ? 10 : 0);
            if (m == 2) hit = R.nextBoolean() ? 50 : 0;
            if (m == 3 && inv.remove("Red Bull")) change(30, 0);
            if (m == 4) { hit = 5; change(0, 8); }
            if (hit > 0 && focused) { hit *= 2; focused = false; }
            if (m == 5) focused = true;
            final int h = hit;
            Particles boom = new Particles("*#@+01", 0.07);
            Art.play("COMBAT: " + foe, 45, (cv, t) -> {
                p.paint(cv, t);
                if (h > 30 && t > 15 && t < 28) cv.put(t % 2 == 0 ? 2 : 70, 6, "!!BOOM!!", C.YELLOW);
                if (h > 0 && t < 15) cv.put(18 + (int) (36 * Art.ease(t / 15.0)), 10, "==>>", C.CYAN);
                if (h > 0 && t == 15) boom.burst(58, 10, 30 + h);
                boom.step(cv);
                if (t > 15) cv.center(7, h > 0 ? "-" + h + " !!" : "no damage", C.PINK);
            });
            foeHp -= hit;
            log = m == 5 ? "You refactor. Next hit doubles." : hit > 0 ? "You dealt " + hit + "." : "Nothing landed.";
            if (foeHp > 0) { hp -= dmg; log += " " + foe + " hits you for " + dmg + "."; }
        }
        if (hp <= 0) { end = End.DEATH; return false; }
        code += 5;
        say("VOID", "TARGET TERMINATED. " + foe + " is gone.", "+5 coding skill.");
        return true;
    }

    static void step() {
        int n;
        switch (at) {
            case "CUBICLE":
                n = menu("YOUR CUBICLE", at, "Red errors bleed down your screen. Something is deploying at dawn.",
                    "Fix the code", "Loot the desk", "Dark hallway", "Sleep (give up)");
                if (n == 1) { if (once("fix")) { code += 5; change(0, -5); say(at, "It was calling summon_demon() recursively.", "You add a semicolon. +5 skill."); } else say(at, "It compiles. That is somehow worse."); }
                if (n == 2) { if (once("desk")) { inv.add("Badge"); inv.add("Donut"); say(at, "You take your ID Badge and a stale Donut."); } else say(at, "Only sticky notes that say HELP."); }
                if (n == 3) at = "HALLWAY";
                if (n == 4) end = End.QUIET;
                break;
            case "HALLWAY":
                if (R.nextInt(10) > 5 && once("meet")) {
                    n = menu("!!! WARNING !!!", "ENTITY", "The Null Entity manifests, a vortex of broken pixels.", "Run!", "Throw coffee", "Say 'Hello World'");
                    if (n == 1) say("ENTITY", "You barely escape.");
                    if (n == 2) { change(-20, -5); say("ENTITY", "It is furious. -20 HP."); }
                    if (n == 3) { charm += 5; love += 5; say("ENTITY", "It pauses. Nobody has greeted it in years."); }
                    break;
                }
                n = menu("THE DARK HALLWAY", at, "The floor texture flickers. Doors everywhere.",
                    "Server farm", "Break room", "CEO office", "Legacy basement", "Cubicle", "QA lab", "Rooftop", "Bug hunt");
                if (n == 8) bugHunt();
                else if (n == 1 && !inv.contains("Badge")) say(at, "ACCESS DENIED. You need your ID Badge.");
                else at = new String[] { "SERVERS", "BREAK", "CEO", "BASEMENT", "CUBICLE", "QA", "ROOF" }[n - 1];
                break;
            case "BREAK":
                n = menu("THE BREAK ROOM", at, "An intern shivers beside a pot of black sludge.",
                    "Drink sludge", "Smash vending machine", "Talk to intern", "Leave", "Give intern the Donut", "Chat with Pip", "Vending shop");
                if (n == 1) { change(-10, 20); say(at, "Tastes like motor oil and deadlines."); }
                if (n == 2) { inv.add("Red Bull"); if (once("vend")) code += 10; change(-5, 0); say(at, "CRASH! One Red Bull. Glass in your knuckles."); }
                if (n == 3) { inv.add("Root USB"); say(at, "Intern: I tried to exit vim. I have been here 40 years.", "Take the root key. Please, do not forget me."); }
                if (n == 6) chat("Pip", PIP, C.GREEN);
                if (n == 7) shop();
                if (n == 4) at = "HALLWAY";
                if (n == 5) { if (inv.remove("Donut")) { once("friend"); change(0, 15); say(at, "Intern: Nobody ever shares. My name is Pip.", "I am coming with you."); } else say(at, "You have no Donut to give."); }
                break;
            case "QA":
                n = menu("THE QA LAB", at, "Tess, the last tester, is buried under 4,000 bug tickets.", "Help triage", "Mock her tickets", "Squash the queen bug", "Leave", "Chat with Tess");
                if (n == 5) chat("Tess", TESS, C.PINK);
                if (n == 1) { if (once("tess")) { change(0, -10); say(at, "Six hours. Tess cries: someone finally read them.", "Tess: When you ship, I will sign off."); } else say(at, "Tess is napping at last."); }
                if (n == 2) { change(0, -15); done.remove("tess"); say(at, "Tess: Works on my machine, huh? Get out."); }
                if (n == 3 && fight("Heisenbug", 60, 8)) inv.add("Red Bull");
                if (n == 4) at = "HALLWAY";
                break;
            case "ROOF":
                n = menu("THE ROOFTOP", at, "Real stars. For a minute, nothing is on fire.", "Breathe", "Call home", "Organize a union", "Go back", "Climb the antenna");
                if (n == 5) { if (roll("CLIMB", code / 5, 13)) { if (once("antenna")) coins += 12; change(0, 15); say(at, "Signal! The view is worth it."); } else change(-15, 0); }
                if (n == 1) { change(10, 15); say(at, "You breathe until your hands stop shaking."); }
                if (n == 2) { if (once("call")) { change(0, 30); say(at, "Mom: Have you eaten? Come home soon, ha?", "You promise. You mean it."); } else say(at, "Straight to voicemail. You listen twice."); }
                if (n == 3) { if (done.contains("friend") && done.contains("tess")) end = End.UNION; else say(at, "A union needs more than one person.", "Make some friends downstairs first."); }
                if (n == 4) at = "HALLWAY";
                break;
            case "SERVERS":
                n = menu("THE SERVER FARM", at, "Freezing. In the center hums the MAINFRAME.", "Hack mainframe", "Destroy servers", "Search parts", "Leave");
                if (n == 1) {
                    if (!inv.contains("Root USB")) { fight("Security Bot", 30, 5); break; }
                    int k = menu("ROOT ACCESS", at, "Two commands blink. A third needs friends.", "escape.exe", "sudo rm -rf /", "Send Pip home, stay behind", "Ship it together", "Not yet");
                    if (k == 1) end = End.ESCAPE;
                    if (k == 2) end = End.DESTRUCTOR;
                    if (k == 3) { if (done.contains("friend")) end = End.SACRIFICE; else say(at, "You know nobody to send."); }
                    if (k == 4) { if (done.contains("friend") && done.contains("tess") && love >= 10) end = End.TOGETHER; else say(at, "You need Pip, Tess and the Entity on your side."); }
                }
                if (n == 2) end = End.HARDWARE;
                if (n == 3) { inv.add("Keyboard"); say(at, "A Mechanical Keyboard. +10 combat damage. Clack."); }
                if (n == 4) at = "HALLWAY";
                break;
            case "BASEMENT":
                n = menu("LEGACY CODE BASEMENT", at, "COBOL dust. Spaghetti spiders drop from the ceiling.", "Dive into the code", "Run screaming", "Sneak past the spiders");
                if (n == 1) { if (fight("Memory Leak", 60, 10)) { say(at, "Behind the leak: a hidden passage."); at = "VOID"; } }
                else if (n == 2) at = "HALLWAY";
                else if (roll("SNEAK", charm / 4, 12)) at = "VOID";
                else change(-12, -6);
                break;
            case "CEO":
                n = menu("CEO'S OFFICE", at, love >= 10 ? "The Entity blushes in binary." : "The Entity screeches in your boss's chair.",
                    "Attack", "Flirt", "Ask for a raise", "Run", "Ask why it is here", "Sit and talk");
                if (n == 6) chat("Entity", NULLY, C.PURPLE);
                if (n == 1 && fight("Null Entity", 200, 20)) end = End.SENIOR;
                if (n == 2) {
                    if (charm > 5 || inv.remove("Donut")) { love += 10; say(at, "Entity: println(\"I... LIKE... YOU\");"); at = "DATE"; }
                    else { change(-20, 0); say(at, "You stutter. It swats you. -20 HP."); }
                }
                if (n == 3) { sanity = 0; say(at, "It laughs for eleven minutes."); }
                if (n == 4) at = "HALLWAY";
                if (n == 5) { if (once("why")) { love += 10; say(at, "Entity: I WAS A FEATURE. THEY CUT ME.", "NOBODY EVEN CLOSED MY TICKET."); } else say(at, "It is still thinking about that."); }
                break;
            case "DATE":
                n = menu("DINNER AT THE END OF THE UNIVERSE", at, "'WHAT IS YOUR DESIRED RETURN TYPE?'",
                    "Void. I want nothing but you.", "Integer. You're my one.", "String. Hear my tale.");
                love += n == 1 ? 20 : n == 2 ? 10 : 5;
                if (love >= 30) end = End.ROMANCE;
                else { say(at, "Nice dinner. It has commitment issues."); at = "CEO"; }
                break;
            default:
                n = menu("THE VOID", "VOID", "Only raw bytecode, and a Developer Console.", "Rewrite reality", "Jump into the abyss", "Climb back");
                if (n == 1) end = End.GODMODE;
                if (n == 2) end = End.OVERFLOW;
                if (n == 3) at = "HALLWAY";
        }
    }

    enum End {
        QUIET("QUIET QUITTING", "You sleep under the desk.", "You are now a comment in the code.", C.DIM, 0),
        ESCAPE("HELLO WORLD", "You wake in your own bed.", "Why is there binary on your arm?", C.CYAN, 1),
        DESTRUCTOR("DESTRUCTOR", "The universe crashes.", "You won, but at what cost?", C.RED, 2),
        HARDWARE("HARDWARE ISSUE", "The simulation freezes.", "One frame. Forever.", C.BLUE, 3),
        SENIOR("THE SENIOR DEVELOPER", "You take the CEO chair.", "You are the monster now. Get back to work.", C.PURPLE, 2),
        ROMANCE("MERGED BRANCHES", "You marry the Null Entity.", "Your children are beautiful little glitches.", C.PINK, 4),
        GODMODE("GOD MODE", "Horror is now a farming game.", "Enjoy your corn.", C.GREEN, 5),
        OVERFLOW("STACK OVERFLOW", "You fall forever.", "Recursion without a base case.", C.PURPLE, 6),
        DEATH("RUNTIME ERROR", "Your HP hit zero.", "Garbage collection claims you.", C.RED, 0),
        BSOD("BLUE SCREEN", "Your mind broke.", "All you hear is static.", C.BLUE, 3),
        FRIDAY("FRIDAY DEPLOY", "Dawn. It ships untested.", "Every screen on Earth turns red.", C.RED, 2),
        SACRIFICE("THE LAST COMMIT", "Pip walks out into the sunrise.", "You stay, so someone could leave.", C.YELLOW, 1),
        UNION("WE LOG OFF AT FIVE", "Pip, Tess and you hold the line.", "The deploy waits for Monday.", C.GREEN, 4),
        TOGETHER("SHIP IT TOGETHER", "Green build. No one left behind.", "The Entity gets its feature. Everyone goes home.", C.YELLOW, 4);

        final String title, one, two, color; final int style;
        End(String title, String one, String two, String color, int style) {
            this.title = title; this.one = one; this.two = two; this.color = color; this.style = style;
        }
    }

    static void finale(End e) {
        Particles p = new Particles("*+o<3", 0.05);
        Painter s = (c, t) -> {
            switch (e.style) {
                case 0: for (int i = 0; i < 40; i++) c.put((i * 23) % 76, (i + t / 5) % 13, ".", C.DIM);
                    face(c, 35, 10, t < 70 ? "(u_u)" : "(x_x)", e.color); break;
                case 1: int up = (int) (8 * Art.ease(t / 100.0));
                    c.sprite(33, 11 - up, C.YELLOW, "  \\ | /  ", " -- O -- ", "  / | \\  ");
                    face(c, (int) (60 * Art.ease(t / 130.0)), 10, "(;u;)", C.CYAN); break;
                case 2: if (t % 10 == 0 && t < 120) p.burst(8 + R.nextInt(60), 3 + R.nextInt(8), 50);
                    for (int x = 0; x < 76; x++) for (int y = 0; y < 1 + (x * 7 + t / 3) % 5; y++) c.put(x, 13 - y, y > 2 ? "'" : "^", y > 2 ? C.YELLOW : C.RED); break;
                case 3: for (int y = 0; y < 14; y++) c.put(0, y, Screen.rep(R.nextInt(6) == 0 ? "#" : " ", 76), C.BLUE);
                    c.center(6, ":(   FATAL_EXCEPTION", C.WHITE); break;
                case 4: if (t % 8 == 0 && t < 130) p.burst(6 + R.nextInt(64), 2 + R.nextInt(6), 55);
                    for (int i = 0; i < 7; i++) face(c, i * 11 + 2, 11 - (t / 4 + i) % 2, "\\(^o^)/", i % 2 == 0 ? C.GREEN : C.PINK); break;
                case 5: for (int x = 1; x < 74; x += 5) { int g = (int) (6 * Art.ease((t - x) / 60.0));
                        for (int y = 0; y < g; y++) c.put(x, 13 - y, y == g - 1 ? "\\|/" : " | ", y == g - 1 ? C.YELLOW : C.GREEN); } break;
                default: for (int i = 0; i < 12; i++) c.put(36 - i % 3, (t / 2 + i * 3) % 14, "f(f())", i % 2 == 0 ? C.PURPLE : C.CYAN);
                    face(c, 34, (t / 3) % 12, "(O_O)", C.WHITE);
            }
            p.step(c);
            c.put(0, 14, Screen.rep("=", 76), C.WHITE);
            c.center(16, e.one.substring(0, Math.max(0, Math.min(e.one.length(), t - 30))), C.WHITE);
            c.center(18, e.two.substring(0, Math.max(0, Math.min(e.two.length(), t - 75))), C.WHITE);
            if (t > 130) c.center(20, "ENDING " + (e.ordinal() + 1) + "/14: " + e.title, e.color);
        };
        Art.play(e.title, 160, s);
        Canvas c = new Canvas();
        s.paint(c, 161);
        Screen.draw(e.title, c.lines());
        Screen.pause();
    }

    public static void main(String[] args) {
        Screen.enableAnsi();
        for (String a : args) if (a.equals("--plain")) Screen.color = false;
        Particles p = new Particles("01{};", 0.04);
        Art.play("Press Enter to init();", 110, (c, t) -> {
            for (int i = 0; i < 45; i++) c.put((i * 37) % 76, (i * 5 + t / (1 + i % 3)) % 21, i % 2 == 0 ? "1" : "0", C.GREEN);
            int x = (int) (21 * Art.ease(t / 40.0));
            c.put(x, 8, " S T A C K    T R A C E ", C.YELLOW);
            c.put(46 - x, 10, " O D Y S S E Y ", C.PINK);
            if (t == 42 || t == 70) p.burst(38, 9, 80);
            p.step(c);
        });
        name = Screen.ask("Username").trim();
        if (name.isEmpty()) name = "Dev";
        if (name.length() > 12) name = name.substring(0, 12);
        int k = menu("CHOOSE YOUR CLASS", "CUBICLE", "Who were you before tonight?", "Backend (skill)", "Frontend (charm, 80 HP)", "Full Stack");
        code = k == 1 ? 20 : k == 2 ? 5 : 10;
        charm = k == 1 ? 1 : k == 2 ? 20 : 10;
        if (k == 2) hp = maxHp = 80;
        say("CUBICLE", "11 PM. Friday. The boss pushed the deploy to dawn.", "The build is haunted, and the doors are locked.", "Get out, " + name + ". Or fix it. You have 45 moves.");
        while (end == null) {
            step();
            clock--;
            if (end == null && hp > 0 && sanity > 0 && clock > 0 && picks >= nextScene) interlude();
            if (end == null && hp <= 0) end = End.DEATH;
            if (end == null && sanity <= 0) end = End.BSOD;
            if (end == null && clock <= 0) end = End.FRIDAY;
        }
        finale(end);
        Screen.page("GAME OVER", "Ending: " + end.title, "Thanks for playing, " + name + ".");
    }
}
