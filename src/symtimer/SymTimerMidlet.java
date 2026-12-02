package symtimer;

import java.util.Timer;
import java.util.TimerTask;
import javax.microedition.lcdui.Display;
import javax.microedition.midlet.MIDlet;
import javax.microedition.midlet.MIDletStateChangeException;

public class SymTimerMidlet extends MIDlet {
    private Display display;
    private TimerCanvas canvas;
    private Timer ticker;

    public void startApp() throws MIDletStateChangeException {
        if (display == null) {
            display = Display.getDisplay(this);
        }
        if (canvas == null) {
            canvas = new TimerCanvas(this);
        }
        display.setCurrent(canvas);
        if (ticker == null) {
            ticker = new Timer();
            ticker.schedule(new TimerTask() {
                public void run() {
                    if (canvas != null) {
                        canvas.tick();
                    }
                }
            }, 0, 50);
        }
    }

    public void pauseApp() {
    }

    public void destroyApp(boolean unconditional) {
        if (ticker != null) {
            ticker.cancel();
            ticker = null;
        }
        if (canvas != null) {
            canvas.stopAlarm();
        }
    }

    public Display getDisplay() {
        return display;
    }

    public void exit() {
        destroyApp(true);
        notifyDestroyed();
    }
}
