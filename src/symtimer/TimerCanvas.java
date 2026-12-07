package symtimer;

import java.util.Vector;
import javax.microedition.lcdui.Canvas;
import javax.microedition.lcdui.Command;
import javax.microedition.lcdui.CommandListener;
import javax.microedition.lcdui.Displayable;
import javax.microedition.lcdui.Font;
import javax.microedition.lcdui.Graphics;

/**
 * One screen with two modes:
 *
 *   COUNTDOWN  set H/M/S with the keypad and D-pad, start with OK, alarm at 0
 *   STOPWATCH  start/stop with OK, lap from the Options menu
 */
public class TimerCanvas extends Canvas implements CommandListener {
    private static final int MODE_COUNTDOWN = 0;
    private static final int MODE_STOPWATCH = 1;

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

    private final Command startStopCommand;
    private final Command lapCommand;
    private final Command resetCommand;
    private final Command toStopwatchCommand;
    private final Command toCountdownCommand;
    private final Command exitCommand;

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
    private boolean lapCommandAdded;

    public TimerCanvas(SymTimerMidlet midlet) {
        this.midlet = midlet;
        alarm = new Alarm(midlet);
        big = Font.getFont(Font.FACE_MONOSPACE, Font.STYLE_BOLD, Font.SIZE_LARGE);
        medium = Font.getFont(Font.FACE_PROPORTIONAL, Font.STYLE_BOLD, Font.SIZE_MEDIUM);
        small = Font.getFont(Font.FACE_PROPORTIONAL, Font.STYLE_PLAIN, Font.SIZE_SMALL);

        startStopCommand = new Command("Start/Pause", Command.SCREEN, 1);
        lapCommand = new Command("Lap", Command.SCREEN, 1);
        resetCommand = new Command("Reset", Command.SCREEN, 2);
        toStopwatchCommand = new Command("Switch to stopwatch", Command.SCREEN, 3);
        toCountdownCommand = new Command("Switch to countdown", Command.SCREEN, 3);
        exitCommand = new Command("Exit", Command.EXIT, 4);
        addCommand(startStopCommand);
        addCommand(resetCommand);
        addCommand(exitCommand);
        setCommandListener(this);

        configuredMs = configuredMs();
        remainingMs = configuredMs;
        updateCommands();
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
        boolean countdown = mode == MODE_COUNTDOWN;
        removeCommand(countdown ? toCountdownCommand : toStopwatchCommand);
        addCommand(countdown ? toStopwatchCommand : toCountdownCommand);
        if (mode == MODE_STOPWATCH) {
            if (!lapCommandAdded) {
                addCommand(lapCommand);
                lapCommandAdded = true;
            }
        } else if (lapCommandAdded) {
            removeCommand(lapCommand);
            lapCommandAdded = false;
        }
    }

    protected void keyPressed(int keyCode) {
        // S60 right soft key. It is handled here instead of through a command
        // menu so it closes the app even while the timer is running.
        if (keyCode == -7) {
            midlet.exit();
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
        if (mode != MODE_COUNTDOWN || running || started) {
            return;
        }
        int action = getGameAction(keyCode);
        if (action == UP) {
            adjustField(1);
        } else if (action == DOWN) {
            adjustField(-1);
        }
    }

    public void commandAction(Command c, Displayable d) {
        if (c == startStopCommand) {
            toggle();
        } else if (c == lapCommand) {
            addLap();
        } else if (c == resetCommand) {
            resetCurrent();
        } else if (c == toStopwatchCommand || c == toCountdownCommand) {
            switchMode();
        } else if (c == exitCommand) {
            midlet.exit();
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
        g.drawString("Options", 6, h - barH + (barH - small.getHeight()) / 2,
                Graphics.TOP | Graphics.LEFT);
        g.drawString("Exit", w - 6, h - barH + (barH - small.getHeight()) / 2,
                Graphics.TOP | Graphics.RIGHT);

        g.setColor(MUTED);
        String hint = mode == MODE_STOPWATCH
                ? "OK start/pause · 1 lap · * mode · # reset"
                : "OK start/pause · * mode · # reset";
        g.drawString(hint, w / 2, h - barH - 18, Graphics.TOP | Graphics.HCENTER);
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
