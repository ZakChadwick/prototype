import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GraphicsEnvironment;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.awt.font.FontRenderContext;
import java.awt.font.TextAttribute;
import java.awt.geom.Arc2D;
import java.awt.geom.Area;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import javax.imageio.ImageIO;
import javax.swing.AbstractAction;
import javax.swing.InputMap;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;

/**
 * Belfast Greenopoly - static screen-layout prototype for report section 3.3
 * ("Draft Layout of the Game").
 *
 * Throwaway code: no game logic. Every screen state is hard-coded sample data and
 * every button does nothing. Its only job is to render clean, annotated screenshots.
 *
 *   javac GreenopolyLayout.java && java GreenopolyLayout
 *
 * Keys:  1-9 = switch screen state   A = toggle callouts + legend
 *        S   = save the current state  E = export all 9 states (annotated + clean)
 * Optional: "java GreenopolyLayout --export" writes all 18 PNGs without opening a window.
 *
 * The source is plain ASCII (symbols such as the pound sign are unicode escapes)
 * so it compiles the same on any platform encoding.
 */
public class GreenopolyLayout {

    // ------------------------------------------------------------------ window + output
    static final int W = 1280, H = 800;
    static final String OUT_DIR = "layout_screens";

    // ------------------------------------------------------------------ text constants (ASCII-safe)
    static final String GBP = "£", DOT = "·", MINUS = "−", DASH = "–", ARROW = "→", TIMES = "×";

    // ------------------------------------------------------------------ palette
    static final Color WINDOW_BG = new Color(0xE1E8DC);
    static final Color PANEL_BG = new Color(0xEEF2EA);
    static final Color BOARD_BG = new Color(0xFBFCF8);
    static final Color CENTRE_BG = new Color(0xE3EEDC);
    static final Color TILE_BG = new Color(0xF4F7F2);
    static final Color GRID = new Color(0x3B4A3F);
    static final Color INK = new Color(0x1D2A21);
    static final Color INK2 = new Color(0x34433A);
    static final Color MUTED = new Color(0x5D6A60);
    static final Color HAIRLINE = new Color(0xD3DBCD);
    static final Color TRACK = new Color(0xE3E9E0);
    static final Color THEME = new Color(0x2E6B39);
    static final Color SDG13 = new Color(0x3F7E44);
    static final Color CLIMATE = new Color(0x3A5A8C);
    static final Color COMMUNITY = new Color(0xD9603B);
    static final Color LEVY = new Color(0x7A4E3A);
    static final Color NEG = new Color(0xC62828);
    static final Color POS = new Color(0x2E7D32);
    static final Color GOLD = new Color(0xD99A00);
    static final Color CALLOUT = new Color(0xFFD60A);
    static final Color CALLOUT_INK = new Color(0x111111);

    // District groups: colour AND letter, so colour is never the only cue (NFR3).
    static final Color[] GROUP = { new Color(0x1F78B4), new Color(0xE69F00), new Color(0xC2185B), new Color(0x43A047) };
    static final String[] GROUP_LETTER = { "A", "B", "C", "D" };
    static final String[] GROUP_NAME = { "Waterfront", "City Centre", "Culture", "Green Spaces" };

    static final Color[] INDICATOR = { new Color(0xEF7B10), new Color(0x2E9E44), new Color(0x1E88E5) };
    static final String[] INDICATOR_NAME = { "Carbon impact", "Sustainability", "Climate resilience" };

    // ------------------------------------------------------------------ screen states (keys 1-9)
    enum ScreenState {
        SETUP("Game setup", "setup", "Game setup (FR1)"),
        ROLL("Start of turn", "roll", "Take Turn (Figure 4)"),
        PURCHASE("Purchase offer", "purchase", "Purchase Development (Figure 5)"),
        UPGRADE("Upgrade menu", "upgrade", "Upgrade Sustainable Infrastructure (Figure 6)"),
        CARD("Card drawn", "card", "Draw and Resolve Card (Figure 7)"),
        FEE("Fee owed", "fee", "Take Turn (owned space)"),
        NO_FUNDS("Insufficient funds", "insufficient_funds", "NFR4"),
        CARBON_LEVY("Special space " + DASH + " Carbon Levy", "carbon_levy", "Take Turn (special space)"),
        RESULTS("End of game " + DASH + " results", "results", "FR6");

        final String title, slug, supports;

        ScreenState(String title, String slug, String supports) {
            this.title = title;
            this.slug = slug;
            this.supports = supports;
        }

        int key() { return ordinal() + 1; }
        String label() { return key() + ": " + title; }
        String fileBase() { return String.format("%02d_%s", key(), slug); }
        boolean fullScreen() { return this == SETUP || this == RESULTS; }
        boolean modal() { return !fullScreen() && this != ROLL; }
    }

    /** Legend for each state: {short label, what it shows + requirement}. Edit the IDs to match your report. */
    static String[][] legendFor(ScreenState s) {
        return switch (s) {
            case SETUP -> new String[][] {
                { "Number of players", "2" + DASH + "4 players share one computer " + DOT + " FR1" },
                { "Play as groups", "Small teams can share one token " + DOT + " FR1" },
                { "Token colours", "Colour plus player number on every token " + DOT + " NFR3" },
                { "Start Game", "Begins the first turn " + DOT + " FR1" } };
            case ROLL -> new String[][] {
                { "Turn banner", "Whose turn it is and what to do next " + DOT + " Take Turn" },
                { "Roll Dice", "The only action until the dice are rolled " + DOT + " Take Turn" },
                { "Indicator bars", "Carbon, sustainability, resilience " + DOT + " NFR2" } };
            case PURCHASE -> new String[][] {
                { "Space details", "Name, district colour + letter, status " + DOT + " NFR3" },
                { "Price vs your money", "Cost, base fee and what would be left " + DOT + " FR3" },
                { "Buy / Decline", "The player decides " + DOT + " FR3" } };
            case UPGRADE -> new String[][] {
                { "Owned assets", "Choose which asset to improve " + DOT + " FR4" },
                { "Upgrades + effects", "Cost, fee rise, indicator change " + DOT + " FR4, NFR2" },
                { "Development level", "How far this asset is upgraded " + DOT + " FR4" },
                { "Upgrade / Cancel", "Upgrade button shows the chosen cost " + DOT + " FR4" } };
            case CARD -> new String[][] {
                { "Card title + effect", "What happens to the player " + DOT + " FR5" },
                { "Real-world explanation", "Why it matters in Belfast " + DOT + " FR5" },
                { "Reduction from upgrade", "Drainage halves the cost " + DOT + " FR4" },
                { "OK", "Applies the effect " + DOT + " FR5" } };
            case FEE -> new String[][] {
                { "Owner", "Who owns the space and its upgrades" },
                { "Fee breakdown", "Base fee plus the upgrade fees" },
                { "Updated money", "Panel balance already shows " + MINUS + GBP + "60" } };
            case NO_FUNDS -> new String[][] {
                { "Error message", "Plain-language reason, nothing changes " + DOT + " NFR4" },
                { "Unchanged balance", "No money is taken " + DOT + " NFR4" } };
            case CARBON_LEVY -> new String[][] {
                { "Special space explanation", "What the levy is + real carbon pricing" },
                { "Effect on money", "Amount paid; debt counts against score" } };
            case RESULTS -> new String[][] {
                { "Ranking", "Players in order of final score " + DOT + " FR6" },
                { "Indicator columns", "Final environmental scores " + DOT + " NFR2" },
                { "Final score", "Environment counts more than money " + DOT + " FR6" },
                { "Winner", "Top player highlighted " + DOT + " FR6" } };
        };
    }

    // ------------------------------------------------------------------ players + board
    record Player(String name, String tag, Color color) { }

    static final Player[] PLAYERS = {
        new Player("Player 1", "P1", new Color(0xD62828)),
        new Player("Player 2", "P2", new Color(0x6A3FB5)),
        new Player("Player 3", "P3", new Color(0x00897B)),
    };

    enum Kind { CORNER, DEV, TRANSPORT, CLIMATE, COMMUNITY }
    enum Side { BOTTOM, LEFT, TOP, RIGHT, CORNER }

    enum Upgrade {
        GREEN_ROOF("Green roof", 90, 15, 2, 4, 3),
        SOLAR("Solar panels", 120, 15, 6, 3, 0),
        INSULATION("Insulation", 80, 10, 4, 2, 0),
        SUDS("Sustainable drainage", 100, 10, 0, 0, 7);

        final String label;
        final int cost, fee;
        final int[] effects; // carbon, sustainability, resilience

        Upgrade(String label, int cost, int fee, int carbon, int sustain, int resil) {
            this.label = label;
            this.cost = cost;
            this.fee = fee;
            this.effects = new int[] { carbon, sustain, resil };
        }
    }

    record Space(Kind kind, String name, int price, int group) { }

    static Space dev(String n, int price, int group) { return new Space(Kind.DEV, n, price, group); }
    static Space corner(String n) { return new Space(Kind.CORNER, n, 0, -1); }
    static Space transport(String n) { return new Space(Kind.TRANSPORT, n, 150, -1); }
    static Space card(Kind k) { return new Space(k, k == Kind.CLIMATE ? "Climate Event" : "Community Action", 0, -1); }

    // index 0 = Start, then clockwise round the board
    static final Space[] SPACES = {
        /*  0 */ corner("Start"),
        /*  1 */ dev("Belfast Port", 60, 0),
        /*  2 */ dev("Lagan Weir", 60, 0),
        /*  3 */ transport("FonaCAB"),
        /*  4 */ card(Kind.CLIMATE),
        /*  5 */ dev("Titanic Belfast", 100, 0),
        /*  6 */ corner("Carbon Levy"),
        /*  7 */ dev("Victoria Square", 160, 1),
        /*  8 */ dev("Custom House Square", 180, 1),
        /*  9 */ transport("Value Cabs"),
        /* 10 */ card(Kind.COMMUNITY),
        /* 11 */ dev("City Hall", 200, 1),
        /* 12 */ corner("Climate Accountability Centre"),
        /* 13 */ dev("Ulster Hall", 220, 2),
        /* 14 */ card(Kind.CLIMATE),
        /* 15 */ transport("Peter Pan"),
        /* 16 */ dev("Grand Opera House", 220, 2),
        /* 17 */ dev("Cathedral Quarter", 240, 2),
        /* 18 */ corner("Community Green Fund"),
        /* 19 */ dev("Botanic Gardens", 260, 3),
        /* 20 */ dev("Belfast Zoo", 260, 3),
        /* 21 */ transport("Express Taxi"),
        /* 22 */ card(Kind.COMMUNITY),
        /* 23 */ dev("Stormont Estate", 300, 3),
    };
    static final int CITY_HALL = 11, BELFAST_PORT = 1, CARBON_LEVY = 6;

    /** Hard-coded game snapshot for one screen state. Player 2 is always the active player. */
    static final class Sample {
        final int active = 1;
        final int[] money = { 1580, 1240, 960 };
        final int[][] ind = { { 55, 40, 58 }, { 62, 48, 71 }, { 70, 66, 49 } };
        final int[] pos = { 2, 13, 20 };
        final int[] owner = new int[24];
        final Upgrade[][] ups = new Upgrade[24][];
        int die1, die2;                  // 0 = not rolled yet this turn
        String delta;                    // money change pill in the panel header
        Color deltaColor = NEG;
        boolean[] enabled = { false, true, true, true }; // Roll Dice, Buy, Upgrade, End Turn
        boolean rollHighlight;
        int spotlight = -1;              // board space left undimmed under a dialog
        Object[][] log = {};

        Sample() {
            Arrays.fill(owner, -1);
            Arrays.fill(ups, new Upgrade[0]);
            own(1, 1, Upgrade.SUDS);
            own(5, 1, Upgrade.GREEN_ROOF);
            own(11, 1, Upgrade.GREEN_ROOF);
            for (int t : new int[] { 3, 9, 15, 21 }) own(t, 1);
            own(7, 0);
            own(8, 0, Upgrade.SOLAR);
            own(16, 0, Upgrade.GREEN_ROOF, Upgrade.SOLAR);
            own(19, 2, Upgrade.SUDS);
            own(20, 2);
        }

        void own(int i, int player, Upgrade... u) {
            owner[i] = player;
            ups[i] = u;
        }

        void roll(int a, int b) {
            die1 = a;
            die2 = b;
        }

        boolean tokenOn(int i) {
            for (int p : pos) if (p == i) return true;
            return false;
        }

        static final Object[] P1_ENDED = { 0, "Player 1 ended their turn" };
        static final Object[] P1_SOLAR = { 0, "Player 1 added Solar Panels to Custom House Square (" + MINUS + GBP + "120)" };
        static final Object[] P3_BOUGHT = { 2, "Player 3 bought Belfast Zoo for " + GBP + "260" };

        static Sample of(ScreenState s) {
            Sample d = new Sample();
            switch (s) {
                case ROLL -> {
                    d.enabled = new boolean[] { true, false, false, false };
                    d.rollHighlight = true;
                    d.log = new Object[][] { P1_ENDED, P1_SOLAR, P3_BOUGHT, { 2, "Player 3 rolled 5 + 6 and landed on Belfast Zoo" } };
                }
                case PURCHASE -> {
                    d.pos[1] = CITY_HALL;
                    d.own(CITY_HALL, -1);
                    d.roll(3, 1);
                    d.spotlight = CITY_HALL;
                    d.log = new Object[][] { { 1, "Player 2 rolled 3 + 1 and landed on City Hall" }, P1_ENDED, P1_SOLAR, P3_BOUGHT };
                }
                case UPGRADE -> {
                    d.pos[1] = 23;
                    d.roll(2, 4);
                    d.log = new Object[][] { { 1, "Player 2 opened the Upgrade menu" }, { 1, "Player 2 chose not to buy Stormont Estate" },
                        { 1, "Player 2 rolled 2 + 4 and landed on Stormont Estate" }, P1_ENDED };
                }
                case CARD -> {
                    d.pos[1] = 14;
                    d.roll(4, 3);
                    d.spotlight = 14;
                    d.log = new Object[][] { { 1, "Player 2 rolled 4 + 3 and drew a Climate Event card" }, P1_ENDED, P1_SOLAR, P3_BOUGHT };
                }
                case FEE -> {
                    d.pos[1] = BELFAST_PORT;
                    d.own(BELFAST_PORT, 0, Upgrade.SOLAR, Upgrade.GREEN_ROOF);
                    d.roll(5, 2);
                    d.money[1] = 1180;
                    d.money[0] = 1640;
                    d.delta = MINUS + GBP + "60";
                    d.spotlight = BELFAST_PORT;
                    d.log = new Object[][] { { 1, "Player 2 paid " + GBP + "60 to Player 1 at Belfast Port" },
                        { 1, "Player 2 rolled 5 + 2 and landed on Belfast Port" }, P1_ENDED, P3_BOUGHT };
                }
                case NO_FUNDS -> {
                    d.pos[1] = CITY_HALL;
                    d.own(CITY_HALL, -1);
                    d.roll(3, 1);
                    d.money[1] = 180;
                    d.delta = "No change";
                    d.deltaColor = MUTED;
                    d.spotlight = CITY_HALL;
                    d.log = new Object[][] { { 1, "Player 2 could not afford City Hall (" + GBP + "200)" },
                        { 1, "Player 2 rolled 3 + 1 and landed on City Hall" }, P1_ENDED, P3_BOUGHT };
                }
                case CARBON_LEVY -> {
                    d.pos[1] = CARBON_LEVY;
                    d.roll(1, 3);
                    d.money[1] = 1140;
                    d.delta = MINUS + GBP + "100";
                    d.spotlight = CARBON_LEVY;
                    d.log = new Object[][] { { 1, "Player 2 paid a " + GBP + "100 Carbon Levy" },
                        { 1, "Player 2 rolled 1 + 3 and landed on Carbon Levy" }, P1_ENDED, P3_BOUGHT };
                }
                default -> { }
            }
            if (s.modal()) d.enabled = new boolean[4]; // panel actions are locked while a dialog is open
            return d;
        }
    }

    /** Final results for state 9: {player index, money, carbon, sustainability, resilience}. */
    static final int[][] FINAL = { { 0, 2140, 58, 46, 61 }, { 1, 1620, 74, 69, 80 }, { 2, 1310, 70, 72, 61 } };

    static int finalScore(int[] r) { return 2 * (r[2] + r[3] + r[4]) + Math.floorDiv(r[1], 100); }

    static final String CARD_EFFECT = "Pay " + GBP + "80 repair costs (halved if you own Sustainable Drainage).";
    static final String CARD_REDUCED = "Reduced: you own Sustainable Drainage " + DASH + " " + GBP + "40 instead of " + GBP + "80";
    static final String CARD_WHY = "Much of Belfast sits on low-lying ground beside the River Lagan and Belfast Lough, "
            + "so short, intense downpours " + DASH + " more likely as the climate warms " + DASH
            + " can overwhelm drains and flood streets and homes.";
    static final String LEVY_TEXT = "Landing here charges you for the carbon your developments emit " + DASH
            + " the same idea governments use to make polluters pay.";
    static final String LEVY_WHY = "Carbon pricing puts a cost on greenhouse-gas emissions. The UK Emissions Trading Scheme, "
            + "for example, caps emissions from power stations, heavy industry and flights, and firms must hold "
            + "allowances for what they emit.";
    static final String TIP = "Transport is one of Northern Ireland's biggest sources of greenhouse-gas emissions. "
            + "Walking, cycling or taking the bus or train instead of a car all help to cut them.";

    // ------------------------------------------------------------------ geometry
    // Board: 728 px square at (36,36) - the 36 px margin leaves room for callouts.
    static final int BX = 36, BY = 36, BS = 728, CS = 114, ES = 100, BAR = 22, OWN = 14;
    static final int FAR = BX + BS - CS;                         // 650: start of the far row/column
    static final double CX = BX + BS / 2.0, CY = BY + BS / 2.0;  // board centre (400,400)
    static final double PX = 816, PW = 448;                      // right panel content column
    static final Rectangle2D PANEL_SLOT = R(PX, 566, PW, 218);   // tip card (clean) or legend (annotated)

    static Rectangle2D cell(int i) {
        if (i == 0) return R(FAR, FAR, CS, CS);
        if (i < 6) return R(FAR - i * ES, FAR, ES, CS);
        if (i == 6) return R(BX, FAR, CS, CS);
        if (i < 12) return R(BX, FAR - (i - 6) * ES, CS, ES);
        if (i == 12) return R(BX, BY, CS, CS);
        if (i < 18) return R(BX + CS + (i - 13) * ES, BY, ES, CS);
        if (i == 18) return R(FAR, BY, CS, CS);
        return R(FAR, BY + CS + (i - 19) * ES, CS, ES);
    }

    static Side sideOf(int i) {
        if (i % 6 == 0) return Side.CORNER;
        if (i < 6) return Side.BOTTOM;
        if (i < 12) return Side.LEFT;
        if (i < 18) return Side.TOP;
        return Side.RIGHT;
    }

    // ------------------------------------------------------------------ fonts + text helpers
    static final String FAMILY = pickFamily();
    static final FontRenderContext FRC = new FontRenderContext(null, true, true);

    static String pickFamily() {
        Set<String> have = new HashSet<>(Arrays.asList(
                GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames()));
        for (String f : new String[] { "Segoe UI", "Helvetica Neue", "Arial", "DejaVu Sans" })
            if (have.contains(f)) return f;
        return Font.SANS_SERIF;
    }

    static Font font(int style, double size) { return new Font(FAMILY, style, 12).deriveFont((float) size); }
    static Font bold(double size) { return font(Font.BOLD, size); }
    static Font plain(double size) { return font(Font.PLAIN, size); }
    static Font caps(double size) { return bold(size).deriveFont(Map.of(TextAttribute.TRACKING, 0.13)); }
    static double width(Font f, String s) { return f.getStringBounds(s, FRC).getWidth(); }
    static double capHeight(Font f) { return f.createGlyphVector(FRC, "H").getVisualBounds().getHeight(); }

    static void drawText(Graphics2D g, String s, Font f, Color c, double x, double base) {
        g.setFont(f);
        g.setColor(c);
        g.drawString(s, (float) x, (float) base);
    }

    static void drawCentered(Graphics2D g, String s, Font f, Color c, double cx, double base) {
        drawText(g, s, f, c, cx - width(f, s) / 2, base);
    }

    static void drawRight(Graphics2D g, String s, Font f, Color c, double right, double base) {
        drawText(g, s, f, c, right - width(f, s), base);
    }

    /** Draws text optically centred on (cx, cy) using its visual bounds - for badges and circles. */
    static void drawMiddle(Graphics2D g, String s, Font f, Color c, double cx, double cy) {
        Rectangle2D vb = f.createGlyphVector(FRC, s).getVisualBounds();
        drawText(g, s, f, c, cx - vb.getWidth() / 2 - vb.getX(), cy - vb.getHeight() / 2 - vb.getY());
    }

    /** Left-aligned text vertically centred on cy (by cap height). */
    static void drawLeftMid(Graphics2D g, String s, Font f, Color c, double x, double cy) {
        drawText(g, s, f, c, x, cy + capHeight(f) / 2);
    }

    static double drawLines(Graphics2D g, List<String> lines, Font f, Color c, double x, double base, double step) {
        for (String l : lines) {
            drawText(g, l, f, c, x, base);
            base += step;
        }
        return base;
    }

    static List<String> wrap(String text, Font f, double maxW) {
        List<String> out = new ArrayList<>();
        String line = "";
        for (String word : text.split(" ")) {
            String trial = line.isEmpty() ? word : line + " " + word;
            if (line.isEmpty() || width(f, trial) <= maxW) {
                line = trial;
            } else {
                out.add(line);
                line = word;
            }
        }
        if (!line.isEmpty()) out.add(line);
        return out;
    }

    static String money(int m) { return (m < 0 ? MINUS : "") + GBP + String.format(Locale.UK, "%,d", Math.abs(m)); }

    // ------------------------------------------------------------------ shape helpers
    static Rectangle2D R(double x, double y, double w, double h) { return new Rectangle2D.Double(x, y, w, h); }
    static Shape rr(double x, double y, double w, double h, double arc) { return new RoundRectangle2D.Double(x, y, w, h, arc, arc); }
    static Shape rr(Rectangle2D r, double arc) { return rr(r.getX(), r.getY(), r.getWidth(), r.getHeight(), arc); }
    static Ellipse2D circle(double cx, double cy, double r) { return new Ellipse2D.Double(cx - r, cy - r, 2 * r, 2 * r); }
    static Line2D line(double x1, double y1, double x2, double y2) { return new Line2D.Double(x1, y1, x2, y2); }
    static Color alpha(Color c, int a) { return new Color(c.getRed(), c.getGreen(), c.getBlue(), a); }
    static BasicStroke stroke(double w) { return new BasicStroke((float) w, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND); }
    static Rectangle2D grow(Rectangle2D r, double d) { return R(r.getX() - d, r.getY() - d, r.getWidth() + 2 * d, r.getHeight() + 2 * d); }

    static void hints(Graphics2D g) {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
    }

    /** Cheap soft drop shadow: a few widening translucent strokes under the shape. */
    static void shadow(Graphics2D g, Shape s, double dy, int strength) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.translate(0, dy);
        for (int i = 6; i >= 1; i--) {
            g2.setColor(new Color(0, 0, 0, Math.max(1, strength / (i + 2))));
            g2.setStroke(stroke(i * 2));
            g2.draw(s);
        }
        g2.setColor(new Color(0, 0, 0, strength));
        g2.fill(s);
        g2.dispose();
    }

    static void panelCard(Graphics2D g, Rectangle2D r) {
        Shape s = rr(r, 14);
        shadow(g, s, 2, 12);
        g.setColor(Color.WHITE);
        g.fill(s);
        g.setColor(HAIRLINE);
        g.setStroke(new BasicStroke(1f));
        g.draw(s);
    }

    static void tile(Graphics2D g, Rectangle2D r, Color fill, Color border) {
        Shape s = rr(r, 12);
        g.setColor(fill);
        g.fill(s);
        g.setColor(border);
        g.setStroke(new BasicStroke(1f));
        g.draw(s);
    }

    /** Small rounded label, e.g. "UNOWNED". Returns its width. */
    static double pill(Graphics2D g, String s, Font f, Color fill, Color text, double x, double cy, double h) {
        double w = width(f, s) + h;
        g.setColor(fill);
        g.fill(rr(x, cy - h / 2, w, h, h));
        drawMiddle(g, s, f, text, x + w / 2, cy);
        return w;
    }

    static double districtChip(Graphics2D g, int group, double x, double cy, String text) {
        Font f = bold(11.5);
        double w = 7 + 18 + 6 + width(f, text) + 11, h = 24;
        Shape chip = rr(x, cy - h / 2, w, h, h);
        g.setColor(alpha(GROUP[group], 34));
        g.fill(chip);
        g.setColor(alpha(GROUP[group], 170));
        g.setStroke(new BasicStroke(1.1f));
        g.draw(chip);
        g.setColor(GROUP[group]);
        g.fill(circle(x + 16, cy, 9));
        drawMiddle(g, GROUP_LETTER[group], bold(10.5), Color.WHITE, x + 16, cy);
        drawLeftMid(g, text, f, INK, x + 31, cy);
        return w;
    }

    // ------------------------------------------------------------------ buttons (painted; they do nothing)
    static void paintButton(Graphics2D g, Rectangle2D r, String text, Color fill, boolean outline, boolean on, int icon) {
        double x = r.getX(), y = r.getY(), w = r.getWidth(), h = r.getHeight() - 2;
        Shape body = rr(x + 0.75, y + 0.75, w - 1.5, h - 1.5, 11);
        if (on) {
            g.setColor(new Color(0, 0, 0, 32));
            g.fill(rr(x + 0.75, y + 2.5, w - 1.5, h - 1, 11));
        }
        Color bg = !on ? new Color(0xDCE1D9) : outline ? Color.WHITE : fill;
        Color fg = !on ? new Color(0x8C968E) : outline ? fill : Color.WHITE;
        g.setColor(bg);
        g.fill(body);
        if (!on || outline) {
            g.setColor(on ? fill : new Color(0xC3CABF));
            g.setStroke(new BasicStroke(on ? 1.6f : 1f));
            g.draw(body);
        }
        Font f = bold(13);
        double iw = icon >= 0 ? 15 : 0, gap = icon >= 0 ? 7 : 0;
        double tx = x + (w - width(f, text) - iw - gap) / 2, cy = y + h / 2;
        if (icon >= 0) buttonIcon(g, icon, tx + iw / 2, cy, fg);
        drawLeftMid(g, text, f, fg, tx + iw + gap, cy);
    }

    static final int IC_DIE = 0, IC_COIN = 1, IC_UP = 2, IC_ARROW = 3, IC_REPLAY = 4;

    static void buttonIcon(Graphics2D g, int kind, double cx, double cy, Color c) {
        g.setColor(c);
        switch (kind) {
            case IC_DIE -> {
                g.setStroke(new BasicStroke(1.6f));
                g.draw(rr(cx - 6.5, cy - 6.5, 13, 13, 4));
                g.fill(circle(cx - 2.8, cy - 2.8, 1.4));
                g.fill(circle(cx, cy, 1.4));
                g.fill(circle(cx + 2.8, cy + 2.8, 1.4));
            }
            case IC_COIN -> {
                g.setStroke(new BasicStroke(1.6f));
                g.draw(circle(cx, cy, 7));
                drawMiddle(g, GBP, bold(10), c, cx, cy);
            }
            case IC_UP -> {
                Path2D p = new Path2D.Double();
                p.moveTo(cx, cy - 7.5);
                p.lineTo(cx + 6.5, cy - 0.5);
                p.lineTo(cx + 2.4, cy - 0.5);
                p.lineTo(cx + 2.4, cy + 7);
                p.lineTo(cx - 2.4, cy + 7);
                p.lineTo(cx - 2.4, cy - 0.5);
                p.lineTo(cx - 6.5, cy - 0.5);
                p.closePath();
                g.fill(p);
            }
            case IC_REPLAY -> {
                g.setStroke(stroke(2));
                g.draw(new Arc2D.Double(cx - 6.5, cy - 6.5, 13, 13, 60, 280, Arc2D.OPEN));
                Path2D p = new Path2D.Double();
                p.moveTo(cx + 1.5, cy - 10);
                p.lineTo(cx + 6.5, cy - 6);
                p.lineTo(cx + 1, cy - 2.5);
                p.closePath();
                g.fill(p);
            }
            default -> {
                g.setStroke(stroke(2));
                g.draw(line(cx - 6.5, cy, cx + 5.5, cy));
                g.draw(line(cx + 1, cy - 4.8, cx + 6, cy));
                g.draw(line(cx + 1, cy + 4.8, cx + 6, cy));
            }
        }
    }

    static class ActionButton extends JButton {
        final Color fill;
        final boolean outline;
        final int icon;

        ActionButton(String text, Color fill, boolean outline, int icon) {
            super(text);
            this.fill = fill;
            this.outline = outline;
            this.icon = icon;
            setFocusable(false);
            setFocusPainted(false);
            setBorderPainted(false);
            setContentAreaFilled(false);
            setOpaque(false);
            setRolloverEnabled(false);
        }

        @Override
        protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            hints(g);
            paintButton(g, R(0, 0, getWidth(), getHeight()), getText(), fill, outline, isEnabled(), icon);
            g.dispose();
        }
    }

    // ------------------------------------------------------------------ icons (all vector, so they stay sharp at 2x)
    interface Painter { void paint(Graphics2D g, double cx, double cy); }

    static void leafIcon(Graphics2D g, double cx, double cy, double s, Color c) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.translate(cx, cy);
        g2.rotate(Math.toRadians(-40));
        double l = s * 0.5, w = s * 0.27;
        Path2D p = new Path2D.Double();
        p.moveTo(-l, 0);
        p.quadTo(0, -2 * w, l, 0);
        p.quadTo(0, 2 * w, -l, 0);
        p.closePath();
        g2.setColor(c);
        g2.fill(p);
        g2.setColor(new Color(255, 255, 255, 190));
        g2.setStroke(stroke(Math.max(1, s * 0.07)));
        g2.draw(line(-l * 0.7, 0, l * 0.65, 0));
        g2.dispose();
    }

    static void solarIcon(Graphics2D g, double cx, double cy, double s) {
        g.setColor(new Color(0xF2B705));
        g.fill(circle(cx + s * 0.33, cy - s * 0.33, s * 0.15));
        double l = cx - s * 0.5, r = cx + s * 0.34, t = cy - s * 0.2, b = cy + s * 0.26, sk = s * 0.14;
        Path2D p = new Path2D.Double();
        p.moveTo(l + sk, t);
        p.lineTo(r + sk, t);
        p.lineTo(r, b);
        p.lineTo(l, b);
        p.closePath();
        Color navy = new Color(0x1F3A68);
        g.setColor(navy);
        g.fill(p);
        g.setColor(new Color(255, 255, 255, 175));
        g.setStroke(new BasicStroke((float) Math.max(0.8, s * 0.05)));
        for (int k = 1; k <= 2; k++) {
            double f = k / 3.0;
            g.draw(line(l + sk + (r - l) * f, t, l + (r - l) * f, b));
        }
        g.draw(line(l + sk / 2, (t + b) / 2, r + sk / 2, (t + b) / 2));
        g.setColor(navy);
        g.setStroke(stroke(s * 0.09));
        g.draw(line(cx - s * 0.08, b, cx - s * 0.08, cy + s * 0.46));
        g.draw(line(cx - s * 0.24, cy + s * 0.46, cx + s * 0.08, cy + s * 0.46));
    }

    static void dropIcon(Graphics2D g, double cx, double cy, double s, Color c) {
        double r = s * 0.3, ccy = cy + s * 0.17, apex = cy - s * 0.5;
        double cosA = r / (ccy - apex), sinA = Math.sqrt(1 - cosA * cosA);
        Area a = new Area(circle(cx, ccy, r));
        Path2D t = new Path2D.Double();
        t.moveTo(cx, apex);
        t.lineTo(cx + r * sinA, ccy - r * cosA);
        t.lineTo(cx - r * sinA, ccy - r * cosA);
        t.closePath();
        a.add(new Area(t));
        g.setColor(c);
        g.fill(a);
        g.setColor(new Color(255, 255, 255, 160));
        g.fill(circle(cx - r * 0.38, ccy - r * 0.05, r * 0.22));
    }

    static void insulationIcon(Graphics2D g, double cx, double cy, double s) {
        Path2D h = new Path2D.Double();
        h.moveTo(cx, cy - s * 0.5);
        h.lineTo(cx + s * 0.5, cy - s * 0.06);
        h.lineTo(cx + s * 0.37, cy - s * 0.06);
        h.lineTo(cx + s * 0.37, cy + s * 0.45);
        h.lineTo(cx - s * 0.37, cy + s * 0.45);
        h.lineTo(cx - s * 0.37, cy - s * 0.06);
        h.lineTo(cx - s * 0.5, cy - s * 0.06);
        h.closePath();
        g.setColor(new Color(0xD9773C));
        g.fill(h);
        Path2D z = new Path2D.Double();
        z.moveTo(cx - s * 0.26, cy + s * 0.18);
        for (int k = 1; k <= 6; k++) z.lineTo(cx - s * 0.26 + k * s * 0.087, cy + (k % 2 == 1 ? s * 0.02 : s * 0.18));
        g.setColor(new Color(0xFFF1D6));
        g.setStroke(stroke(Math.max(1, s * 0.08)));
        g.draw(z);
    }

    static void upgradeIcon(Graphics2D g, Upgrade u, double cx, double cy, double s) {
        switch (u) {
            case GREEN_ROOF -> leafIcon(g, cx, cy, s, new Color(0x2E9E44));
            case SOLAR -> solarIcon(g, cx, cy, s);
            case INSULATION -> insulationIcon(g, cx, cy, s);
            case SUDS -> dropIcon(g, cx, cy, s, new Color(0x1E88E5));
        }
    }

    static Area cloudShape(double cx, double cy, double s) {
        Area a = new Area(circle(cx - s * 0.22, cy + s * 0.03, s * 0.2));
        a.add(new Area(circle(cx + s * 0.02, cy - s * 0.09, s * 0.27)));
        a.add(new Area(circle(cx + s * 0.27, cy + s * 0.06, s * 0.17)));
        a.add(new Area(rr(cx - s * 0.42, cy + s * 0.03, s * 0.86, s * 0.2, s * 0.2)));
        return a;
    }

    static void stormIcon(Graphics2D g, double cx, double cy, double s, Color cloud, Color bolt) {
        g.setColor(cloud);
        g.fill(cloudShape(cx, cy - s * 0.12, s));
        g.setStroke(stroke(s * 0.06));
        g.draw(line(cx - s * 0.3, cy + s * 0.2, cx - s * 0.36, cy + s * 0.34));
        g.draw(line(cx + s * 0.32, cy + s * 0.2, cx + s * 0.26, cy + s * 0.34));
        Path2D b = new Path2D.Double();
        b.moveTo(cx + s * 0.03, cy + s * 0.04);
        b.lineTo(cx - s * 0.13, cy + s * 0.3);
        b.lineTo(cx - s * 0.01, cy + s * 0.3);
        b.lineTo(cx - s * 0.09, cy + s * 0.52);
        b.lineTo(cx + s * 0.15, cy + s * 0.21);
        b.lineTo(cx + s * 0.03, cy + s * 0.21);
        b.lineTo(cx + s * 0.11, cy + s * 0.04);
        b.closePath();
        g.setColor(bolt);
        g.fill(b);
    }

    static void peopleIcon(Graphics2D g, double cx, double cy, double s, Color c, Color bg) {
        for (int k = -1; k <= 1; k += 2) {
            double px = cx + k * s * 0.3;
            g.setColor(c);
            g.fill(circle(px, cy - s * 0.13, s * 0.11));
            g.fill(new Arc2D.Double(px - s * 0.18, cy + s * 0.01, s * 0.36, s * 0.44, 0, 180, Arc2D.CHORD));
        }
        Shape head = circle(cx, cy - s * 0.2, s * 0.14);
        Shape body = new Arc2D.Double(cx - s * 0.25, cy - s * 0.03, s * 0.5, s * 0.58, 0, 180, Arc2D.CHORD);
        g.setColor(bg);
        g.setStroke(stroke(s * 0.08));
        g.draw(head);
        g.draw(body);
        g.setColor(c);
        g.fill(head);
        g.fill(body);
    }

    static void taxiIcon(Graphics2D g, double cx, double cy, double w) {
        double h = w * 0.62;
        Color body = new Color(0x2B2F36);
        g.setColor(new Color(0xF2B705));
        g.fill(rr(cx - w * 0.13, cy - h * 0.64, w * 0.26, h * 0.17, 3));
        Path2D cab = new Path2D.Double();
        cab.moveTo(cx - w * 0.34, cy - h * 0.04);
        cab.lineTo(cx - w * 0.21, cy - h * 0.46);
        cab.lineTo(cx + w * 0.21, cy - h * 0.46);
        cab.lineTo(cx + w * 0.36, cy - h * 0.04);
        cab.closePath();
        g.setColor(body);
        g.fill(cab);
        g.setColor(new Color(0xBFD7EA));
        g.fill(rr(cx - w * 0.2, cy - h * 0.38, w * 0.17, h * 0.28, 3));
        g.fill(rr(cx + w * 0.03, cy - h * 0.38, w * 0.17, h * 0.28, 3));
        g.setColor(body);
        g.fill(rr(cx - w * 0.5, cy - h * 0.1, w, h * 0.42, h * 0.2));
        g.setColor(new Color(0xF2B705));
        g.fill(circle(cx - w * 0.43, cy + h * 0.08, h * 0.06));
        for (int k = -1; k <= 1; k += 2) {
            g.setColor(new Color(0x111111));
            g.fill(circle(cx + k * w * 0.28, cy + h * 0.33, h * 0.17));
            g.setColor(new Color(0xC8CCD0));
            g.fill(circle(cx + k * w * 0.28, cy + h * 0.33, h * 0.07));
        }
    }

    static void factoryIcon(Graphics2D g, double cx, double cy, double s) {
        g.setColor(new Color(0xA3ABB0));
        g.fill(circle(cx + s * 0.3, cy - s * 0.47, s * 0.08));
        g.fill(circle(cx + s * 0.4, cy - s * 0.57, s * 0.1));
        g.fill(circle(cx + s * 0.53, cy - s * 0.62, s * 0.07));
        g.setColor(LEVY);
        g.fill(R(cx + s * 0.22, cy - s * 0.4, s * 0.14, s * 0.5));
        Path2D p = new Path2D.Double();
        p.moveTo(cx - s * 0.48, cy + s * 0.36);
        p.lineTo(cx - s * 0.48, cy - s * 0.12);
        p.lineTo(cx - s * 0.24, cy - s * 0.26);
        p.lineTo(cx - s * 0.24, cy - s * 0.12);
        p.lineTo(cx, cy - s * 0.26);
        p.lineTo(cx, cy - s * 0.12);
        p.lineTo(cx + s * 0.44, cy - s * 0.12);
        p.lineTo(cx + s * 0.44, cy + s * 0.36);
        p.closePath();
        g.fill(p);
        g.setColor(new Color(0xF6D98B));
        for (int k = 0; k < 3; k++) g.fill(R(cx - s * 0.38 + k * s * 0.26, cy + s * 0.02, s * 0.13, s * 0.12));
    }

    static void scalesIcon(Graphics2D g, double cx, double cy, double s, Color c) {
        g.setColor(c);
        g.setStroke(stroke(s * 0.06));
        g.draw(line(cx, cy - s * 0.4, cx, cy + s * 0.36));
        g.draw(line(cx - s * 0.38, cy - s * 0.3, cx + s * 0.38, cy - s * 0.3));
        g.fill(rr(cx - s * 0.22, cy + s * 0.34, s * 0.44, s * 0.09, 4));
        g.fill(circle(cx, cy - s * 0.42, s * 0.06));
        g.setStroke(stroke(s * 0.035));
        for (int k = -1; k <= 1; k += 2) {
            double px = cx + k * s * 0.38;
            g.draw(line(px, cy - s * 0.3, px - s * 0.13, cy + s * 0.04));
            g.draw(line(px, cy - s * 0.3, px + s * 0.13, cy + s * 0.04));
            g.fill(new Arc2D.Double(px - s * 0.17, cy - s * 0.1, s * 0.34, s * 0.28, 180, 180, Arc2D.CHORD));
        }
    }

    static void treeIcon(Graphics2D g, double cx, double cy, double s) {
        g.setColor(LEVY);
        g.fill(rr(cx - s * 0.06, cy - s * 0.02, s * 0.12, s * 0.46, 3));
        Area canopy = new Area(circle(cx, cy - s * 0.2, s * 0.28));
        canopy.add(new Area(circle(cx - s * 0.22, cy - s * 0.03, s * 0.19)));
        canopy.add(new Area(circle(cx + s * 0.22, cy - s * 0.03, s * 0.19)));
        g.setColor(new Color(0x43A047));
        g.fill(canopy);
        g.setColor(new Color(0xF2B705));
        g.fill(circle(cx + s * 0.34, cy + s * 0.3, s * 0.15));
        drawMiddle(g, GBP, bold(s * 0.2), new Color(0x7A5A00), cx + s * 0.34, cy + s * 0.3);
    }

    static void trophyIcon(Graphics2D g, double cx, double cy, double s, Color c) {
        g.setColor(c);
        g.setStroke(stroke(s * 0.07));
        for (int k = -1; k <= 1; k += 2)
            g.draw(new Arc2D.Double(cx + k * s * 0.3 - s * 0.14, cy - s * 0.36, s * 0.28, s * 0.3, k < 0 ? 90 : -90, 180, Arc2D.OPEN));
        Area cup = new Area(R(cx - s * 0.3, cy - s * 0.42, s * 0.6, s * 0.24));
        cup.add(new Area(new Arc2D.Double(cx - s * 0.3, cy - s * 0.62, s * 0.6, s * 0.9, 180, 180, Arc2D.CHORD)));
        g.fill(cup);
        g.fill(R(cx - s * 0.05, cy + s * 0.2, s * 0.1, s * 0.16));
        g.fill(rr(cx - s * 0.22, cy + s * 0.34, s * 0.44, s * 0.11, 4));
    }

    static void arrowLeft(Graphics2D g, double cx, double cy, double len, double t, Color c) {
        double tip = cx - len / 2, head = t * 2.4;
        Path2D p = new Path2D.Double();
        p.moveTo(tip, cy);
        p.lineTo(tip + head, cy - t * 1.6);
        p.lineTo(tip + head, cy - t / 2);
        p.lineTo(cx + len / 2, cy - t / 2);
        p.lineTo(cx + len / 2, cy + t / 2);
        p.lineTo(tip + head, cy + t / 2);
        p.lineTo(tip + head, cy + t * 1.6);
        p.closePath();
        g.setColor(c);
        g.fill(p);
    }

    static void shieldIcon(Graphics2D g, double cx, double cy, double s, Color c) {
        Path2D p = new Path2D.Double();
        p.moveTo(cx, cy - s / 2);
        p.lineTo(cx + s * 0.42, cy - s * 0.32);
        p.lineTo(cx + s * 0.38, cy + s * 0.06);
        p.quadTo(cx + s * 0.3, cy + s * 0.38, cx, cy + s / 2);
        p.quadTo(cx - s * 0.3, cy + s * 0.38, cx - s * 0.38, cy + s * 0.06);
        p.lineTo(cx - s * 0.42, cy - s * 0.32);
        p.closePath();
        g.setColor(c);
        g.fill(p);
    }

    static void indicatorIcon(Graphics2D g, int k, double cx, double cy, double s, Color c) {
        switch (k) {
            case 0 -> { g.setColor(c); g.fill(cloudShape(cx, cy + s * 0.05, s)); }
            case 1 -> leafIcon(g, cx, cy, s, c);
            default -> shieldIcon(g, cx, cy, s * 0.9, c);
        }
    }

    static void checkMark(Graphics2D g, double cx, double cy, double s, Color c) {
        Path2D p = new Path2D.Double();
        p.moveTo(cx - s * 0.4, cy);
        p.lineTo(cx - s * 0.1, cy + s * 0.3);
        p.lineTo(cx + s * 0.42, cy - s * 0.3);
        g.setColor(c);
        g.setStroke(stroke(s * 0.16));
        g.draw(p);
    }

    static void infoIcon(Graphics2D g, double cx, double cy, double r, Color c) {
        g.setColor(c);
        g.fill(circle(cx, cy, r));
        drawMiddle(g, "i", bold(r * 1.3), Color.WHITE, cx, cy);
    }

    static void globe(Graphics2D g, double cx, double cy, double r, Color c) {
        g.setColor(c);
        g.setStroke(new BasicStroke(2f));
        g.draw(circle(cx, cy, r));
        g.draw(new Ellipse2D.Double(cx - r * 0.45, cy - r, r * 0.9, 2 * r));
        g.draw(line(cx, cy - r, cx, cy + r));
        g.draw(line(cx - r, cy, cx + r, cy));
        double dx = r * Math.sqrt(0.75);
        g.draw(line(cx - dx, cy - r / 2, cx + dx, cy - r / 2));
        g.draw(line(cx - dx, cy + r / 2, cx + dx, cy + r / 2));
    }

    static void die(Graphics2D g, double x, double y, double s, int v) {
        Shape body = rr(x, y, s, s, 11);
        shadow(g, body, 2, v > 0 ? 26 : 10);
        g.setColor(v > 0 ? Color.WHITE : new Color(0xF3F6F1));
        g.fill(body);
        g.setColor(v > 0 ? GRID : new Color(0xAAB5AC));
        g.setStroke(new BasicStroke(1.4f));
        g.draw(body);
        if (v == 0) {
            drawMiddle(g, "?", bold(s * 0.5), new Color(0x9AA59C), x + s / 2, y + s / 2);
            return;
        }
        int[][] pips = switch (v) {
            case 1 -> new int[][] { { 0, 0 } };
            case 2 -> new int[][] { { -1, -1 }, { 1, 1 } };
            case 3 -> new int[][] { { -1, -1 }, { 0, 0 }, { 1, 1 } };
            case 4 -> new int[][] { { -1, -1 }, { 1, -1 }, { -1, 1 }, { 1, 1 } };
            case 5 -> new int[][] { { -1, -1 }, { 1, -1 }, { 0, 0 }, { -1, 1 }, { 1, 1 } };
            default -> new int[][] { { -1, -1 }, { 1, -1 }, { -1, 0 }, { 1, 0 }, { -1, 1 }, { 1, 1 } };
        };
        g.setColor(INK);
        for (int[] p : pips) g.fill(circle(x + s / 2 + p[0] * s * 0.26, y + s / 2 + p[1] * s * 0.26, s * 0.085));
    }

    static void deck(Graphics2D g, double x, double y, double w, double h, Color c, boolean climate) {
        for (int k = 2; k >= 1; k--) {
            Shape s = rr(x + k * 3, y + k * 3, w, h, 10);
            g.setColor(Color.WHITE);
            g.fill(s);
            g.setColor(alpha(c, 170));
            g.setStroke(new BasicStroke(1.2f));
            g.draw(s);
        }
        Shape top = rr(x, y, w, h, 10);
        shadow(g, top, 1, 14);
        g.setColor(c);
        g.fill(top);
        g.setColor(new Color(255, 255, 255, 120));
        g.setStroke(new BasicStroke(1.2f));
        g.draw(rr(x + 4, y + 4, w - 8, h - 8, 7));
        double cx = x + w / 2;
        if (climate) stormIcon(g, cx, y + 30, 30, Color.WHITE, new Color(0xFFC93C));
        else peopleIcon(g, cx, y + 32, 30, Color.WHITE, c);
        Font lf = bold(9);
        drawCentered(g, climate ? "CLIMATE" : "COMMUNITY", lf, Color.WHITE, cx, y + h - 22);
        drawCentered(g, climate ? "EVENT" : "ACTION", lf, Color.WHITE, cx, y + h - 11);
    }

    static void token(Graphics2D g, double cx, double cy, double r, Player p, boolean halo) {
        if (halo) {
            g.setColor(alpha(p.color(), 55));
            g.fill(circle(cx, cy, r + 6));
            g.setColor(alpha(p.color(), 150));
            g.setStroke(new BasicStroke(1.4f));
            g.draw(circle(cx, cy, r + 6));
        }
        g.setColor(new Color(0, 0, 0, 55));
        g.fill(circle(cx + 0.6, cy + 1.6, r + 2));
        g.setColor(Color.WHITE);
        g.fill(circle(cx, cy, r + 2));
        g.setColor(p.color());
        g.fill(circle(cx, cy, r));
        drawMiddle(g, p.tag(), bold(r * 0.78), Color.WHITE, cx, cy);
    }

    static void sdgChip(Graphics2D g, double x, double cy) {
        pill(g, "UN SDG 13  " + DOT + "  Climate Action", bold(10.5), SDG13, Color.WHITE, x, cy, 22);
    }

    // ------------------------------------------------------------------ the screen
    static class Screen extends JPanel {
        ScreenState state = ScreenState.ROLL;
        boolean annotations = true;
        Sample sample = Sample.of(state);

        final ActionButton[] actions = new ActionButton[4];
        final Point2D[] spot = new Point2D[24];                 // where a token stands in each space
        final Map<String, Rectangle2D> marks = new HashMap<>(); // named element bounds, for callouts
        final double[] chipX = new double[4], chipW = new double[4];
        static final double CHIP_Y = 208, CHIP_H = 22;
        static final double DECK_Y = 552, DECK_W = 70, DECK_H = 86, DIE_Y = 558, DIE = 44;

        Screen() {
            super(null);
            setPreferredSize(new Dimension(W, H));
            setSize(W, H);
            setOpaque(true);

            Font cf = bold(11);
            double total = 0;
            for (int k = 0; k < 4; k++) { chipW[k] = 7 + 16 + 6 + width(cf, GROUP_NAME[k]) + 10; total += chipW[k]; }
            double x = CX - (total + 3 * 8) / 2;
            for (int k = 0; k < 4; k++) { chipX[k] = x; x += chipW[k] + 8; }

            String[] labels = { "Roll Dice", "Buy", "Upgrade", "End Turn" };
            Color[] fills = { THEME, new Color(0x2E7D32), new Color(0x1565C0), new Color(0x37474F) };
            double bw = (PW - 3 * 8) / 4;
            for (int k = 0; k < 4; k++) {
                actions[k] = new ActionButton(labels[k], fills[k], k == 3, k);
                actions[k].setBounds((int) Math.round(PX + k * (bw + 8)), 396, (int) Math.round(bw), 44);
                add(actions[k]);
            }
            setState(state);
        }

        void setState(ScreenState s) {
            state = s;
            sample = Sample.of(s);
            for (int k = 0; k < 4; k++) {
                actions[k].setVisible(!s.fullScreen());
                actions[k].setEnabled(sample.enabled[k]);
            }
            repaint();
        }

        void setAnnotations(boolean on) {
            annotations = on;
            repaint();
        }

        void mark(String key, Rectangle2D r) { marks.put(key, r); }

        Point2D at(String key, double fx, double fy) {
            Rectangle2D r = marks.get(key);
            return new Point2D.Double(r.getX() + r.getWidth() * fx, r.getY() + r.getHeight() * fy);
        }

        // ---------------------------------------------------------- painting
        @Override
        protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            hints(g);
            marks.clear();
            g.setColor(WINDOW_BG);
            g.fillRect(0, 0, W, H);
            if (!state.fullScreen()) {
                paintBoard(g);
                paintPanel(g);
            }
            switch (state) {
                case SETUP -> drawSetupScreen(g);
                case ROLL -> drawTurnBanner(g);
                case PURCHASE -> drawPurchaseDialog(g);
                case UPGRADE -> drawUpgradeMenu(g);
                case CARD -> drawCardDialog(g);
                case FEE -> drawFeeDialog(g);
                case NO_FUNDS -> drawInsufficientFunds(g);
                case CARBON_LEVY -> drawCarbonLevyDialog(g);
                case RESULTS -> drawResultsScreen(g);
            }
            g.dispose();
        }

        @Override
        public void paint(Graphics g0) {
            super.paint(g0); // component + panel buttons
            if (annotations) {
                Graphics2D g = (Graphics2D) g0.create();
                hints(g);
                paintAnnotations(g);
                g.dispose();
            }
        }

        // ---------------------------------------------------------- board
        void paintBoard(Graphics2D g) {
            Rectangle2D board = R(BX, BY, BS, BS), centre = R(BX + CS, BY + CS, BS - 2 * CS, BS - 2 * CS);
            shadow(g, board, 3, 24);
            g.setColor(BOARD_BG);
            g.fill(board);
            g.setColor(CENTRE_BG);
            g.fill(centre);
            paintCentre(g);
            for (int i = 0; i < 24; i++) paintSpace(g, i, cell(i));
            g.setColor(GRID);
            g.setStroke(new BasicStroke(1.2f));
            for (int i = 0; i < 24; i++) g.draw(cell(i));
            g.setStroke(new BasicStroke(2.4f));
            g.draw(board);
            g.draw(centre);
            for (int p = 0; p < PLAYERS.length; p++) {
                Point2D c = spot[sample.pos[p]];
                token(g, c.getX(), c.getY(), 12, PLAYERS[p], p == sample.active);
            }
        }

        void paintCentre(Graphics2D g) {
            globe(g, CX, CY + 4, 112, alpha(THEME, 26));

            Font tf = bold(30);
            String a = "Belfast ", b = "Greenopoly";
            double tw = 24 + 8 + width(tf, a) + width(tf, b), x = CX - tw / 2;
            leafIcon(g, x + 12, 184, 26, SDG13);
            drawText(g, a, tf, INK, x + 32, 195);
            drawText(g, b, tf, THEME, x + 32 + width(tf, a), 195);

            for (int k = 0; k < 4; k++) {
                Shape chip = rr(chipX[k], CHIP_Y, chipW[k], CHIP_H, CHIP_H);
                g.setColor(alpha(GROUP[k], 34));
                g.fill(chip);
                g.setColor(alpha(GROUP[k], 170));
                g.setStroke(new BasicStroke(1.1f));
                g.draw(chip);
                double bx = chipX[k] + 7 + 8, by = CHIP_Y + CHIP_H / 2;
                g.setColor(GROUP[k]);
                g.fill(circle(bx, by, 8));
                drawMiddle(g, GROUP_LETTER[k], bold(10.5), Color.WHITE, bx, by);
                drawLeftMid(g, GROUP_NAME[k], bold(11), INK, bx + 14, by);
            }

            deck(g, 196, DECK_Y, DECK_W, DECK_H, CLIMATE, true);
            deck(g, 534, DECK_Y, DECK_W, DECK_H, COMMUNITY, false);
            die(g, CX - 6 - DIE, DIE_Y, DIE, sample.die1);
            die(g, CX + 6, DIE_Y, DIE, sample.die2);
            String roll = sample.die1 == 0 ? "Roll the dice to move"
                    : "Last roll: " + sample.die1 + " + " + sample.die2 + " = " + (sample.die1 + sample.die2);
            drawCentered(g, roll, bold(12), sample.die1 == 0 ? MUTED : INK, CX, DIE_Y + DIE + 21);
            mark("dice", R(CX - 6 - DIE, DIE_Y, 2 * DIE + 12, DIE));
        }

        void paintSpace(Graphics2D g, int i, Rectangle2D r) {
            Space s = SPACES[i];
            switch (s.kind()) {
                case CORNER -> paintCorner(g, i, r);
                case DEV -> paintDev(g, i, s, r);
                case TRANSPORT -> paintTransport(g, i, s, r);
                default -> paintCardSpace(g, i, s, r);
            }
        }

        void paintCorner(Graphics2D g, int i, Rectangle2D r) {
            double cx = r.getCenterX(), y = r.getY();
            Color[] bg = { new Color(0xDBEED3), new Color(0xF3E3D8), new Color(0xE3E6F2), new Color(0xDCEFE1) };
            g.setColor(bg[i / 6]);
            g.fill(r);
            Font small = plain(10);
            switch (i) {
                case 0 -> {
                    drawCentered(g, "START", bold(19), THEME, cx, y + 32);
                    arrowLeft(g, cx, y + 57, 64, 11, THEME);
                    drawCentered(g, "Collect " + GBP + "200", bold(10.5), INK, cx, y + 89);
                    drawCentered(g, "as you pass", small, MUTED, cx, y + 102);
                }
                case 6 -> {
                    factoryIcon(g, cx, y + 46, 44);
                    drawCentered(g, "Carbon Levy", bold(12.5), INK, cx, y + 87);
                    drawCentered(g, "Pay " + GBP + "100", small, MUTED, cx, y + 102);
                }
                case 12 -> {
                    scalesIcon(g, cx, y + 30, 36, new Color(0x3F4A86));
                    drawCentered(g, "Climate", bold(11), INK, cx, y + 64);
                    drawCentered(g, "Accountability", bold(11), INK, cx, y + 77);
                    drawCentered(g, "Centre", bold(11), INK, cx, y + 90);
                    drawCentered(g, "Just visiting", small, MUTED, cx, y + 104);
                }
                default -> {
                    treeIcon(g, cx, y + 36, 42);
                    drawCentered(g, "Community", bold(11.5), INK, cx, y + 76);
                    drawCentered(g, "Green Fund", bold(11.5), INK, cx, y + 89);
                    drawCentered(g, "Collect the fund", small, MUTED, cx, y + 104);
                }
            }
            spot[i] = new Point2D.Double(cx + 38, y + 44); // right of the corner icon
        }

        /** Owner strip on the outer edge (owner colour + player tag). Returns the remaining content rect. */
        Rectangle2D ownerStrip(Graphics2D g, int i, Rectangle2D r, Rectangle2D c) {
            int o = sample.owner[i];
            if (o < 0) return c;
            double x = r.getX(), y = r.getY(), w = r.getWidth(), h = r.getHeight();
            Rectangle2D st;
            switch (sideOf(i)) {
                case BOTTOM -> { st = R(x, y + h - OWN, w, OWN); c = R(c.getX(), c.getY(), c.getWidth(), c.getHeight() - OWN); }
                case TOP -> { st = R(x, y, w, OWN); c = R(c.getX(), c.getY() + OWN, c.getWidth(), c.getHeight() - OWN); }
                case LEFT -> { st = R(x, y, OWN, h); c = R(c.getX() + OWN, c.getY(), c.getWidth() - OWN, c.getHeight()); }
                default -> { st = R(x + w - OWN, y, OWN, h); c = R(c.getX(), c.getY(), c.getWidth() - OWN, c.getHeight()); }
            }
            g.setColor(PLAYERS[o].color());
            g.fill(st);
            drawMiddle(g, PLAYERS[o].tag(), bold(8.5), Color.WHITE, st.getCenterX(), st.getCenterY());
            return c;
        }

        /** Name at the top, price at the bottom; returns the y of the free middle row. */
        double nameAndPrice(Graphics2D g, Space s, Rectangle2D c) {
            double pad = 6, cx = c.getCenterX(), ty = c.getY() + pad + 10;
            for (String l : wrap(s.name(), bold(11), c.getWidth() - 2 * pad)) {
                drawCentered(g, l, bold(11), INK, cx, ty);
                ty += 13;
            }
            double priceBase = c.getMaxY() - pad - 1;
            drawCentered(g, GBP + s.price(), plain(10.5), MUTED, cx, priceBase);
            return (ty - 10 + priceBase - 8) / 2;
        }

        void paintDev(Graphics2D g, int i, Space s, Rectangle2D r) {
            double x = r.getX(), y = r.getY(), w = r.getWidth(), h = r.getHeight();
            g.setColor(Color.WHITE);
            g.fill(r);
            Rectangle2D bar, c;
            switch (sideOf(i)) {
                case BOTTOM -> { bar = R(x, y, w, BAR); c = R(x, y + BAR, w, h - BAR); }
                case TOP -> { bar = R(x, y + h - BAR, w, BAR); c = R(x, y, w, h - BAR); }
                case LEFT -> { bar = R(x + w - BAR, y, BAR, h); c = R(x, y, w - BAR, h); }
                default -> { bar = R(x, y, BAR, h); c = R(x + BAR, y, w - BAR, h); }
            }
            Color gc = GROUP[s.group()];
            g.setColor(gc);
            g.fill(bar);
            g.setColor(Color.WHITE);
            g.fill(circle(bar.getCenterX(), bar.getCenterY(), 8));
            drawMiddle(g, GROUP_LETTER[s.group()], bold(11), gc, bar.getCenterX(), bar.getCenterY());
            c = ownerStrip(g, i, r, c);
            double cx = c.getCenterX(), midY = nameAndPrice(g, s, c);

            // middle row: upgrade icons, plus room for a token if one stands here
            Upgrade[] ups = sample.ups[i];
            boolean token = sample.tokenOn(i);
            double sz = 19, gap = 4, iconsW = ups.length * sz + Math.max(0, ups.length - 1) * gap;
            double rowW = iconsW + (token ? (ups.length > 0 ? 6 : 0) + 28 : 0);
            double ix = cx - rowW / 2 + sz / 2;
            for (Upgrade u : ups) {
                g.setColor(new Color(0xEEF5EA));
                g.fill(circle(ix, midY, sz / 2 + 2));
                upgradeIcon(g, u, ix, midY, sz - 2);
                ix += sz + gap;
            }
            spot[i] = new Point2D.Double(token ? cx + rowW / 2 - 14 : cx, midY);
        }

        void paintTransport(Graphics2D g, int i, Space s, Rectangle2D r) {
            g.setColor(new Color(0xF2F4F6));
            g.fill(r);
            Rectangle2D c = ownerStrip(g, i, r, r);
            double cx = c.getCenterX(), midY = nameAndPrice(g, s, c);
            boolean token = sample.tokenOn(i);
            taxiIcon(g, token ? cx - 17 : cx, midY + 2, 38);
            spot[i] = new Point2D.Double(token ? cx + 22 : cx, midY);
        }

        void paintCardSpace(Graphics2D g, int i, Space s, Rectangle2D r) {
            boolean climate = s.kind() == Kind.CLIMATE;
            g.setColor(climate ? new Color(0xE6ECF6) : new Color(0xFBEBE4));
            g.fill(r);
            double cx = r.getCenterX(), cy = r.getCenterY();
            Color c = climate ? CLIMATE : COMMUNITY.darker();
            if (climate) stormIcon(g, cx, cy - 12, 34, CLIMATE, new Color(0xF2A900));
            else peopleIcon(g, cx, cy - 10, 34, COMMUNITY, new Color(0xFBEBE4));
            String[] words = s.name().split(" ");
            drawCentered(g, words[0], bold(11), c, cx, cy + 25);
            drawCentered(g, words[1], bold(11), c, cx, cy + 38);
            spot[i] = new Point2D.Double(r.getMaxX() - 20, r.getY() + 20);
        }

        // ---------------------------------------------------------- right-hand player panel
        void paintPanel(Graphics2D g) {
            g.setColor(PANEL_BG);
            g.fillRect(800, 0, W - 800, H);
            g.setColor(HAIRLINE);
            g.fillRect(800, 0, 1, H);
            int a = sample.active;
            Player me = PLAYERS[a];
            double x = PX, w = PW;

            // 1. active player + money
            Shape hc = rr(x, 16, w, 92, 14);
            shadow(g, hc, 2, 12);
            g.setColor(Color.WHITE);
            g.fill(hc);
            Graphics2D cg = (Graphics2D) g.create();
            cg.clip(hc);
            cg.setColor(alpha(me.color(), 22));
            cg.fill(hc);
            cg.setColor(me.color());
            cg.fill(R(x, 16, 7, 92));
            cg.dispose();
            g.setColor(HAIRLINE);
            g.setStroke(new BasicStroke(1f));
            g.draw(hc);
            token(g, x + 46, 62, 24, me, false);
            drawText(g, "ACTIVE PLAYER", caps(10.5), MUTED, x + 84, 46);
            drawText(g, me.name(), bold(24), me.color().darker(), x + 84, 75);
            String turn = "Turn 14  " + DOT + "  Round 5";
            drawText(g, turn, plain(11), MUTED, x + 84, 95);
            double nameEnd = x + 84 + Math.max(width(bold(24), me.name()), width(plain(11), turn));
            drawRight(g, "MONEY", caps(10.5), MUTED, x + w - 18, 46);
            String amt = money(sample.money[a]);
            Font mf = bold(30);
            double amtX = x + w - 18 - width(mf, amt);
            drawText(g, amt, mf, sample.money[a] < 0 ? NEG : INK, amtX, 81);
            mark("money", R(amtX, 56, width(mf, amt), 30));
            double deltaX = amtX;
            if (sample.delta != null) {
                Font df = bold(11.5);
                double dw = width(df, sample.delta) + 18;
                deltaX = amtX - 10 - dw;
                Shape p = rr(deltaX, 59, dw, 24, 24);
                g.setColor(alpha(sample.deltaColor, 26));
                g.fill(p);
                g.setColor(alpha(sample.deltaColor, 150));
                g.draw(p);
                drawMiddle(g, sample.delta, df, sample.deltaColor.darker(), deltaX + dw / 2, 71);
                mark("delta", R(deltaX, 59, dw, 24));
            }
            mark("moneyGap", R(nameEnd, 16, deltaX - nameEnd, 92));

            // 2. environmental indicators
            panelCard(g, R(x, 118, w, 142));
            drawText(g, "Environmental indicators", bold(13.5), INK, x + 16, 141);
            drawRight(g, "out of 100  " + DOT + "  higher is better", plain(10.5), MUTED, x + w - 16, 141);
            int[] vals = sample.ind[a];
            for (int k = 0; k < 3; k++) {
                double ry = 152 + k * 34;
                indicatorIcon(g, k, x + 23, ry + 8, 13, INDICATOR[k]);
                drawText(g, INDICATOR_NAME[k], bold(12), INK, x + 36, ry + 13);
                drawRight(g, " / 100", plain(10.5), MUTED, x + w - 16, ry + 13);
                drawRight(g, String.valueOf(vals[k]), bold(13), INDICATOR[k].darker(), x + w - 16 - width(plain(10.5), " / 100"), ry + 13);
                double bx = x + 16, bw = w - 32, by = ry + 19, bh = 10;
                g.setColor(TRACK);
                g.fill(rr(bx, by, bw, bh, bh));
                g.setColor(INDICATOR[k]);
                g.fill(rr(bx, by, bw * vals[k] / 100.0, bh, bh));
                g.setColor(new Color(255, 255, 255, 200));
                for (int t = 1; t < 4; t++) g.fill(R(bx + bw * t / 4.0 - 0.5, by, 1, bh));
            }
            mark("bars", R(x + 16, 152, w - 32, 102));

            // 3. all players
            panelCard(g, R(x, 270, w, 116));
            drawText(g, "Players", bold(13.5), INK, x + 16, 293);
            double moneyRight = x + 262, barX = x + 300, barW = 76;
            drawRight(g, "Money", bold(10.5), MUTED, moneyRight, 293);
            drawRight(g, "Eco score", bold(10.5), MUTED, x + w - 16, 293);
            for (int p = 0; p < PLAYERS.length; p++) {
                Player pl = PLAYERS[p];
                double ry = 302 + p * 26, base = ry + 16.5;
                boolean active = p == a;
                int score = sample.ind[p][0] + sample.ind[p][1] + sample.ind[p][2];
                if (active) {
                    g.setColor(alpha(pl.color(), 26));
                    g.fill(rr(x + 8, ry, w - 16, 24, 10));
                }
                token(g, x + 27, ry + 12, 9, pl, false);
                Font nf = font(active ? Font.BOLD : Font.PLAIN, 12.5);
                drawText(g, pl.name(), nf, INK, x + 44, base);
                if (active) pill(g, "PLAYING", caps(8.5), pl.color(), Color.WHITE, x + 44 + width(nf, pl.name()) + 8, ry + 12.5, 13);
                drawRight(g, money(sample.money[p]), font(active ? Font.BOLD : Font.PLAIN, 12.5), sample.money[p] < 0 ? NEG : INK, moneyRight, base);
                g.setColor(TRACK);
                g.fill(rr(barX, ry + 9, barW, 6, 6));
                g.setColor(SDG13);
                g.fill(rr(barX, ry + 9, barW * score / 300.0, 6, 6));
                drawRight(g, String.valueOf(score), bold(12.5), THEME, x + w - 16, base);
            }

            // 4. action buttons are real JButtons at y = 396; draw a glow behind Roll Dice when it is the next step
            Rectangle2D roll = R(actions[0].getX(), actions[0].getY(), actions[0].getWidth(), actions[0].getHeight() - 2);
            mark("roll", roll);
            mark("actions", R(PX, 396, PW, 42));
            if (sample.rollHighlight) {
                g.setColor(alpha(CALLOUT, 110));
                g.fill(rr(grow(roll, 6), 18));
                g.setColor(alpha(THEME, 200));
                g.setStroke(new BasicStroke(2f));
                g.draw(rr(grow(roll, 3.5), 15));
            }

            // 5. last events
            panelCard(g, R(x, 450, w, 106));
            drawText(g, "Last events", bold(13.5), INK, x + 16, 473);
            drawRight(g, "newest first", plain(10.5), MUTED, x + w - 16, 473);
            for (int k = 0; k < sample.log.length; k++) {
                double base = 494 + k * 18;
                g.setColor(PLAYERS[(Integer) sample.log[k][0]].color());
                g.fill(circle(x + 22, base - 4, 3.5));
                drawText(g, (String) sample.log[k][1], font(k == 0 ? Font.BOLD : Font.PLAIN, 12), k == 0 ? INK : INK2, x + 33, base);
            }

            // 6. bottom slot: climate tip (clean view) - the annotation legend replaces it when A is on
            if (!annotations) paintTip(g, PANEL_SLOT);
        }

        void paintTip(Graphics2D g, Rectangle2D r) {
            double x = r.getX(), y = r.getY(), w = r.getWidth();
            panelCard(g, r);
            leafIcon(g, x + 25, y + 24, 18, SDG13);
            drawText(g, "Did you know?", bold(13.5), INK, x + 40, y + 29);
            double ty = drawLines(g, wrap(TIP, plain(12.5), w - 32), plain(12.5), INK2, x + 16, y + 52, 18);
            g.setColor(HAIRLINE);
            g.fill(R(x + 16, ty - 4, w - 32, 1));
            drawText(g, "UPGRADE KEY", caps(10), MUTED, x + 16, ty + 16);
            Upgrade[] all = Upgrade.values();
            for (int k = 0; k < all.length; k++) {
                double kx = x + 16 + (k % 2) * 200, ky = ty + 38 + (k / 2) * 30;
                g.setColor(new Color(0xEEF5EA));
                g.fill(circle(kx + 10, ky, 12));
                upgradeIcon(g, all[k], kx + 10, ky, 16);
                drawLeftMid(g, all[k].label, plain(12), INK, kx + 28, ky);
            }
        }

        // ---------------------------------------------------------- shared dialog pieces
        /** Dark translucent backdrop over the board; the space being explained stays undimmed. */
        void backdrop(Graphics2D g) {
            Area a = new Area(R(0, 0, 800, H));
            Rectangle2D c = sample.spotlight >= 0 ? cell(sample.spotlight) : null;
            if (c != null) a.subtract(new Area(c));
            g.setColor(new Color(10, 20, 14, 138));
            g.fill(a);
            if (c != null) {
                g.setColor(new Color(255, 255, 255, 70));
                g.setStroke(new BasicStroke(8f));
                g.draw(grow(c, 4));
                g.setColor(Color.WHITE);
                g.setStroke(new BasicStroke(2.5f));
                g.draw(c);
            }
        }

        Rectangle2D dialogBox(Graphics2D g, double w, double h, double y) {
            Rectangle2D d = R(Math.round(CX - w / 2), Math.round(y), w, h);
            Shape s = rr(d, 22);
            shadow(g, s, 6, 50);
            g.setColor(Color.WHITE);
            g.fill(s);
            g.setColor(new Color(0xC9D2C4));
            g.setStroke(new BasicStroke(1f));
            g.draw(s);
            return d;
        }

        /** Accent strip, icon disc, small-caps kicker and a clear title. Content starts at d.y + 102. */
        void dialogHeader(Graphics2D g, Rectangle2D d, Color accent, String kicker, String title, Painter icon) {
            Graphics2D c = (Graphics2D) g.create();
            c.clip(rr(d, 22));
            c.setColor(accent);
            c.fill(R(d.getX(), d.getY(), d.getWidth(), 6));
            c.dispose();
            double ix = d.getX() + 52, iy = d.getY() + 56;
            g.setColor(alpha(accent, 30));
            g.fill(circle(ix, iy, 25));
            icon.paint(g, ix, iy);
            drawText(g, kicker, caps(10.5), accent.darker(), d.getX() + 90, d.getY() + 46);
            drawText(g, title, bold(24), INK, d.getX() + 90, d.getY() + 76);
        }

        /** Right-aligned row of dialog buttons; returns the bounds of the whole row. */
        Rectangle2D buttonRow(Graphics2D g, double right, double y, Object[][] specs) {
            double x = right, h = 44;
            for (int k = specs.length - 1; k >= 0; k--) {
                Object[] s = specs[k];
                double bw = (Double) s[1];
                x -= bw;
                paintButton(g, R(x, y, bw, h), (String) s[0], (Color) s[2], (Boolean) s[3], true, (Integer) s[4]);
                x -= 10;
            }
            return R(x + 10, y, right - x - 10, h - 2);
        }

        // ---------------------------------------------------------- state 2: start of turn
        void drawTurnBanner(Graphics2D g) {
            Player me = PLAYERS[sample.active];
            double w = 452, h = 84, x = CX - w / 2, y = 346;
            Shape s = rr(x, y, w, h, 20);
            shadow(g, s, 4, 34);
            g.setColor(Color.WHITE);
            g.fill(s);
            g.setColor(me.color());
            g.setStroke(new BasicStroke(2.2f));
            g.draw(s);
            token(g, x + 46, y + h / 2, 20, me, true);
            drawText(g, "TURN 14  " + DOT + "  ROUND 5", caps(10), MUTED, x + 84, y + 29);
            drawText(g, me.name() + "'s turn " + DASH + " roll the dice", bold(19), INK, x + 84, y + 55);
            drawText(g, "Press Roll Dice in the panel to move.", plain(12), MUTED, x + 84, y + 73);
            g.setColor(me.color());
            g.setStroke(stroke(3));
            double ax = x + w - 30, ay = y + h / 2;
            g.draw(line(ax - 10, ay, ax + 9, ay));
            g.draw(line(ax + 2, ay - 7, ax + 9, ay));
            g.draw(line(ax + 2, ay + 7, ax + 9, ay));
            mark("banner", R(x, y, w, h));
        }

        // ---------------------------------------------------------- state 3: purchase offer (also under state 7)
        Rectangle2D drawPurchaseDialog(Graphics2D g) {
            boolean shortOfMoney = state == ScreenState.NO_FUNDS;
            if (!shortOfMoney) backdrop(g);
            Space sp = SPACES[CITY_HALL];
            int price = sp.price(), fee = 20, cash = sample.money[sample.active];
            Color gc = GROUP[sp.group()];
            double w = 452, h = 362;
            Rectangle2D d = dialogBox(g, w, h, CY - h / 2 - (shortOfMoney ? 44 : 0));
            double x = d.getX(), y = d.getY();
            dialogHeader(g, d, gc, "PURCHASE DEVELOPMENT", sp.name(), (gg, cx, cy) -> {
                gg.setColor(gc);
                gg.fill(circle(cx, cy, 17));
                drawMiddle(gg, GROUP_LETTER[sp.group()], bold(17), Color.WHITE, cx, cy);
            });
            pill(g, "UNOWNED", caps(9.5), new Color(0xE6EBE3), INK2, x + 90 + width(bold(24), sp.name()) + 12, y + 68, 20);
            double cw = districtChip(g, sp.group(), x + 28, y + 114, GROUP_NAME[sp.group()] + " district");
            drawLeftMid(g, "Other 2 spaces owned by Player 1", plain(11.5), MUTED, x + 28 + cw + 10, y + 114);
            mark("space", R(x + 24, y + 26, w - 48, 102));

            // price vs money, then fee vs what is left
            double tw = (w - 56 - 12) / 2, th = 64, ty = y + 142;
            String[][] tiles = {
                { "PRICE", money(price), "" },
                { "YOUR MONEY", money(cash), "" },
                { "BASE FEE", money(fee), "per visit by others" },
                { shortOfMoney ? "SHORT BY" : "AFTER BUYING", money(Math.abs(cash - price)), "" } };
            for (int k = 0; k < 4; k++) {
                double tx = x + 28 + (k % 2) * (tw + 12), tyk = ty + (k / 2) * (th + 10);
                boolean bad = shortOfMoney && (k == 1 || k == 3);
                tile(g, R(tx, tyk, tw, th), bad ? alpha(NEG, 16) : TILE_BG, bad ? alpha(NEG, 120) : HAIRLINE);
                drawText(g, tiles[k][0], caps(9.5), bad ? NEG : MUTED, tx + 14, tyk + 22);
                Color vc = bad ? NEG : k == 3 ? POS : INK;
                drawText(g, tiles[k][1], bold(22), vc, tx + 14, tyk + 50);
                if (!tiles[k][2].isEmpty()) drawText(g, tiles[k][2], plain(11), MUTED, tx + 22 + width(bold(22), tiles[k][1]), tyk + 50);
            }
            mark("priceRow", R(x + 28, ty, w - 56, th));
            mark("tiles", R(x + 28, ty, w - 56, 2 * th + 10));

            Rectangle2D buttons = buttonRow(g, d.getMaxX() - 28, y + 300, new Object[][] {
                { "Decline", 120.0, new Color(0x37474F), true, -1 },
                { "Buy for " + money(price), 172.0, POS, false, IC_COIN } });
            mark("buyButtons", buttons);
            mark("dialog", d);
            return d;
        }

        // ---------------------------------------------------------- state 4: upgrade menu
        void drawUpgradeMenu(Graphics2D g) {
            backdrop(g);
            double w = 704, h = 486;
            Rectangle2D d = dialogBox(g, w, h, CY - h / 2);
            double x = d.getX(), y = d.getY();
            dialogHeader(g, d, THEME, "UPGRADE SUSTAINABLE INFRASTRUCTURE", "Upgrade menu",
                    (gg, cx, cy) -> buttonIcon(gg, IC_UP, cx, cy, THEME));
            drawRight(g, "YOUR MONEY", caps(10), MUTED, d.getMaxX() - 28, y + 46);
            drawRight(g, money(sample.money[sample.active]), bold(20), INK, d.getMaxX() - 28, y + 74);

            // left: owned assets
            double lx = x + 28, lw = 204;
            drawText(g, "YOUR ASSETS", caps(10), MUTED, lx, y + 122);
            Object[][] assets = {
                { "Titanic Belfast", 0, "Level 2 " + DOT + " green roof" },
                { "Belfast Port", 0, "Level 2 " + DOT + " drainage" },
                { "City Hall", 1, "Level 2 " + DOT + " green roof" },
                { "Taxi network", -1, "Owns 4/4 taxi ranks" } };
            for (int k = 0; k < assets.length; k++) {
                double ry = y + 134 + k * 66;
                boolean sel = k == 2;
                tile(g, R(lx, ry, lw, 58), sel ? alpha(THEME, 22) : Color.WHITE, sel ? THEME : HAIRLINE);
                if (sel) {
                    g.setColor(THEME);
                    g.setStroke(new BasicStroke(2f));
                    g.draw(rr(lx, ry, lw, 58, 12));
                }
                int grp = (Integer) assets[k][1];
                if (grp >= 0) {
                    g.setColor(GROUP[grp]);
                    g.fill(circle(lx + 24, ry + 29, 12));
                    drawMiddle(g, GROUP_LETTER[grp], bold(11.5), Color.WHITE, lx + 24, ry + 29);
                } else {
                    taxiIcon(g, lx + 24, ry + 30, 26);
                }
                drawText(g, (String) assets[k][0], bold(13), INK, lx + 46, ry + 25);
                drawText(g, (String) assets[k][2], plain(11), MUTED, lx + 46, ry + 43);
                if (sel) {
                    g.setColor(THEME);
                    g.setStroke(stroke(2.2));
                    g.draw(line(lx + lw - 20, ry + 23, lx + lw - 14, ry + 29));
                    g.draw(line(lx + lw - 20, ry + 35, lx + lw - 14, ry + 29));
                }
            }
            mark("assets", R(lx, y + 134, lw, 4 * 58 + 3 * 8));
            g.setColor(HAIRLINE);
            g.fill(R(x + 250, y + 104, 1, 300));

            // right: selected asset, level, available upgrades
            double rx = x + 268, rw = d.getMaxX() - 28 - rx;
            drawText(g, "City Hall", bold(20), INK, rx, y + 130);
            districtChip(g, 1, rx + width(bold(20), "City Hall") + 12, y + 123, GROUP_NAME[1]);
            double segW = 30, segG = 4, levelW = 4 * segW + 3 * segG, lvX = rx + rw - levelW;
            drawRight(g, "LEVEL 2 OF 4", caps(10), THEME, rx + rw, y + 118);
            for (int k = 0; k < 4; k++) {
                g.setColor(k < 2 ? THEME : new Color(0xDDE5D8));
                g.fill(rr(lvX + k * (segW + segG), y + 126, segW, 9, 9));
            }
            drawRight(g, "2 upgrade slots left", plain(10.5), MUTED, rx + rw, y + 153);
            mark("level", R(lvX, y + 106, levelW, 50));
            drawText(g, "Installed:", plain(11.5), MUTED, rx, y + 153);
            double inX = rx + width(plain(11.5), "Installed:") + 14;
            leafIcon(g, inX, y + 149, 13, new Color(0x2E9E44));
            drawText(g, "Green roof", plain(11.5), INK, inX + 11, y + 153);
            g.setColor(HAIRLINE);
            g.fill(R(rx, y + 166, rw, 1));
            drawText(g, "AVAILABLE UPGRADES", caps(10), MUTED, rx, y + 188);
            drawRight(g, "effect on your indicators", plain(10.5), MUTED, rx + rw, y + 188);

            Upgrade[] offer = { Upgrade.SOLAR, Upgrade.INSULATION, Upgrade.SUDS };
            for (int k = 0; k < offer.length; k++) {
                Upgrade u = offer[k];
                double ry = y + 198 + k * 72;
                boolean sel = k == 0;
                tile(g, R(rx, ry, rw, 64), sel ? alpha(THEME, 18) : Color.WHITE, sel ? THEME : HAIRLINE);
                if (sel) {
                    g.setColor(THEME);
                    g.setStroke(new BasicStroke(2f));
                    g.draw(rr(rx, ry, rw, 64, 12));
                }
                g.setColor(sel ? THEME : new Color(0xAAB5AC));
                g.setStroke(new BasicStroke(1.8f));
                g.draw(circle(rx + 18, ry + 32, 8));
                if (sel) g.fill(circle(rx + 18, ry + 32, 4.5));
                g.setColor(new Color(0xEEF5EA));
                g.fill(circle(rx + 48, ry + 32, 16));
                upgradeIcon(g, u, rx + 48, ry + 32, 19);
                drawText(g, u.label, bold(13.5), INK, rx + 72, ry + 27);
                drawText(g, money(u.cost), bold(12), INK, rx + 72, ry + 46);
                drawText(g, "  " + DOT + "  fee +" + money(u.fee), plain(11.5), MUTED, rx + 72 + width(bold(12), money(u.cost)), ry + 46);
                double chipW = 50, chipG = 6, chipsX = rx + rw - 14 - (3 * chipW + 2 * chipG);
                for (int e = 0; e < 3; e++) {
                    int v = u.effects[e];
                    double ex = chipsX + e * (chipW + chipG);
                    Color ec = v > 0 ? INDICATOR[e] : new Color(0xB4BDB6);
                    Shape chip = rr(ex, ry + 20, chipW, 24, 24);
                    g.setColor(v > 0 ? alpha(ec, 30) : new Color(0xF2F4F1));
                    g.fill(chip);
                    g.setColor(alpha(ec, v > 0 ? 160 : 120));
                    g.setStroke(new BasicStroke(1f));
                    g.draw(chip);
                    indicatorIcon(g, e, ex + 14, ry + 32, 11, ec);
                    drawLeftMid(g, v > 0 ? "+" + v : "0", bold(11.5), v > 0 ? ec.darker() : MUTED, ex + 25, ry + 32);
                }
                if (sel) mark("selChips", R(chipsX, ry + 20, 3 * chipW + 2 * chipG, 24));
            }
            mark("upgrades", R(rx, y + 198, rw, 208));

            drawText(g, "Upgrades also raise the fee other players pay you.", plain(11.5), MUTED, x + 28, y + 451);
            Rectangle2D buttons = buttonRow(g, d.getMaxX() - 28, y + 424, new Object[][] {
                { "Cancel", 112.0, new Color(0x37474F), true, -1 },
                { "Upgrade " + DASH + " " + money(Upgrade.SOLAR.cost), 180.0, POS, false, IC_UP } });
            mark("upgButtons", buttons);
        }

        // ---------------------------------------------------------- state 5: card drawn
        static final double CARD_W = 420, CARD_HEAD = 58;

        void drawCardDialog(Graphics2D g) {
            backdrop(g);
            double h = cardContent(null, 0, 0);
            Rectangle2D p = R(CX - CARD_W / 2, Math.round(CY - h / 2), CARD_W, h);
            Shape body = rr(p, 20);
            shadow(g, body, 6, 50);
            g.setColor(Color.WHITE);
            g.fill(body);
            Graphics2D hg = (Graphics2D) g.create();
            hg.clip(body);
            hg.setColor(CLIMATE);
            hg.fill(R(p.getX(), p.getY(), CARD_W, CARD_HEAD));
            hg.dispose();
            g.setColor(CLIMATE);
            g.setStroke(new BasicStroke(2f));
            g.draw(body);
            cardContent(g, p.getX(), p.getY());
            mark("card", p);
        }

        /** Lays out (and, when g != null, draws) the card content. Returns the total height. */
        double cardContent(Graphics2D g, double x, double y0) {
            double y = y0, ix = x + 20, iw = CARD_W - 40;
            if (g != null) {
                stormIcon(g, ix + 18, y + 31, 36, Color.WHITE, new Color(0xFFC93C));
                drawText(g, "CLIMATE EVENT", caps(10.5), new Color(255, 255, 255, 205), ix + 48, y + 24);
                drawText(g, "Flash Flooding", bold(22), Color.WHITE, ix + 48, y + 47);
                drawRight(g, "Card 3 of 12", plain(10.5), new Color(255, 255, 255, 190), x + CARD_W - 18, y + 24);
                mark("cardHead", R(x, y, CARD_W, CARD_HEAD));
            }
            y += CARD_HEAD + 14;

            Font ef = bold(13.5);
            List<String> eff = wrap(CARD_EFFECT, ef, iw - 28);
            double boxH = 21 + 19 + (eff.size() - 1) * 18 + 11;
            if (g != null) {
                Shape box = rr(ix, y, iw, boxH, 12);
                g.setColor(alpha(CLIMATE, 24));
                g.fill(box);
                Graphics2D bg = (Graphics2D) g.create();
                bg.clip(box);
                bg.setColor(CLIMATE);
                bg.fill(R(ix, y, 4, boxH));
                bg.dispose();
                drawText(g, "EFFECT", caps(10), CLIMATE, ix + 14, y + 21);
                drawLines(g, eff, ef, INK, ix + 14, y + 40, 18);
                mark("cardEffect", R(ix, y, iw, boxH));
            }
            y += boxH + 10;

            Font nf = bold(12);
            List<String> note = wrap(CARD_REDUCED, nf, iw - 46);
            double noteH = 14 + note.size() * 16 + 4;
            if (g != null) {
                tile(g, R(ix, y, iw, noteH), alpha(POS, 24), alpha(POS, 140));
                g.setColor(Color.WHITE);
                g.fill(circle(ix + 20, y + noteH / 2, 11));
                dropIcon(g, ix + 20, y + noteH / 2, 15, new Color(0x1E88E5));
                drawLines(g, note, nf, POS.darker(), ix + 40, y + 9 + 13, 16);
                mark("cardNote", R(ix, y, iw, noteH));
            }
            y += noteH + 14;

            Font wf = plain(12.5);
            List<String> why = wrap(CARD_WHY, wf, iw);
            if (g != null) {
                drawText(g, "REAL-WORLD LINK  " + DOT + "  BELFAST", caps(10), THEME, ix, y + 10);
                drawLines(g, why, wf, INK2, ix, y + 28, 17);
                mark("cardWhy", R(ix, y - 2, iw, 28 + (why.size() - 1) * 17 + 6));
            }
            y += 28 + (why.size() - 1) * 17 + 18;

            if (g != null) {
                sdgChip(g, ix, y + 17);
                Rectangle2D ok = R(x + CARD_W - 20 - 100, y, 100, 36);
                paintButton(g, ok, "OK", THEME, false, true, -1);
                mark("cardOk", ok);
            }
            y += 36 + 16;
            return y - y0;
        }

        // ---------------------------------------------------------- state 6: fee owed
        void drawFeeDialog(Graphics2D g) {
            backdrop(g);
            Player owner = PLAYERS[sample.owner[BELFAST_PORT]];
            String msg = "You landed on Belfast Port (owned by " + owner.name() + "). Fee: " + GBP + "60.";
            Font mf = plain(13.5);
            double w = 432;
            List<String> lines = wrap(msg, mf, w - 56);
            double h = 102 + lines.size() * 19 + 14 + 40 + 12 + 104 + 18 + 42 + 20;
            Rectangle2D d = dialogBox(g, w, h, CY - h / 2);
            double x = d.getX(), y = d.getY(), iw = w - 56, ix = x + 28;
            dialogHeader(g, d, NEG, "FEE OWED", "Belfast Port", (gg, cx, cy) -> token(gg, cx, cy, 14, owner, false));
            double ty = drawLines(g, lines, mf, INK, ix, y + 120, 19);

            // owner row
            double oy = ty - 5;
            tile(g, R(ix, oy, iw, 40), alpha(owner.color(), 18), alpha(owner.color(), 90));
            token(g, ix + 22, oy + 20, 11, owner, false);
            drawLeftMid(g, "Owner: " + owner.name(), bold(13), INK, ix + 42, oy + 20);
            double ux = ix + iw - 14;
            for (Upgrade u : sample.ups[BELFAST_PORT]) {
                upgradeIcon(g, u, ux - 9, oy + 20, 16);
                ux -= 24;
            }
            drawRight(g, "2 upgrades", plain(11.5), MUTED, ux - 4, oy + 24);
            mark("owner", R(ix, oy, iw, 40));

            // fee breakdown
            double by = oy + 52;
            tile(g, R(ix, by, iw, 104), TILE_BG, HAIRLINE);
            String[][] rows = {
                { "Base fee", money(30) },
                { "Upgrades (solar panels, green roof)", "+" + money(30) } };
            for (int k = 0; k < rows.length; k++) {
                drawText(g, rows[k][0], plain(12.5), INK2, ix + 16, by + 26 + k * 26);
                drawRight(g, rows[k][1], plain(12.5), INK, ix + iw - 16, by + 26 + k * 26);
            }
            g.setColor(HAIRLINE);
            g.fill(R(ix + 16, by + 64, iw - 32, 1));
            drawText(g, "Total fee paid to " + owner.name(), bold(13), INK, ix + 16, by + 88);
            drawRight(g, money(60), bold(15), NEG, ix + iw - 16, by + 88);
            mark("breakdown", R(ix, by, iw, 104));

            double fy = by + 104 + 18;
            drawText(g, "Your money", plain(11.5), MUTED, ix, fy + 15);
            drawText(g, money(1240) + "  " + ARROW + "  " + money(sample.money[sample.active]), bold(14), INK, ix, fy + 34);
            paintButton(g, R(d.getMaxX() - 28 - 100, fy, 100, 42), "OK", THEME, false, true, -1);
        }

        // ---------------------------------------------------------- state 7: insufficient funds
        void drawInsufficientFunds(Graphics2D g) {
            backdrop(g);
            Rectangle2D d = drawPurchaseDialog(g);
            int price = SPACES[CITY_HALL].price(), cash = sample.money[sample.active];
            String body = "This purchase can't be made. Nothing has changed. You need " + money(price)
                    + " but have " + money(cash) + ".";
            double w = 388;
            List<String> lines = wrap(body, plain(12.5), w - 62 - 24);
            double h = 48 + lines.size() * 18 + 12 + 38 + 18;
            Rectangle2D e = R(CX - w / 2, d.getY() + 290, w, h);
            Shape s = rr(e, 18);
            shadow(g, s, 6, 60);
            g.setColor(Color.WHITE);
            g.fill(s);
            g.setColor(NEG);
            g.setStroke(new BasicStroke(2.2f));
            g.draw(s);
            g.setColor(NEG);
            g.fill(circle(e.getX() + 34, e.getY() + 38, 15));
            drawMiddle(g, "!", bold(18), Color.WHITE, e.getX() + 34, e.getY() + 38);
            drawText(g, "Not enough money", bold(16), NEG.darker(), e.getX() + 62, e.getY() + 43);
            drawLines(g, lines, plain(12.5), INK, e.getX() + 62, e.getY() + 66, 18);
            paintButton(g, R(e.getMaxX() - 22 - 96, e.getMaxY() - 18 - 38, 96, 38), "OK", NEG, false, true, -1);
            mark("error", e);
        }

        // ---------------------------------------------------------- state 8: Carbon Levy
        void drawCarbonLevyDialog(Graphics2D g) {
            backdrop(g);
            double w = 448, iw = w - 56;
            List<String> text = wrap(LEVY_TEXT, plain(13), iw);
            List<String> why = wrap(LEVY_WHY, plain(12), iw - 28);
            List<String> debt = wrap("Money may go below " + GBP + "0. Any debt left at the end counts against your final score.", plain(11.5), iw - 24);
            double whyH = 30 + why.size() * 16 + 8;
            double h = 102 + text.size() * 19 + 6 + whyH + 12 + 58 + 12 + debt.size() * 16 + 14 + 42 + 20;
            Rectangle2D d = dialogBox(g, w, h, CY - h / 2);
            double x = d.getX(), y = d.getY(), ix = x + 28;
            dialogHeader(g, d, LEVY, "SPECIAL SPACE", "Carbon Levy", (gg, cx, cy) -> factoryIcon(gg, cx, cy + 3, 30));
            double ty = drawLines(g, text, plain(13), INK, ix, y + 120, 19);

            double wy = ty - 7;
            tile(g, R(ix, wy, iw, whyH), alpha(SDG13, 18), alpha(SDG13, 110));
            drawText(g, "REAL-WORLD LINK  " + DOT + "  CARBON PRICING", caps(10), THEME, ix + 14, wy + 21);
            drawLines(g, why, plain(12), INK2, ix + 14, wy + 40, 16);
            mark("explain", R(ix, y + 104, iw, wy + whyH - y - 104));

            double ey = wy + whyH + 12;
            tile(g, R(ix, ey, iw, 58), alpha(NEG, 14), alpha(NEG, 110));
            drawText(g, "YOU PAY", caps(9.5), NEG, ix + 16, ey + 22);
            drawText(g, money(100), bold(22), NEG, ix + 16, ey + 47);
            drawRight(g, "Your money", plain(11.5), MUTED, ix + iw - 16, ey + 23);
            drawRight(g, money(1240) + "  " + ARROW + "  " + money(sample.money[sample.active]), bold(14), INK, ix + iw - 16, ey + 44);
            mark("levyEffect", R(ix, ey, iw, 58));

            double ny = ey + 58 + 12;
            infoIcon(g, ix + 8, ny + 8, 8, MUTED);
            drawLines(g, debt, plain(11.5), MUTED, ix + 24, ny + 12, 16);
            mark("debt", R(ix, ny, iw, debt.size() * 16));
            paintButton(g, R(d.getMaxX() - 28 - 100, d.getMaxY() - 20 - 42, 100, 42), "OK", THEME, false, true, -1);
        }

        // ---------------------------------------------------------- state 1: game setup (full screen)
        static final Color[] TOKEN_CHOICES = { new Color(0xD62828), new Color(0x6A3FB5), new Color(0x00897B),
            new Color(0xEF6C00), new Color(0x1565C0), new Color(0xAD1457) };

        void drawSetupScreen(Graphics2D g) {
            globe(g, 250, 700, 250, alpha(THEME, 16));

            // left: title, mini board, features
            double lx = 64;
            Font tf = bold(42);
            leafIcon(g, lx + 15, 110, 30, SDG13);
            drawText(g, "Belfast ", tf, INK, lx + 38, 124);
            drawText(g, "Greenopoly", tf, THEME, lx + 38 + width(tf, "Belfast "), 124);
            drawText(g, "A climate-action board game set in Belfast", plain(17), INK2, lx, 162);
            drawText(g, "for 2" + DASH + "4 players or groups sharing one computer", plain(14), MUTED, lx, 186);
            sdgChip(g, lx, 214);
            miniBoard(g, lx, 248, 208);
            String[] feats = { "Buy and develop famous Belfast places",
                "Add solar panels, green roofs, insulation and drainage",
                "Face climate events backed by real-world facts" };
            for (int k = 0; k < 3; k++) {
                double fy = 262 + k * 66, icx = lx + 238;
                g.setColor(Color.WHITE);
                g.fill(circle(icx, fy + 12, 17));
                switch (k) {
                    case 0 -> { g.setColor(GROUP[1]); g.fill(circle(icx, fy + 12, 10)); drawMiddle(g, "B", bold(11), Color.WHITE, icx, fy + 12); }
                    case 1 -> solarIcon(g, icx, fy + 12, 20);
                    default -> stormIcon(g, icx, fy + 12, 24, CLIMATE, new Color(0xF2A900));
                }
                drawLines(g, wrap(feats[k], plain(13.5), 200), plain(13.5), INK2, icx + 28, fy + 8, 18);
            }
            if (!annotations) paintHowToWin(g, R(64, 516, 476, 228));

            // right: setup form
            Rectangle2D card = R(584, 48, 632, 704);
            panelCard(g, card);
            double x = card.getX() + 28, right = card.getMaxX() - 28;
            drawText(g, "NEW GAME", caps(11), THEME, x, 92);
            drawText(g, "Game setup", bold(28), INK, x, 126);
            drawText(g, "Choose who is playing. Everyone shares this computer and takes turns.", plain(13), MUTED, x, 152);
            g.setColor(HAIRLINE);
            g.fill(R(x, 172, right - x, 1));

            drawText(g, "Number of players", bold(14), INK, x, 204);
            drawText(g, "2 to 4", plain(12), MUTED, x, 222);
            Rectangle2D control = R(x, 236, 204, 44);
            g.setColor(Color.WHITE);
            g.fill(rr(control, 12));
            g.setColor(new Color(0xC3CCBF));
            g.setStroke(new BasicStroke(1.2f));
            g.draw(rr(control, 12));
            for (int k = 0; k < 3; k++) {
                Rectangle2D seg = R(x + k * 68, 236, 68, 44);
                boolean sel = k == 1; // 3 players selected
                if (sel) {
                    g.setColor(THEME);
                    g.fill(rr(grow(seg, -3), 10));
                }
                drawMiddle(g, String.valueOf(k + 2), bold(17), sel ? Color.WHITE : INK2, seg.getCenterX(), seg.getCenterY());
            }
            mark("count", control);

            double gx = x + 290;
            drawText(g, "Play as groups", bold(14), INK, gx, 204);
            drawText(g, "Let small teams share one token", plain(12), MUTED, gx, 222);
            Rectangle2D tog = R(right - 56, 244, 56, 30);
            g.setColor(new Color(0xC9D1C5));
            g.fill(rr(tog, 30));
            g.setColor(Color.WHITE);
            g.fill(circle(tog.getX() + 15, tog.getCenterY(), 11.5));
            drawRight(g, "Off", bold(13), MUTED, tog.getX() - 10, tog.getCenterY() + 5);
            mark("groups", tog);
            g.setColor(HAIRLINE);
            g.fill(R(x, 300, right - x, 1));

            drawText(g, "Players", bold(14), INK, x, 330);
            drawText(g, "Type a name and pick a token colour. Each token also shows its player number.", plain(12), MUTED, x, 350);
            for (int k = 0; k < 4; k++) {
                double ry = 368 + k * 66, cy = ry + 27;
                boolean on = k < 3;
                if (on) token(g, x + 22, cy, 18, PLAYERS[k], false);
                else {
                    g.setColor(new Color(0xB9C2B5));
                    g.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 1, new float[] { 4, 4 }, 0));
                    g.draw(circle(x + 22, cy, 18));
                    drawMiddle(g, "P4", bold(13), new Color(0xA4AEA1), x + 22, cy);
                }
                Rectangle2D field = R(x + 54, ry + 7, 250, 40);
                g.setColor(on ? Color.WHITE : new Color(0xF1F3EF));
                g.fill(rr(field, 10));
                g.setColor(k == 0 ? THEME : new Color(0xC6CFC2));
                g.setStroke(new BasicStroke(k == 0 ? 2f : 1.2f));
                g.draw(rr(field, 10));
                String name = on ? PLAYERS[k].name() : "Add a 4th player (choose 4 above)";
                drawLeftMid(g, name, on ? plain(14) : plain(12.5), on ? INK : new Color(0x9AA49A), field.getX() + 14, field.getCenterY());
                if (k == 0) {
                    g.setColor(INK);
                    g.fill(R(field.getX() + 16 + width(plain(14), name), field.getY() + 10, 1.4, 20));
                }
                for (int c = 0; c < TOKEN_CHOICES.length; c++) {
                    double sx = x + 336 + c * 34;
                    boolean chosen = on && c == k, taken = on && c < 3 && c != k;
                    Color col = !on ? new Color(0xD5DBD2) : taken ? alpha(TOKEN_CHOICES[c], 70) : TOKEN_CHOICES[c];
                    if (chosen) {
                        g.setColor(INK);
                        g.setStroke(new BasicStroke(2f));
                        g.draw(circle(sx, cy, 15.5));
                    }
                    g.setColor(col);
                    g.fill(circle(sx, cy, 12));
                    if (chosen) checkMark(g, sx, cy, 12, Color.WHITE);
                }
                if (k == 1) mark("swatches", R(x + 336 - 16, ry, 5 * 34 + 32, 54));
            }
            drawText(g, "Faded colours are already taken by another player.", plain(11.5), MUTED, x, 642);

            g.setColor(HAIRLINE);
            g.fill(R(x, 662, right - x, 1));
            paintButton(g, R(x, 682, 150, 48), "How to play", new Color(0x37474F), true, true, -1);
            Rectangle2D start = R(right - 210, 682, 210, 48);
            paintButton(g, start, "Start Game", THEME, false, true, IC_ARROW);
            mark("start", start);
        }

        void miniBoard(Graphics2D g, double x, double y, double size) {
            double c = size / 7;
            shadow(g, R(x, y, size, size), 2, 18);
            g.setColor(BOARD_BG);
            g.fill(R(x, y, size, size));
            g.setColor(CENTRE_BG);
            g.fill(R(x + c, y + c, size - 2 * c, size - 2 * c));
            for (int i = 0; i < 24; i++) {
                int col, row;
                if (i <= 6) { col = 6 - i; row = 6; }
                else if (i <= 12) { col = 0; row = 12 - i; }
                else if (i <= 18) { col = i - 12; row = 0; }
                else { col = 6; row = i - 18; }
                Rectangle2D r = R(x + col * c, y + row * c, c, c);
                Space s = SPACES[i];
                Color fill = switch (s.kind()) {
                    case CORNER -> new Color(0xDBEED3);
                    case CLIMATE -> new Color(0xD3DEF0);
                    case COMMUNITY -> new Color(0xF8D9CC);
                    case TRANSPORT -> new Color(0xE6E9EC);
                    default -> Color.WHITE;
                };
                g.setColor(fill);
                g.fill(r);
                if (s.kind() == Kind.DEV) {
                    g.setColor(GROUP[s.group()]);
                    g.fill(R(r.getX() + 3, r.getY() + 3, c - 6, c * 0.28));
                }
                g.setColor(GRID);
                g.setStroke(new BasicStroke(0.8f));
                g.draw(r);
            }
            g.setStroke(new BasicStroke(1.6f));
            g.draw(R(x, y, size, size));
            leafIcon(g, x + size / 2, y + size / 2, 44, alpha(SDG13, 150));
            token(g, x + 4.5 * c, y + 6.5 * c, 8, PLAYERS[0], false);
            token(g, x + 0.5 * c, y + 2.5 * c, 8, PLAYERS[1], false);
            token(g, x + 6.5 * c, y + 1.5 * c, 8, PLAYERS[2], false);
        }

        void paintHowToWin(Graphics2D g, Rectangle2D r) {
            panelCard(g, r);
            double x = r.getX() + 20, y = r.getY();
            trophyIcon(g, x + 12, y + 30, 22, GOLD);
            drawText(g, "How to win", bold(15), INK, x + 32, y + 36);
            String t = "Build up money AND your three environmental scores. At the end, carbon impact, "
                    + "sustainability and resilience count double, so the greenest city usually wins.";
            double ty = drawLines(g, wrap(t, plain(13), r.getWidth() - 40), plain(13), INK2, x, y + 64, 19);
            double px = x;
            for (int k = 0; k < 3; k++) {
                Font f = bold(11.5);
                double pw = width(f, INDICATOR_NAME[k]) + 40;
                Shape p = rr(px, ty + 8, pw, 28, 28);
                g.setColor(alpha(INDICATOR[k], 30));
                g.fill(p);
                indicatorIcon(g, k, px + 16, ty + 22, 12, INDICATOR[k]);
                drawLeftMid(g, INDICATOR_NAME[k], f, INDICATOR[k].darker(), px + 28, ty + 22);
                px += pw + 8;
            }
        }

        // ---------------------------------------------------------- state 9: results (full screen)
        void drawResultsScreen(Graphics2D g) {
            globe(g, 1150, 760, 230, alpha(THEME, 14));
            int[][] ranked = FINAL.clone();
            Arrays.sort(ranked, (p, q) -> finalScore(q) - finalScore(p));
            Player winner = PLAYERS[ranked[0][0]];

            // header
            g.setColor(new Color(0xFFF0C2));
            g.fill(circle(82, 84, 34));
            trophyIcon(g, 82, 84, 40, GOLD);
            drawText(g, "GAME OVER  " + DOT + "  12 ROUNDS PLAYED", caps(11), MUTED, 132, 64);
            Font tf = bold(34);
            drawText(g, winner.name(), tf, winner.color().darker(), 132, 102);
            drawText(g, " wins!", tf, INK, 132 + width(tf, winner.name()), 102);
            drawText(g, "Final results " + DOT + " Belfast Greenopoly", plain(13.5), MUTED, 132, 128);
            paintButton(g, R(1232 - 180, 58, 180, 48), "Play Again", THEME, false, true, IC_REPLAY);
            paintButton(g, R(1232 - 180 - 12 - 120, 58, 120, 48), "Quit", new Color(0x37474F), true, true, -1);

            // ranked table
            Rectangle2D t = R(48, 156, 800, 284);
            panelCard(g, t);
            double tx = t.getX();
            double rankX = tx + 40, nameX = tx + 76, moneyR = tx + 324, finalR = tx + 776;
            double[] indX = { tx + 424, tx + 536, tx + 642 };
            double hy = t.getY() + 30;
            drawText(g, "Rank", bold(11.5), MUTED, rankX - 14, hy);
            drawText(g, "Player", bold(11.5), MUTED, nameX, hy);
            drawRight(g, "Money", bold(11.5), MUTED, moneyR, hy);
            String[] heads = { "Carbon impact", "Sustainability", "Resilience" };
            for (int k = 0; k < 3; k++) {
                drawCentered(g, heads[k], bold(11.5), MUTED, indX[k], hy);
                g.setColor(INDICATOR[k]);
                g.fill(rr(indX[k] - 18, hy + 6, 36, 3, 3));
            }
            drawRight(g, "Final score", bold(11.5), MUTED, finalR, hy);
            mark("indHead", R(indX[0] - 50, t.getY() + 12, indX[2] - indX[0] + 100, 30));
            mark("scoreHead", R(finalR - 70, t.getY() + 12, 70, 30));
            g.setColor(HAIRLINE);
            g.fill(R(tx + 16, t.getY() + 46, t.getWidth() - 32, 1));

            Color[] medal = { GOLD, new Color(0x9EA7AD), new Color(0xB87333) };
            for (int k = 0; k < ranked.length; k++) {
                int[] r = ranked[k];
                Player p = PLAYERS[r[0]];
                double ry = t.getY() + 52 + k * 66, cy = ry + 31;
                if (k == 0) {
                    tile(g, R(tx + 10, ry, t.getWidth() - 20, 62), new Color(0xFFF6DA), new Color(0xE9C86A));
                    g.setColor(GOLD);
                    g.fill(rr(tx + 10, ry, 5, 62, 4));
                    mark("winner", R(tx + 10, ry, t.getWidth() - 20, 62));
                }
                g.setColor(medal[k]);
                g.fill(circle(rankX, cy, 15));
                drawMiddle(g, String.valueOf(k + 1), bold(15), Color.WHITE, rankX, cy);
                if (k == 1) mark("rank2", R(rankX - 15, cy - 15, 30, 30));
                token(g, nameX + 14, cy, 13, p, false);
                drawLeftMid(g, p.name(), bold(15), INK, nameX + 36, cy);
                if (k == 0) {
                    double px = nameX + 36 + width(bold(15), p.name()) + 10;
                    pill(g, "WINNER", caps(9), GOLD, Color.WHITE, px, cy, 18);
                }
                drawLeftMid(g, money(r[1]), plain(14), INK, moneyR - width(plain(14), money(r[1])), cy);
                for (int e = 0; e < 3; e++) {
                    int v = r[2 + e];
                    drawMiddle(g, String.valueOf(v), bold(16), INDICATOR[e].darker(), indX[e], cy - 6);
                    g.setColor(TRACK);
                    g.fill(rr(indX[e] - 26, cy + 9, 52, 5, 5));
                    g.setColor(INDICATOR[e]);
                    g.fill(rr(indX[e] - 26, cy + 9, 52 * v / 100.0, 5, 5));
                }
                drawLeftMid(g, String.valueOf(finalScore(r)), bold(22), k == 0 ? GOLD.darker() : THEME, finalR - width(bold(22), String.valueOf(finalScore(r))), cy);
            }
            infoIcon(g, tx + 26, t.getMaxY() - 26, 8, MUTED);
            drawText(g, "Final score = 2 " + TIMES + " (carbon impact + sustainability + resilience) + money " + DOT + " 1 point per " + GBP + "100",
                    plain(12), MUTED, tx + 42, t.getMaxY() - 22);

            // the key message
            Rectangle2D note = R(48, 456, 800, 60);
            tile(g, note, alpha(SDG13, 22), alpha(SDG13, 130));
            leafIcon(g, note.getX() + 30, note.getCenterY(), 22, SDG13);
            drawText(g, "Environmental performance counts more than money.", bold(14), THEME, note.getX() + 54, note.getY() + 26);
            drawText(g, "Player 1 earned the most money but finished last; Player 2 won with the strongest indicators.",
                    plain(12.5), INK2, note.getX() + 54, note.getY() + 45);

            // indicator chart
            drawIndicatorChart(g, R(872, 156, 360, 588));
            if (!annotations) paintAwards(g, R(48, 532, 800, 212));
        }

        void drawIndicatorChart(Graphics2D g, Rectangle2D c) {
            panelCard(g, c);
            double x = c.getX(), y = c.getY();
            drawText(g, "Environmental indicators", bold(15), INK, x + 20, y + 32);
            drawText(g, "Final scores out of 100", plain(12), MUTED, x + 20, y + 52);
            double px = x + 52, pw = c.getWidth() - 72, top = y + 86, base = y + 470, ph = base - top;
            for (int v = 0; v <= 100; v += 25) {
                double gy = base - ph * v / 100.0;
                g.setColor(v == 0 ? new Color(0xAAB5AC) : new Color(0xE6EBE3));
                g.fill(R(px, gy, pw, 1));
                drawRight(g, String.valueOf(v), plain(10.5), MUTED, px - 8, gy + 4);
            }
            double gw = pw / 3, bw = 22, bg = 6;
            for (int p = 0; p < 3; p++) {
                int[] r = FINAL[p];
                double gx = px + p * gw + (gw - (3 * bw + 2 * bg)) / 2;
                for (int e = 0; e < 3; e++) {
                    int v = r[2 + e];
                    double bh = ph * v / 100.0, bx = gx + e * (bw + bg);
                    g.setColor(INDICATOR[e]);
                    g.fill(rr(bx, base - bh, bw, bh + 4, 6));
                    g.setColor(CENTRE_BG);
                    g.fill(R(bx, base, bw, 4));
                    drawCentered(g, String.valueOf(v), bold(10), INDICATOR[e].darker(), bx + bw / 2, base - bh - 5);
                }
                double lx = px + p * gw + gw / 2;
                token(g, lx - 30, base + 24, 9, PLAYERS[r[0]], false);
                drawLeftMid(g, PLAYERS[r[0]].name(), bold(11.5), INK, lx - 17, base + 24);
            }
            double ly = c.getMaxY() - 42, lx = x + 20;
            for (int e = 0; e < 3; e++) {
                g.setColor(INDICATOR[e]);
                g.fill(rr(lx, ly - 6, 12, 12, 4));
                drawLeftMid(g, INDICATOR_NAME[e].replace("Climate r", "R"), plain(11.5), INK2, lx + 17, ly);
                lx += 17 + width(plain(11.5), INDICATOR_NAME[e].replace("Climate r", "R")) + 18;
            }
        }

        void paintAwards(Graphics2D g, Rectangle2D r) {
            panelCard(g, r);
            drawText(g, "Awards", bold(15), INK, r.getX() + 20, r.getY() + 32);
            drawText(g, "Talk about it: which choices helped each player's city most?", plain(12), MUTED, r.getX() + 90, r.getY() + 32);
            Object[][] awards = {
                { "Best carbon impact", 1, "74 / 100", 0 },
                { "Most sustainable", 2, "72 / 100", 1 },
                { "Most climate-resilient", 1, "80 / 100", 2 },
                { "Most money", 0, money(2140), -1 } };
            double tw = (r.getWidth() - 40 - 3 * 12) / 4;
            for (int k = 0; k < 4; k++) {
                double ax = r.getX() + 20 + k * (tw + 12), ay = r.getY() + 52;
                tile(g, R(ax, ay, tw, 138), TILE_BG, HAIRLINE);
                int e = (Integer) awards[k][3];
                if (e >= 0) indicatorIcon(g, e, ax + 24, ay + 26, 18, INDICATOR[e]);
                else buttonIcon(g, IC_COIN, ax + 24, ay + 26, GOLD);
                drawText(g, (String) awards[k][0], bold(12.5), INK, ax + 16, ay + 66);
                Player p = PLAYERS[(Integer) awards[k][1]];
                token(g, ax + 26, ay + 100, 10, p, false);
                drawLeftMid(g, p.name(), plain(12.5), INK2, ax + 42, ay + 100);
                drawText(g, (String) awards[k][2], bold(13), e >= 0 ? INDICATOR[e].darker() : GOLD.darker(), ax + 16, ay + 128);
            }
        }

        // ---------------------------------------------------------- annotations (key A)
        record Callout(int n, Point2D c, Point2D... targets) { }

        static Point2D P(double x, double y) { return new Point2D.Double(x, y); }

        Point2D shift(Point2D p, double dx, double dy) { return P(p.getX() + dx, p.getY() + dy); }

        /** Each state's own numbered callouts, built from the element bounds recorded while painting. */
        List<Callout> callouts() {
            List<Callout> c = new ArrayList<>();
            switch (state) {
                case SETUP -> {
                    Point2D count = at("count", 0, 0.5);
                    c.add(new Callout(1, shift(count, -48, 0), count));
                    c.add(new Callout(2, P(1244, at("groups", 1, 0.5).getY()), at("groups", 1, 0.5)));
                    c.add(new Callout(3, P(1244, at("swatches", 1, 0.5).getY()), at("swatches", 1, 0.5)));
                    c.add(new Callout(4, P(1244, at("start", 1, 0.5).getY()), at("start", 1, 0.5)));
                }
                case ROLL -> {
                    Point2D banner = at("banner", 0, 0.5);
                    c.add(new Callout(1, shift(banner, -26, 0), shift(banner, 4, 0)));
                    Point2D roll = at("roll", 0, 0.5);
                    c.add(new Callout(2, P(782, roll.getY()), shift(roll, -4, 0)));
                    c.add(new Callout(3, P(782, at("bars", 0, 0.55).getY()), at("bars", 0, 0.55)));
                }
                case PURCHASE -> {
                    Rectangle2D d = marks.get("dialog");
                    Point2D sp = at("space", 0, 0.3);
                    Rectangle2D hall = cell(CITY_HALL);
                    c.add(new Callout(1, P(126, hall.getMaxY() + 34), shift(sp, 6, 0), P(hall.getMaxX() - 34, hall.getMaxY() - 5)));
                    c.add(new Callout(2, P(d.getMaxX() + 34, at("priceRow", 1, 0.5).getY()), at("priceRow", 1, 0.5)));
                    c.add(new Callout(3, P(d.getMaxX() + 34, at("buyButtons", 1, 0.5).getY()), at("buyButtons", 1, 0.5)));
                }
                case UPGRADE -> {
                    Point2D assets = at("assets", 0, 0.5);
                    c.add(new Callout(1, P(22, assets.getY()), shift(assets, 2, 0)));
                    c.add(new Callout(2, P(782, at("selChips", 1, 0.5).getY()), at("selChips", 1, 0.5)));
                    c.add(new Callout(3, P(782, at("level", 1, 0.4).getY()), at("level", 1, 0.4)));
                    c.add(new Callout(4, P(782, at("upgButtons", 1, 0.5).getY()), at("upgButtons", 1, 0.5)));
                }
                case CARD -> {
                    Rectangle2D p = marks.get("card");
                    double lx = p.getX() - 22, rx = p.getMaxX() + 22;
                    c.add(new Callout(1, P(lx, at("cardHead", 0, 0.5).getY()), at("cardHead", 0.04, 0.5), at("cardEffect", 0.02, 0.5)));
                    c.add(new Callout(2, P(lx, at("cardWhy", 0, 0.5).getY()), at("cardWhy", 0, 0.5)));
                    c.add(new Callout(3, P(rx, at("cardNote", 1, 0.5).getY()), at("cardNote", 1, 0.5)));
                    c.add(new Callout(4, P(rx, at("cardOk", 1, 0.5).getY()), at("cardOk", 1, 0.5)));
                }
                case FEE -> {
                    Point2D owner = at("owner", 0, 0.5), br = at("breakdown", 1, 0.5);
                    c.add(new Callout(1, shift(owner, -50, 0), owner));
                    c.add(new Callout(2, shift(br, 50, 0), br));
                    c.add(new Callout(3, P(at("moneyGap", 0.5, 0).getX(), 71), at("delta", 0, 0.5)));
                }
                case NO_FUNDS -> {
                    Point2D err = at("error", 0, 0.4);
                    c.add(new Callout(1, shift(err, -26, 0), shift(err, 4, 0)));
                    c.add(new Callout(2, P(at("moneyGap", 0.5, 0).getX(), 71), at("delta", 0, 0.5)));
                }
                case CARBON_LEVY -> {
                    Point2D ex = at("explain", 0, 0.5), ef = at("levyEffect", 1, 0.5);
                    c.add(new Callout(1, shift(ex, -50, 0), ex));
                    c.add(new Callout(2, shift(ef, 50, 0), ef));
                }
                case RESULTS -> {
                    Point2D rank = at("rank2", 0, 0.5), win = at("winner", 0, 0.5);
                    c.add(new Callout(1, P(24, rank.getY()), rank));
                    Rectangle2D ih = marks.get("indHead");
                    c.add(new Callout(2, P(ih.getCenterX(), ih.getY() - 24), P(ih.getX() + 50, ih.getY() + 4),
                            P(ih.getCenterX(), ih.getY() + 4), P(ih.getMaxX() - 50, ih.getY() + 4)));
                    Point2D sh = at("scoreHead", 0.55, 0);
                    c.add(new Callout(3, P(sh.getX(), sh.getY() - 24), shift(sh, 0, 4)));
                    c.add(new Callout(4, P(24, win.getY()), shift(win, 3, 0)));
                }
            }
            return c;
        }

        Rectangle2D legendSlot() {
            return switch (state) {
                case SETUP -> R(64, 516, 476, 228);
                case RESULTS -> R(48, 532, 800, 212);
                default -> PANEL_SLOT;
            };
        }

        void paintAnnotations(Graphics2D g) {
            List<Callout> cs = callouts();
            for (Callout c : cs)
                for (Point2D t : c.targets()) leader(g, c.c(), t);
            for (Callout c : cs) badge(g, c.n(), c.c().getX(), c.c().getY(), 14);
            paintLegend(g, legendSlot(), legendFor(state));
        }

        static void leader(Graphics2D g, Point2D c, Point2D t) {
            double dx = t.getX() - c.getX(), dy = t.getY() - c.getY(), d = Math.hypot(dx, dy);
            Line2D l = line(c.getX() + dx / d * 13, c.getY() + dy / d * 13, t.getX(), t.getY());
            g.setColor(new Color(255, 255, 255, 235));
            g.setStroke(stroke(4.6));
            g.draw(l);
            g.setColor(CALLOUT_INK);
            g.setStroke(stroke(1.7));
            g.draw(l);
            g.setColor(Color.WHITE);
            g.fill(circle(t.getX(), t.getY(), 4.6));
            g.setColor(CALLOUT_INK);
            g.fill(circle(t.getX(), t.getY(), 3));
        }

        static void badge(Graphics2D g, int n, double cx, double cy, double r) {
            g.setColor(new Color(0, 0, 0, 70));
            g.fill(circle(cx + 0.8, cy + 1.6, r + 0.5));
            g.setColor(CALLOUT);
            g.fill(circle(cx, cy, r));
            g.setColor(CALLOUT_INK);
            g.setStroke(new BasicStroke((float) Math.max(1.4, r / 7)));
            g.draw(circle(cx, cy, r));
            drawMiddle(g, String.valueOf(n), bold(n >= 10 ? r * 0.9 : r * 1.05), CALLOUT_INK, cx, cy);
        }

        /** Legend box sized to its entries, in one or two columns depending on the slot width. */
        void paintLegend(Graphics2D g, Rectangle2D slot, String[][] entries) {
            int cols = slot.getWidth() > 600 ? 2 : 1, rows = (entries.length + cols - 1) / cols;
            double rowH = 42, h = Math.min(slot.getHeight(), 50 + rows * rowH + 8);
            double x = slot.getX(), y = slot.getY(), w = slot.getWidth();
            Shape s = rr(x, y, w, h, 14);
            shadow(g, s, 2, 16);
            g.setColor(Color.WHITE);
            g.fill(s);
            g.setColor(CALLOUT_INK);
            g.setStroke(new BasicStroke(1.6f));
            g.draw(s);
            drawText(g, "Annotation key", bold(13.5), INK, x + 16, y + 26);
            drawRight(g, state.label(), plain(11), MUTED, x + w - 16, y + 26);
            double colW = (w - 32) / cols;
            for (int k = 0; k < entries.length; k++) {
                double ex = x + 16 + (k / rows) * colW, ey = y + 44 + (k % rows) * rowH;
                badge(g, k + 1, ex + 11, ey + 14, 11);
                drawText(g, entries[k][0], bold(12.5), INK, ex + 30, ey + 12);
                drawText(g, entries[k][1], plain(11.5), THEME, ex + 30, ey + 29);
            }
        }

        // ---------------------------------------------------------- export (keys S and E)
        File save() throws IOException {
            File dir = new File(OUT_DIR).getAbsoluteFile();
            dir.mkdirs();
            BufferedImage img = new BufferedImage(W * 2, H * 2, BufferedImage.TYPE_INT_RGB);
            Graphics2D g = img.createGraphics();
            hints(g);
            g.scale(2, 2);
            paint(g); // the root content pane, rendered as vectors at 2x
            g.dispose();
            File f = new File(dir, state.fileBase() + (annotations ? "_annotated" : "_clean") + ".png");
            ImageIO.write(img, "png", f);
            System.out.println("Saved " + f.getPath());
            return f;
        }
    }

    /** E: renders every state, annotated and clean, on an offscreen copy so the window is untouched. */
    static void exportAll() {
        Screen off = new Screen();
        int n = 0;
        try {
            for (ScreenState s : ScreenState.values()) {
                off.setState(s);
                for (boolean a : new boolean[] { true, false }) {
                    off.setAnnotations(a);
                    off.save();
                    n++;
                }
            }
            System.out.println("Exported " + n + " images to " + new File(OUT_DIR).getAbsolutePath());
        } catch (IOException e) {
            System.err.println("Export failed: " + e.getMessage());
        }
    }

    // ------------------------------------------------------------------ main
    public static void main(String[] args) {
        if (Arrays.asList(args).contains("--export")) {
            SwingUtilities.invokeLater(GreenopolyLayout::exportAll);
            return;
        }
        SwingUtilities.invokeLater(() -> {
            Screen screen = new Screen();
            JFrame frame = new JFrame();
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            frame.setResizable(false);
            frame.setContentPane(screen);
            frame.pack();
            frame.setLocationRelativeTo(null);

            Runnable retitle = () -> frame.setTitle("Belfast Greenopoly " + DASH + " " + screen.state.label()
                    + "      [annotations " + (screen.annotations ? "on" : "off") + "  " + DOT + "  1" + DASH + "9 state, A, S save, E export all]");
            InputMap im = frame.getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW);
            for (ScreenState s : ScreenState.values()) {
                Runnable go = () -> { screen.setState(s); retitle.run(); };
                bind(frame, im, KeyEvent.VK_0 + s.key(), "state" + s.key(), go);
                bind(frame, im, KeyEvent.VK_NUMPAD0 + s.key(), "numpad" + s.key(), go);
            }
            bind(frame, im, KeyEvent.VK_A, "annotations", () -> { screen.setAnnotations(!screen.annotations); retitle.run(); });
            bind(frame, im, KeyEvent.VK_S, "save", () -> {
                try {
                    screen.save();
                } catch (IOException e) {
                    System.err.println("Could not save PNG: " + e.getMessage());
                }
            });
            bind(frame, im, KeyEvent.VK_E, "exportAll", GreenopolyLayout::exportAll);
            retitle.run();
            frame.setVisible(true);
            System.out.println("Keys: 1-9 = screen state, A = annotations, S = save this state, E = export all to "
                    + new File(OUT_DIR).getAbsolutePath());
        });
    }

    static void bind(JFrame frame, InputMap im, int key, String name, Runnable r) {
        im.put(KeyStroke.getKeyStroke(key, 0), name);
        frame.getRootPane().getActionMap().put(name, new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) { r.run(); }
        });
    }
}
