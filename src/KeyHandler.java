import java.awt.event.KeyEvent;
import java.awt.event.KeyListener;

// Reads the keyboard and remembers which keys are held down.
public class KeyHandler implements KeyListener {

    public boolean up, down, left, right;
    public boolean run; // SHIFT
    public boolean interactPressed; // E (true for ONE press only)
    public boolean advancePressed;
    public boolean lightPressed; // F (turn the darkness on/off)
    public boolean hidePressed; // H
    public boolean dropPressed; // G
    private boolean hideDown;
    private boolean dropDown;
    private boolean advanceDown;
    private boolean escapeDown;
    public int inventorySlotPressed = -1;
    public int keypadDigitPressed = -1;
    public boolean keypadBackspacePressed;
    public boolean keypadEnterPressed;
    public boolean menuUp, menuDown, confirmPressed, backPressed;

    public void keyPressed(KeyEvent e) {
        int code = e.getKeyCode();
        if (code == KeyEvent.VK_W || code == KeyEvent.VK_UP)
            up = true;
        if (code == KeyEvent.VK_S || code == KeyEvent.VK_DOWN)
            down = true;
        if (code == KeyEvent.VK_A || code == KeyEvent.VK_LEFT)
            left = true;
        if (code == KeyEvent.VK_D || code == KeyEvent.VK_RIGHT)
            right = true;
        if (code == KeyEvent.VK_SHIFT)
            run = true;
        if (code == KeyEvent.VK_E)
            interactPressed = true;
        if ((code == KeyEvent.VK_E || code == KeyEvent.VK_ENTER || code == KeyEvent.VK_SPACE)
                && !advanceDown) {
            advancePressed = true;
            advanceDown = true;
        }
        if (code >= KeyEvent.VK_0 && code <= KeyEvent.VK_9)
            keypadDigitPressed = code - KeyEvent.VK_0;
        if (code >= KeyEvent.VK_1 && code <= KeyEvent.VK_4)
            inventorySlotPressed = code - KeyEvent.VK_1;
        if (code == KeyEvent.VK_F)
            lightPressed = true;
        if (code == KeyEvent.VK_G && !dropDown) {
            dropPressed = true;
            dropDown = true;
        }
        if (code == KeyEvent.VK_H && !hideDown) {
            hidePressed = true;
            hideDown = true;
        }
        if (code == KeyEvent.VK_W || code == KeyEvent.VK_UP)
            menuUp = true;
        if (code == KeyEvent.VK_S || code == KeyEvent.VK_DOWN)
            menuDown = true;
        if (code == KeyEvent.VK_ENTER || code == KeyEvent.VK_SPACE || code == KeyEvent.VK_E)
            confirmPressed = true;
        if (code == KeyEvent.VK_BACK_SPACE)
            keypadBackspacePressed = true;
        if (code == KeyEvent.VK_ENTER)
            keypadEnterPressed = true;
        if (code == KeyEvent.VK_ESCAPE && !escapeDown) {
            backPressed = true;
            escapeDown = true;
        }
    }

    public void keyReleased(KeyEvent e) {
        int code = e.getKeyCode();
        if (code == KeyEvent.VK_W || code == KeyEvent.VK_UP)
            up = false;
        if (code == KeyEvent.VK_S || code == KeyEvent.VK_DOWN)
            down = false;
        if (code == KeyEvent.VK_A || code == KeyEvent.VK_LEFT)
            left = false;
        if (code == KeyEvent.VK_D || code == KeyEvent.VK_RIGHT)
            right = false;
        if (code == KeyEvent.VK_SHIFT)
            run = false;
        if (code == KeyEvent.VK_H)
            hideDown = false;
        if (code == KeyEvent.VK_G)
            dropDown = false;
        if (code == KeyEvent.VK_E || code == KeyEvent.VK_ENTER || code == KeyEvent.VK_SPACE)
            advanceDown = false;
        if (code == KeyEvent.VK_ESCAPE)
            escapeDown = false;
    }

    public void keyTyped(KeyEvent e) {
    } // required by KeyListener, not used
}
