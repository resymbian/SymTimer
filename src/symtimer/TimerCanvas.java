package symtimer;

import java.util.Vector;
import javax.microedition.lcdui.Canvas;
import javax.microedition.lcdui.Font;
import javax.microedition.lcdui.Graphics;

/**
 * One screen with two modes:
 *
 *   COUNTDOWN  set H/M/S with the keypad and D-pad, start with OK, alarm at 0
 *   STOPWATCH  start/stop with OK, lap from the Options menu
 */
public class TimerCanvas extends Canvas {
    private static final int MODE_COUNTDOWN = 0;
    private static final int MODE_STOPWATCH = 1;
    private static final int KEY_SOFT_LEFT = -6;
    private static final int KEY_SOFT_RIGHT = -7;

    private static final int ACT_START_PAUSE = 0;
    private static final int ACT_LAP = 1;
    private static final int ACT_RESET = 2;
    private static final int ACT_SWITCH_MODE = 3;
    private static final int ACT_EXIT = 4;

    private static final int BG = 0x121417;
    private static final int PANEL = 0x1C1F24;
    private static final int FIELD = 0x22262C;
    private static final int BORDER = 0x303640;
    private static final int INK = 0xF5F7FA;
    private static final int MUTED = 0x9AA2AE;
    private static final int ACCENT = 0x2F80ED;
    private static final int ALERT = 0xE5484D;

    private final SymTimerMidlet midlet;
    private final Alarm alarm;
    private final Font big;
    private final Font medium;
    private final Font small;

    private boolean menuOpen;
    private int menuSelection;

    private int mode = MODE_COUNTDOWN;
    private boolean running;
    private boolean started;
    private boolean finished;

    // Countdown input and remaining time.
    private int hours;
    private int minutes = 5;
    private int seconds;
    private int selectedField = 2;
    private long remainingMs;
    private long endAt;
    private long configuredMs;

    // Stopwatch.
    private long elapsedMs;
    private long baseElapsed;
    private long startedAt;
    private final Vector laps = new Vector();

    public TimerCanvas(SymTimerMidlet midlet) {
        this.midlet = midlet;
        alarm = new Alarm(midlet);
        big = Font.getFont(Font.FACE_MONOSPACE, Font.STYLE_BOLD, Font.SIZE_LARGE);
        medium = Font.getFont(Font.FACE_PROPORTIONAL, Font.STYLE_BOLD, Font.SIZE_MEDIUM);
        small = Font.getFont(Font.FACE_PROPORTIONAL, Font.STYLE_PLAIN, Font.SIZE_SMALL);

        configuredMs = configuredMs();
        remainingMs = configuredMs;
        setFullScreenMode(true);
    }

    private long configuredMs() {
        return ((long) hours * 3600L + (long) minutes * 60L + seconds) * 1000L;
    }

    public void stopAlarm() {
        alarm.stop();
    }

    void tick() {
        if (mode == MODE_COUNTDOWN) {
            if (running) {
                long now = System.currentTimeMillis();
                long left = endAt - now;
                if (left <= 0) {
                    remainingMs = 0;
                    running = false;
                    finished = true;
                    alarm.start();
                    updateCommands();
                } else {
                    remainingMs = left;
                }
                repaint();
            } else if (finished) {
                // Keep repainting so the TIME'S UP banner flashes.
                repaint();
            }
        } else if (running) {
            elapsedMs = baseElapsed + (System.currentTimeMillis() - startedAt);
            repaint();
        }
    }

    private void toggle() {
        if (finished) {
            dismissAlarm();
            return;
        }
        if (mode == MODE_COUNTDOWN) {
            long now = System.currentTimeMillis();
            if (running) {
                remainingMs = endAt - now;
                if (remainingMs < 0) {
                    remainingMs = 0;
                }
                running = false;
            } else {
                if (!started) {
                    remainingMs = configuredMs();
                }
                if (remainingMs <= 0) {
                    remainingMs = configuredMs();
                }
                if (remainingMs <= 0) {
                    return;
                }
                endAt = now + remainingMs;
                running = true;
                started = true;
            }
        } else {
            long now = System.currentTimeMillis();
            if (running) {
                elapsedMs = baseElapsed + (now - startedAt);
                running = false;
            } else {
                baseElapsed = elapsedMs;
                startedAt = now;
                running = true;
            }
        }
        updateCommands();
        repaint();
    }

    private void dismissAlarm() {
        alarm.stop();
        finished = false;
        running = false;
        started = false;
        remainingMs = configuredMs;
        updateCommands();
        repaint();
    }

    private void resetCurrent() {
        alarm.stop();
        running = false;
        finished = false;
        started = false;
        if (mode == MODE_COUNTDOWN) {
            remainingMs = configuredMs();
        } else {
            elapsedMs = 0;
            baseElapsed = 0;
            laps.removeAllElements();
        }
        updateCommands();
        repaint();
    }

    private void switchMode() {
        alarm.stop();
        running = false;
        finished = false;
        started = false;
        mode = mode == MODE_COUNTDOWN ? MODE_STOPWATCH : MODE_COUNTDOWN;
        elapsedMs = 0;
        baseElapsed = 0;
        laps.removeAllElements();
        if (mode == MODE_COUNTDOWN) {
            remainingMs = configuredMs();
        }
        updateCommands();
        repaint();
    }

    private void adjustField(int delta) {
        if (selectedField == 0) {
            hours += delta;
            if (hours < 0) {
                hours = 99;
            } else if (hours > 99) {
                hours = 0;
            }
        } else if (selectedField == 1) {
            minutes += delta;
            if (minutes < 0) {
                minutes = 59;
            } else if (minutes > 59) {
                minutes = 0;
            }
        } else {
            seconds += delta;
            if (seconds < 0) {
                seconds = 59;
            } else if (seconds > 59) {
                seconds = 0;
            }
        }
        configuredMs = configuredMs();
        remainingMs = configuredMs;
        repaint();
    }

    private void setDigit(int digit) {
        if (selectedField == 0) {
            hours = digit;
        } else if (selectedField == 1) {
            minutes = digit;
        } else {
            seconds = digit;
        }
        configuredMs = configuredMs();
        remainingMs = configuredMs;
        repaint();
    }

    private void addLap() {
        if (mode != MODE_STOPWATCH || !running) {
            return;
        }
        long now = baseElapsed + (System.currentTimeMillis() - startedAt);
        elapsedMs = now;
        laps.addElement(new Long(now));
        repaint();
    }

    private void updateCommands() {
        int count = menuItemCount();
        if (menuSelection >= count) {
            menuSelection = count - 1;
        }
    }

    private int menuItemCount() {
        return mode == MODE_STOPWATCH ? 5 : 4;
    }

    private int menuActionAt(int index) {
        if (mode == MODE_STOPWATCH) {
            switch (index) {
                case 0: return ACT_START_PAUSE;
                case 1: return ACT_LAP;
                case 2: return ACT_RESET;
                case 3: return ACT_SWITCH_MODE;
                default: return ACT_EXIT;
            }
        }
        switch (index) {
            case 0: return ACT_START_PAUSE;
            case 1: return ACT_RESET;
            case 2: return ACT_SWITCH_MODE;
            default: return ACT_EXIT;
        }
    }

    private String menuLabelAt(int index) {
        int act = menuActionAt(index);
        if (act == ACT_START_PAUSE) {
            return "Start/Pause";
        }
        if (act == ACT_LAP) {
            return "Lap";
        }
        if (act == ACT_RESET) {
            return "Reset";
        }
        if (act == ACT_SWITCH_MODE) {
            return mode == MODE_COUNTDOWN ? "Switch to stopwatch" : "Switch to countdown";
        }
        return "Exit";
    }

    private void runMenuAction(int act) {
        if (act == ACT_START_PAUSE) {
            toggle();
        } else if (act == ACT_LAP) {
            addLap();
        } else if (act == ACT_RESET) {
            resetCurrent();
        } else if (act == ACT_SWITCH_MODE) {
            switchMode();
        } else if (act == ACT_EXIT) {
            midlet.exit();
        }
    }

    protected void keyPressed(int keyCode) {
        // Handle soft keys directly without CommandListener so S60 does not
        // intercept the right soft key and open a native Options menu.
        if (keyCode == KEY_SOFT_LEFT) {
            menuOpen = !menuOpen;
            menuSelection = 0;
            repaint();
            return;
        }
        if (keyCode == KEY_SOFT_RIGHT) {
            if (menuOpen) {
                menuOpen = false;
                repaint();
            } else {
                midlet.exit();
            }
            return;
        }
        if (menuOpen) {
            int action = getGameAction(keyCode);
            int count = menuItemCount();
            if (action == UP || keyCode == KEY_NUM2) {
                if (menuSelection > 0) {
                    menuSelection--;
                }
            } else if (action == DOWN || keyCode == KEY_NUM8) {
                if (menuSelection + 1 < count) {
                    menuSelection++;
                }
            } else if (action == FIRE || keyCode == KEY_NUM5) {
                menuOpen = false;
                runMenuAction(menuActionAt(menuSelection));
            } else if (action == LEFT || action == RIGHT) {
                menuOpen = false;
            }
            repaint();
            return;
        }
        if (finished) {
            dismissAlarm();
            return;
        }
        if (mode == MODE_STOPWATCH && running && keyCode == KEY_NUM1) {
            addLap();
            return;
        }
        if (keyCode == KEY_STAR) {
            switchMode();
            return;
        }
        if (keyCode == KEY_POUND) {
            resetCurrent();
            return;
        }
        if (keyCode >= KEY_NUM0 && keyCode <= KEY_NUM9) {
            if (mode == MODE_COUNTDOWN && !running && !started) {
                setDigit(keyCode - KEY_NUM0);
            }
            return;
        }
        int action = getGameAction(keyCode);
        if (action == FIRE) {
            toggle();
            return;
        }
        if (mode == MODE_COUNTDOWN && !running && !started) {
            if (action == LEFT) {
                selectedField = (selectedField + 2) % 3;
                repaint();
            } else if (action == RIGHT) {
                selectedField = (selectedField + 1) % 3;
                repaint();
            } else if (action == UP) {
                adjustField(1);
            } else if (action == DOWN) {
                adjustField(-1);
            }
        }
    }

    protected void keyRepeated(int keyCode) {
        if (menuOpen || mode != MODE_COUNTDOWN || running || started) {
            return;
        }
        int action = getGameAction(keyCode);
        if (action == UP) {
            adjustField(1);
        } else if (action == DOWN) {
            adjustField(-1);
        }
    }

    protected void paint(Graphics g) {
        int w = getWidth();
        int h = getHeight();
        g.setColor(BG);
        g.fillRect(0, 0, w, h);

        if (mode == MODE_COUNTDOWN) {
            paintCountdown(g, w, h);
        } else {
            paintStopwatch(g, w, h);
        }

        // Standard bottom softkey bar
        int barH = 22;
        g.setColor(PANEL);
        g.fillRect(0, h - barH, w, barH);
        g.setColor(BORDER);
        g.fillRect(0, h - barH, w, 1);

        g.setFont(small);
        g.setColor(INK);
        g.drawString(menuOpen ? "Close" : "Options", 6,
                h - barH + (barH - small.getHeight()) / 2,
                Graphics.TOP | Graphics.LEFT);
        if (!menuOpen) {
            g.drawString("Exit", w - 6, h - barH + (barH - small.getHeight()) / 2,
                    Graphics.TOP | Graphics.RIGHT);
        }

        if (menuOpen) {
            paintOptionsMenu(g, w, h, barH);
        } else {
            g.setColor(MUTED);
            String hint = mode == MODE_STOPWATCH
                    ? "OK start/pause · 1 lap · * mode · # reset"
                    : "OK start/pause · * mode · # reset";
            g.drawString(hint, w / 2, h - barH - 18, Graphics.TOP | Graphics.HCENTER);
        }
    }

    private void paintOptionsMenu(Graphics g, int w, int h, int barH) {
        int count = menuItemCount();
        int rowH = small.getHeight() + 8;
        int menuW = w - 24;
        if (menuW > 180) {
            menuW = 180;
        }
        int menuH = count * rowH + 8;
        int x = 6;
        int y = h - barH - menuH - 2;
        g.setColor(PANEL);
        g.fillRect(x, y, menuW, menuH);
        g.setColor(BORDER);
        g.drawRect(x, y, menuW - 1, menuH - 1);

        g.setFont(small);
        for (int i = 0; i < count; i++) {
            int rowY = y + 4 + i * rowH;
            if (i == menuSelection) {
                g.setColor(ACCENT);
                g.fillRect(x + 2, rowY, menuW - 4, rowH);
            }
            g.setColor(INK);
            g.drawString(menuLabelAt(i), x + 8, rowY + 4, Graphics.TOP | Graphics.LEFT);
        }
    }

    private void paintCountdown(Graphics g, int w, int h) {
        boolean setup = !running && !started && !finished;
        if (setup) {
            paintTimeFields(g, w, h);
            return;
        }

        // Running, paused and TIME'S UP share one vertically centred block:
        // status label, big time and the progress bar underneath.
        int statusY = h / 2 - 44;
        g.setFont(small);
        g.setColor(finished ? ALERT : (running ? ACCENT : MUTED));
        String status;
        if (finished) {
            status = "TIME'S UP";
        } else if (running) {
            status = "RUNNING";
        } else {
            status = "PAUSED";
        }
        g.drawString(status, w / 2, statusY, Graphics.TOP | Graphics.HCENTER);

        g.setFont(big);
        if (finished) {
            boolean on = (System.currentTimeMillis() / 400L) % 2L == 0;
            g.setColor(on ? ALERT : INK);
        } else {
            g.setColor(INK);
        }
        g.drawString(formatRemaining(remainingMs), w / 2, statusY + 22,
                Graphics.TOP | Graphics.HCENTER);

        if (!finished) {
            paintProgress(g, w, statusY + 64);
        }
    }

    private void paintTimeFields(Graphics g, int w, int h) {
        int gap = 8;
        int boxW = (w - 32 - gap * 2) / 3;
        if (boxW > 62) {
            boxW = 62;
        }
        int boxH = boxW + 14;
        int x0 = (w - (boxW * 3 + gap * 2)) / 2;
        int y = h / 2 - boxH / 2 - 12;
        int[] values = new int[]{hours, minutes, seconds};
        String[] labels = new String[]{"H", "M", "S"};

        g.setFont(small);
        g.setColor(MUTED);
        g.drawString("SET THE TIME", w / 2, y - 22, Graphics.TOP | Graphics.HCENTER);

        for (int i = 0; i < 3; i++) {
            int x = x0 + i * (boxW + gap);
            g.setColor(FIELD);
            g.fillRect(x, y, boxW, boxH);
            g.setColor(i == selectedField ? ACCENT : BORDER);
            g.drawRect(x, y, boxW - 1, boxH - 1);
            if (i == selectedField) {
                g.drawRect(x + 1, y + 1, boxW - 3, boxH - 3);
            }
            g.setFont(big);
            g.setColor(i == selectedField ? INK : MUTED);
            String value = values[i] < 10 ? "0" + values[i] : String.valueOf(values[i]);
            g.drawString(value, x + boxW / 2, y + 8, Graphics.TOP | Graphics.HCENTER);
            g.setFont(small);
            g.setColor(i == selectedField ? ACCENT : MUTED);
            g.drawString(labels[i], x + boxW / 2, y + boxH - 18,
                    Graphics.TOP | Graphics.HCENTER);
        }
    }

    private void paintProgress(Graphics g, int w, int y) {
        long total = configuredMs;
        if (total <= 0) {
            return;
        }
        long used = total - remainingMs;
        if (used < 0) {
            used = 0;
        }
        int barW = w - 48;
        int x = 24;
        g.setColor(PANEL);
        g.fillRect(x, y, barW, 8);
        int fill = (int) (used * barW / total);
        g.setColor(ACCENT);
        g.fillRect(x, y, fill, 8);

        g.setFont(small);
        g.setColor(MUTED);
        g.drawString((fill * 100 / barW) + "%", w - 24, y + 14,
                Graphics.TOP | Graphics.RIGHT);
    }

    private void paintStopwatch(Graphics g, int w, int h) {
        int shown = laps.size() < 5 ? laps.size() : 5;
        int block = 46 + (laps.size() == 0 ? 20 : shown * 19);
        int y = (h - block) / 2 - 6;

        g.setFont(small);
        g.setColor(running ? ACCENT : MUTED);
        g.drawString(running ? "RUNNING" : "PAUSED", w / 2, y,
                Graphics.TOP | Graphics.HCENTER);

        g.setFont(big);
        g.setColor(INK);
        g.drawString(formatStopwatch(elapsedMs), w / 2, y + 20,
                Graphics.TOP | Graphics.HCENTER);

        g.setFont(small);
        y += 48;
        if (laps.size() == 0) {
            g.setColor(MUTED);
            g.drawString("No laps yet", w / 2, y, Graphics.TOP | Graphics.HCENTER);
            return;
        }
        for (int i = 0; i < shown; i++) {
            long lap = ((Long) laps.elementAt(laps.size() - 1 - i)).longValue();
            g.setColor(PANEL);
            g.fillRect(20, y - 2, w - 40, 17);
            g.setColor(MUTED);
            g.drawString("Lap " + (laps.size() - i), 24, y, Graphics.TOP | Graphics.LEFT);
            g.setColor(INK);
            g.drawString(formatStopwatch(lap), w - 24, y, Graphics.TOP | Graphics.RIGHT);
            y += 19;
        }
    }

    private static String two(int n) {
        return n < 10 ? "0" + n : String.valueOf(n);
    }

    private static String formatRemaining(long ms) {
        long total = (ms + 999L) / 1000L;
        if (total < 0) {
            total = 0;
        }
        long h = total / 3600L;
        long m = (total % 3600L) / 60L;
        long s = total % 60L;
        return two((int) h) + ":" + two((int) m) + ":" + two((int) s);
    }

    private static String formatStopwatch(long ms) {
        if (ms < 0) {
            ms = 0;
        }
        long cs = (ms / 10L) % 100L;
        long s = (ms / 1000L) % 60L;
        long m = (ms / 60000L) % 60L;
        long h = ms / 3600000L;
        if (h > 0) {
            return h + ":" + two((int) m) + ":" + two((int) s) + "." + two((int) cs);
        }
        return two((int) m) + ":" + two((int) s) + "." + two((int) cs);
    }
}
