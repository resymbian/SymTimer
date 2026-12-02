package symtimer;

import javax.microedition.media.Manager;

/**
 * Two-tone alarm plus vibration, running until stopped. Media playback lives
 * in its own thread so the countdown canvas keeps repainting.
 */
final class Alarm implements Runnable {
    private final SymTimerMidlet midlet;
    private volatile boolean active;
    private Thread thread;

    Alarm(SymTimerMidlet midlet) {
        this.midlet = midlet;
    }

    void start() {
        if (active) {
            return;
        }
        active = true;
        thread = new Thread(this);
        thread.start();
    }

    void stop() {
        active = false;
    }

    public void run() {
        while (active) {
            playTone(880, 220);
            vibrate(350);
            sleep(160);
            if (!active) {
                break;
            }
            playTone(660, 280);
            sleep(480);
        }
    }

    private void playTone(int note, int duration) {
        try {
            Manager.playTone(note, duration, 100);
        } catch (Throwable ignored) {
            // Phones without MMAPI tone support still vibrate and show the
            // alarm screen.
        }
    }

    private void vibrate(int millis) {
        try {
            if (midlet.getDisplay() != null) {
                midlet.getDisplay().vibrate(millis);
            }
        } catch (Throwable ignored) {
        }
    }

    private void sleep(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException ignored) {
        }
    }
}
