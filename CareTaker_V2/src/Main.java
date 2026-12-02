import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import javax.swing.JFrame;

// ENTRY POINT: run this file. It only creates the window.
public class Main {
    
    public static void main(String[] args) {
        JFrame window = new JFrame("The CareTaker: No Room to Escape");
        window.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        window.setResizable(true);

        GamePanel panel = new GamePanel();   // the panel holds the whole game
        window.add(panel);
        window.addWindowListener(new WindowAdapter() {
            public void windowClosing(WindowEvent e) {
                panel.saveGame();
                panel.stopMenuMusic();
            }
        });
        window.pack();
        window.setExtendedState(JFrame.MAXIMIZED_BOTH);
        window.setVisible(true);

        panel.requestFocusInWindow();         // so the keyboard works right away
    }
}
