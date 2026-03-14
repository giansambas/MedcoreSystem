import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.sql.*;

public class PaymentPanel extends JPanel {

    JTable table;

    JComboBox<ComboItem> billBox;

    JTextField amountField;
    JLabel     balanceLabel;

    DefaultTableModel model;

    public PaymentPanel(){

        setLayout(new BorderLayout(10,10));
        setBackground(UITheme.BACKGROUND);
        setBorder(BorderFactory.createEmptyBorder(15,15,15,15));

        JLabel title = new JLabel("Payment Management");
        title.setFont(UITheme.TITLE_FONT);
        add(title, BorderLayout.NORTH);

        JPanel formCard = UITheme.createCard("Record Payment");
        JPanel form = new JPanel(new GridLayout(2,4,10,8));

        billBox      = new JComboBox<>();
        amountField  = new JTextField();
        balanceLabel = new JLabel("—");
        balanceLabel.setFont(UITheme.NORMAL_FONT);
        balanceLabel.setForeground(new Color(180,0,0));

        JButton payBtn = UITheme.createButton("Record Payment");

        form.add(new JLabel("Bill"));
        form.add(billBox);
        form.add(new JLabel("Balance Remaining"));
        form.add(balanceLabel);

        form.add(new JLabel("Amount Paying (₱)"));
        form.add(amountField);
        form.add(new JLabel(""));
        form.add(payBtn);

        formCard.add(form, BorderLayout.CENTER);
        add(formCard, BorderLayout.NORTH);

        // Filter buttons
        JPanel filterPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        filterPanel.setBackground(UITheme.BACKGROUND);

        JLabel filterLabel = new JLabel("Filter:");
        filterLabel.setFont(UITheme.NORMAL_FONT);

        JButton allBtn   = UITheme.createButton("All");
        JButton todayBtn = UITheme.createButton("Today");
        JButton weekBtn  = UITheme.createButton("This Week");
        JButton monthBtn = UITheme.createButton("This Month");

        filterPanel.add(filterLabel);
        filterPanel.add(allBtn);
        filterPanel.add(todayBtn);
        filterPanel.add(weekBtn);
        filterPanel.add(monthBtn);

        model = new DefaultTableModel(){
            public boolean isCellEditable(int r, int c){ return false; }
        };

        model.addColumn("PaymentID");
        model.addColumn("BillingID");
        model.addColumn("Patient");
        model.addColumn("Amount Paid");
        model.addColumn("Date");
        model.addColumn("Type");

        table = new JTable(model);
        UITheme.styleTable(table);

        JPanel tableCard = UITheme.createCard("Payment History");
        tableCard.add(filterPanel, BorderLayout.NORTH);
        tableCard.add(new JScrollPane(table), BorderLayout.CENTER);
        add(tableCard, BorderLayout.CENTER);

        loadBills();
        loadPayments("ALL");

        billBox.addActionListener(e -> updateBalanceLabel());
        payBtn.addActionListener(e -> recordPayment());
        allBtn.addActionListener(e -> loadPayments("ALL"));
        todayBtn.addActionListener(e -> loadPayments("TODAY"));
        weekBtn.addActionListener(e -> loadPayments("WEEK"));
        monthBtn.addActionListener(e -> loadPayments("MONTH"));
    }

    void updateBalanceLabel(){
        try{
            if(billBox.getSelectedItem() == null){
                balanceLabel.setText("—");
                return;
            }
            int billID = ((ComboItem) billBox.getSelectedItem()).getId();

            Connection conn      = DBConnection.getConnection();
            PreparedStatement ps = conn.prepareStatement(
                "SELECT Balance FROM billing WHERE BillingID=?"
            );
            ps.setInt(1, billID);
            ResultSet rs = ps.executeQuery();

            if(rs.next()){
                balanceLabel.setText("₱" + String.format("%.2f", rs.getDouble("Balance")));
            }
        }catch(Exception e){ e.printStackTrace(); }
    }

    public void loadBills(){
        try{
            Connection conn = DBConnection.getConnection();
            ResultSet rs    = conn.createStatement().executeQuery(
                "SELECT b.BillingID, p.PatientName, b.TotalAmount, b.Balance " +
                "FROM billing b " +
                "JOIN visit v ON b.VisitID=v.VisitID " +
                "JOIN patient p ON v.PatientID=p.PatientID " +
                "WHERE b.Status != 'Paid'"
            );

            billBox.removeAllItems();

            while(rs.next()){
                billBox.addItem(new ComboItem(
                    rs.getInt("BillingID"),
                    rs.getString("PatientName") +
                    " — Balance: ₱" + String.format("%.2f", rs.getDouble("Balance"))
                ));
            }

            updateBalanceLabel();
        }catch(Exception e){ e.printStackTrace(); }
    }

    public void loadPayments(String filter){
        try{
            String dateCondition;
            switch(filter){
                case "TODAY": dateCondition = "AND pay.PaymentDate = CURDATE()"; break;
                case "WEEK":  dateCondition = "AND YEARWEEK(pay.PaymentDate, 1) = YEARWEEK(CURDATE(), 1)"; break;
                case "MONTH": dateCondition = "AND MONTH(pay.PaymentDate) = MONTH(CURDATE()) AND YEAR(pay.PaymentDate) = YEAR(CURDATE())"; break;
                default:      dateCondition = ""; break;
            }

            Connection conn = DBConnection.getConnection();
            ResultSet rs    = conn.createStatement().executeQuery(
                "SELECT pay.PaymentID, pay.BillingID, p.PatientName, " +
                "pay.AmountPaid, pay.PaymentDate, pay.PaymentType " +
                "FROM payment pay " +
                "JOIN billing b ON pay.BillingID=b.BillingID " +
                "JOIN visit v ON b.VisitID=v.VisitID " +
                "JOIN patient p ON v.PatientID=p.PatientID " +
                "WHERE 1=1 " + dateCondition
            );

            model.setRowCount(0);

            while(rs.next()){
                model.addRow(new Object[]{
                    rs.getInt(1),
                    rs.getInt(2),
                    rs.getString(3),
                    String.format("₱%.2f", rs.getDouble(4)),
                    rs.getDate(5),
                    rs.getString(6)
                });
            }
        }catch(Exception e){ e.printStackTrace(); }
    }

    public void loadPayments(){
        loadPayments("ALL");
    }

    void recordPayment(){
        try{
            if(billBox.getSelectedItem() == null){
                JOptionPane.showMessageDialog(this, "No unpaid bills.");
                return;
            }
            if(amountField.getText().trim().isEmpty()){
                JOptionPane.showMessageDialog(this, "Enter payment amount.");
                return;
            }

            int billID    = ((ComboItem) billBox.getSelectedItem()).getId();
            double amount = Double.parseDouble(amountField.getText().trim());

            if(amount <= 0){
                JOptionPane.showMessageDialog(this, "Amount must be greater than zero.");
                return;
            }

            Connection conn            = DBConnection.getConnection();
            PreparedStatement balQuery = conn.prepareStatement(
                "SELECT Balance FROM billing WHERE BillingID=?"
            );
            balQuery.setInt(1, billID);
            ResultSet rs = balQuery.executeQuery();
            rs.next();
            double currentBalance = rs.getDouble("Balance");

            if(amount > currentBalance){
                JOptionPane.showMessageDialog(this,
                    "Amount exceeds balance. Maximum payable: ₱" +
                    String.format("%.2f", currentBalance));
                return;
            }

            double newBalance  = currentBalance - amount;
            boolean fullPaid   = newBalance <= 0;
            String paymentType = fullPaid ? "Full" : "Partial";
            String newStatus   = fullPaid ? "Paid" : "Partial";

            PreparedStatement stmt = conn.prepareStatement(
                "INSERT INTO payment(BillingID,AmountPaid,PaymentDate,PaymentMethod,PaymentType) " +
                "VALUES (?,?,CURDATE(),'Cash',?)"
            );
            stmt.setInt(1, billID);
            stmt.setDouble(2, amount);
            stmt.setString(3, paymentType);
            stmt.executeUpdate();

            PreparedStatement updateBill = conn.prepareStatement(
                "UPDATE billing SET Balance=?, Status=? WHERE BillingID=?"
            );
            updateBill.setDouble(1, newBalance);
            updateBill.setString(2, newStatus);
            updateBill.setInt(3, billID);
            updateBill.executeUpdate();

            JOptionPane.showMessageDialog(this,
                paymentType + " payment recorded.\n" +
                "Amount paid: ₱" + String.format("%.2f", amount) + "\n" +
                (fullPaid ? "Bill is now fully paid." :
                    "Remaining balance: ₱" + String.format("%.2f", newBalance))
            );

            amountField.setText("");
            loadPayments("ALL");
            loadBills();
            updateBalanceLabel();

        }catch(NumberFormatException e){
            JOptionPane.showMessageDialog(this, "Amount must be a valid number.");
        }catch(Exception e){ e.printStackTrace(); }
    }
}