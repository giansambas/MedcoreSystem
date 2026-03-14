import javax.swing.*;
import java.awt.*;
import com.formdev.flatlaf.FlatLightLaf;

public class MedCoreSystem extends JFrame {

    CardLayout cardLayout;
    JPanel contentPanel;

    PatientPanel        patientPanel;
    VisitPanel          visitPanel;
    SupplyPanel         supplyPanel;
    InventoryPanel      inventoryPanel;
    BillingPanel        billingPanel;
    PaymentPanel        paymentPanel;
    PatientHistoryPanel historyPanel;
    EmployeePanel       employeePanel;

    public MedCoreSystem(){

        setTitle("Medcore Hospital System");
        setSize(1200,700);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout());

        JLabel header = new JLabel("Medcore Hospital System", SwingConstants.CENTER);
        header.setFont(UITheme.HEADER_FONT);
        header.setOpaque(true);
        header.setBackground(UITheme.HEADER_GREEN);
        header.setForeground(Color.WHITE);
        header.setBorder(BorderFactory.createEmptyBorder(12,10,12,10));
        add(header, BorderLayout.NORTH);

        JPanel sidebar = new JPanel();
        sidebar.setLayout(new BoxLayout(sidebar, BoxLayout.Y_AXIS));
        sidebar.setPreferredSize(new Dimension(200,0));
        sidebar.setBackground(UITheme.SIDEBAR);

        JButton patientBtn   = createSidebarButton("Patients");
        JButton visitBtn     = createSidebarButton("Visits");
        JButton dispenseBtn  = createSidebarButton("Dispense Medicine");
        JButton inventoryBtn = createSidebarButton("Inventory");
        JButton billingBtn   = createSidebarButton("Billing");
        JButton paymentBtn   = createSidebarButton("Payments");
        JButton historyBtn   = createSidebarButton("Patient History");
        JButton employeeBtn  = createSidebarButton("Employees");

        sidebar.add(makeSectionLabel("Patient"));
        sidebar.add(patientBtn);
        sidebar.add(visitBtn);
        sidebar.add(makeSectionLabel("Clinical"));
        sidebar.add(dispenseBtn);
        sidebar.add(inventoryBtn);
        sidebar.add(makeSectionLabel("Finance"));
        sidebar.add(billingBtn);
        sidebar.add(paymentBtn);
        sidebar.add(makeSectionLabel("Records"));
        sidebar.add(historyBtn);
        sidebar.add(makeSectionLabel("Staff"));
        sidebar.add(employeeBtn);
        sidebar.add(Box.createVerticalGlue());

        add(sidebar, BorderLayout.WEST);

        cardLayout   = new CardLayout();
        contentPanel = new JPanel(cardLayout);
        contentPanel.setBackground(UITheme.BACKGROUND);

        patientPanel   = new PatientPanel();
        visitPanel     = new VisitPanel();
        supplyPanel    = new SupplyPanel();
        inventoryPanel = new InventoryPanel();
        billingPanel   = new BillingPanel();
        paymentPanel   = new PaymentPanel();
        historyPanel   = new PatientHistoryPanel();
        employeePanel  = new EmployeePanel();

        contentPanel.add(patientPanel,   "patients");
        contentPanel.add(visitPanel,     "visits");
        contentPanel.add(supplyPanel,    "supply");
        contentPanel.add(inventoryPanel, "inventory");
        contentPanel.add(billingPanel,   "billing");
        contentPanel.add(paymentPanel,   "payments");
        contentPanel.add(historyPanel,   "history");
        contentPanel.add(employeePanel,  "employees");

        add(contentPanel, BorderLayout.CENTER);

        patientBtn.addActionListener(e -> {
            cardLayout.show(contentPanel, "patients");
            patientPanel.loadPatients();
        });
        visitBtn.addActionListener(e -> {
        cardLayout.show(contentPanel, "visits");
        visitPanel.loadPatients();
        visitPanel.loadEmployees();
        visitPanel.loadVisits("ALL"); // changed
        });
        dispenseBtn.addActionListener(e -> {
        cardLayout.show(contentPanel, "supply");
        supplyPanel.loadVisits();
        supplyPanel.loadSupplies();
        supplyPanel.loadEmployees();  // added — refreshes employee dropdown
        supplyPanel.loadIssues("ALL"); // changed
        });
        paymentBtn.addActionListener(e -> {
        cardLayout.show(contentPanel, "payments");
        paymentPanel.loadBills();
        paymentPanel.loadPayments("ALL"); // changed
        });
        inventoryBtn.addActionListener(e -> {
            cardLayout.show(contentPanel, "inventory");
            inventoryPanel.loadInventory();
        });
        billingBtn.addActionListener(e -> {
            cardLayout.show(contentPanel, "billing");
            billingPanel.loadVisits();
            billingPanel.loadBills();
        });
        historyBtn.addActionListener(e -> {
            cardLayout.show(contentPanel, "history");
            historyPanel.loadPatients();
        });
        employeeBtn.addActionListener(e -> {
            cardLayout.show(contentPanel, "employees");
            employeePanel.loadDepartments();
            employeePanel.loadEmployees();
        });
        

        cardLayout.show(contentPanel, "patients");
        setVisible(true);
    }

    JLabel makeSectionLabel(String text){
        JLabel lbl = new JLabel(text, SwingConstants.CENTER);
        lbl.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        lbl.setForeground(new Color(120,120,120));
        lbl.setBorder(BorderFactory.createEmptyBorder(6,0,2,0));
        lbl.setAlignmentX(java.awt.Component.LEFT_ALIGNMENT);
        lbl.setMaximumSize(new Dimension(200,24));
        return lbl;
    }

    JButton createSidebarButton(String text){
        JButton btn = new JButton(text);
        btn.setFont(UITheme.NORMAL_FONT);
        btn.setForeground(Color.WHITE);
        btn.setBackground(UITheme.SIDEBAR);
        btn.setFocusPainted(false);
        btn.setBorder(BorderFactory.createEmptyBorder(10,20,10,20));
        btn.setHorizontalAlignment(SwingConstants.LEFT);
        btn.setMaximumSize(new Dimension(200,40));
        btn.setAlignmentX(java.awt.Component.LEFT_ALIGNMENT);
        return btn;
    }

    public static void main(String[] args){
        try{
            UIManager.setLookAndFeel(new FlatLightLaf());
        }catch(Exception e){
            e.printStackTrace();
        }
        SwingUtilities.invokeLater(() -> new MedCoreSystem());
    }
}