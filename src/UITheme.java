import java.awt.*;
import javax.swing.*;
import javax.swing.border.*;

public class UITheme {

    public static Color HEADER_GREEN = new Color(38,100,74);
    public static Color SIDEBAR = new Color(33,37,41);
    public static Color BACKGROUND = new Color(245,247,249);
    public static Color CARD = Color.WHITE;
    public static Color BORDER = new Color(220,220,220);

    public static Color BUTTON = new Color(38,100,74);

    public static Font HEADER_FONT = new Font("Segoe UI",Font.BOLD,22);
    public static Font TITLE_FONT = new Font("Segoe UI",Font.BOLD,16);
    public static Font NORMAL_FONT = new Font("Segoe UI",Font.PLAIN,14);

    public static JPanel createCard(String title){

        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(CARD);

        panel.setBorder(new CompoundBorder(
                new LineBorder(BORDER),
                new EmptyBorder(15,15,15,15)
        ));

        JLabel label = new JLabel(title);
        label.setFont(TITLE_FONT);

        panel.add(label,BorderLayout.NORTH);

        return panel;
    }

    public static JButton createButton(String text){

        JButton btn = new JButton(text);

        btn.setFocusPainted(false);
        btn.setBackground(BUTTON);
        btn.setForeground(Color.WHITE);
        btn.setFont(NORMAL_FONT);
        btn.setBorder(BorderFactory.createEmptyBorder(8,16,8,16));

        return btn;
    }

    public static void styleTable(JTable table){

        table.setRowHeight(28);
        table.setFont(NORMAL_FONT);

        table.getTableHeader().setFont(TITLE_FONT);
        table.getTableHeader().setBackground(new Color(240,240,240));
        table.getTableHeader().setReorderingAllowed(false);

    }

}