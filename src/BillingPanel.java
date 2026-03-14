import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.sql.*;

public class BillingPanel extends JPanel {

    JComboBox<ComboItem> visitBox;

    JTextField consultationField;
    JTextField procedureField;
    JTextField roomDaysField;
    JTextField roomRateField;

    JTable table;
    DefaultTableModel model;

    public BillingPanel(){

        setLayout(new BorderLayout(10,10));
        setBackground(UITheme.BACKGROUND);
        setBorder(BorderFactory.createEmptyBorder(15,15,15,15));

        JLabel title = new JLabel("Billing Management");
        title.setFont(UITheme.TITLE_FONT);
        add(title, BorderLayout.NORTH);

        JPanel formCard = UITheme.createCard("Generate Bill");
        JPanel formPanel = new JPanel(new GridLayout(3,4,10,8));

        visitBox          = new JComboBox<>();
        consultationField = new JTextField();
        procedureField    = new JTextField("0");
        roomDaysField     = new JTextField("0");
        roomRateField     = new JTextField("0");

        formPanel.add(new JLabel("Visit"));
        formPanel.add(visitBox);
        formPanel.add(new JLabel("Consultation Fee (₱)"));
        formPanel.add(consultationField);

        formPanel.add(new JLabel("Procedure Fee (₱)"));
        formPanel.add(procedureField);
        formPanel.add(new JLabel("Room Days"));
        formPanel.add(roomDaysField);

        formPanel.add(new JLabel("Room Rate per Day (₱)"));
        formPanel.add(roomRateField);
        formPanel.add(new JLabel(""));

        JButton createBtn = UITheme.createButton("Generate Bill");
        formPanel.add(createBtn);

        formCard.add(formPanel, BorderLayout.CENTER);
        add(formCard, BorderLayout.NORTH);

        model = new DefaultTableModel(){
            public boolean isCellEditable(int r, int c){ return false; }
        };

        model.addColumn("BillingID");
        model.addColumn("VisitID");
        model.addColumn("Patient");
        model.addColumn("Total");
        model.addColumn("Balance");
        model.addColumn("Status");

        table = new JTable(model);
        UITheme.styleTable(table);

        JPanel tableCard = UITheme.createCard("Bills");
        tableCard.add(new JScrollPane(table), BorderLayout.CENTER);
        add(tableCard, BorderLayout.CENTER);

        loadVisits();
        loadBills();

        visitBox.addActionListener(e -> prefillConsultationFee());
        createBtn.addActionListener(e -> createBill());
    }

    void prefillConsultationFee(){
        try{
            if(visitBox.getSelectedItem() == null) return;
            int visitID = ((ComboItem) visitBox.getSelectedItem()).getId();

            Connection conn = DBConnection.getConnection();

            // Clear field first
            consultationField.setText("");

            // Check visit type — if Medicine Purchase, skip prefill
            String visitType = getVisitType(visitID, conn);
            if(visitType.equals("Medicine Purchase")){
                consultationField.setEnabled(false);
                consultationField.setText("N/A");
                return;
            }

            consultationField.setEnabled(true);

            PreparedStatement ps = conn.prepareStatement(
                "SELECT e.ConsultationFee FROM visit v " +
                "JOIN employee e ON v.EmployeeID=e.EmployeeID " +
                "WHERE v.VisitID=?"
            );
            ps.setInt(1, visitID);
            ResultSet rs = ps.executeQuery();

            if(rs.next()){
                double fee = rs.getDouble("ConsultationFee");
                consultationField.setText(fee == 0 ? "" : String.valueOf(fee));
            }
        }catch(Exception e){ e.printStackTrace(); }
    }

    String getVisitType(int visitID, Connection conn){
        try{
            PreparedStatement ps = conn.prepareStatement(
                "SELECT VisitType FROM visit WHERE VisitID=?"
            );
            ps.setInt(1, visitID);
            ResultSet rs = ps.executeQuery();
            if(rs.next()) return rs.getString("VisitType");
        }catch(Exception e){ e.printStackTrace(); }
        return "";
    }

    public void loadVisits(){
        try{
            Connection conn = DBConnection.getConnection();
            ResultSet rs    = conn.createStatement().executeQuery(
                "SELECT v.VisitID, p.PatientName " +
                "FROM visit v JOIN patient p ON v.PatientID=p.PatientID " +
                "WHERE v.VisitID NOT IN (SELECT VisitID FROM billing)"
            );

            visitBox.removeAllItems();

            while(rs.next()){
                visitBox.addItem(new ComboItem(
                    rs.getInt("VisitID"),
                    "Visit #" + rs.getInt("VisitID") + " — " + rs.getString("PatientName")
                ));
            }

            prefillConsultationFee();
        }catch(Exception e){ e.printStackTrace(); }
    }

    void createBill(){
        try{
            if(visitBox.getSelectedItem() == null){
                JOptionPane.showMessageDialog(this, "No visits available to bill.");
                return;
            }

            Connection conn = DBConnection.getConnection();
            int visitID     = ((ComboItem) visitBox.getSelectedItem()).getId();
            String visitType = getVisitType(visitID, conn);

            // Only require consultation fee for non-Medicine Purchase visits
            if(consultationField.getText().trim().isEmpty() &&
               !visitType.equals("Medicine Purchase")){
                JOptionPane.showMessageDialog(this, "Please enter the consultation fee.");
                return;
            }

            // Medicine cost using actual unit price per medicine
            PreparedStatement medQuery = conn.prepareStatement(
                "SELECT IFNULL(SUM(sid.Quantity * ms.UnitPrice), 0) AS total " +
                "FROM supply_issue si " +
                "JOIN supply_issue_details sid ON si.SupplyIssueID=sid.SupplyIssueID " +
                "JOIN medical_supply ms ON sid.SupplyID=ms.SupplyID " +
                "WHERE si.VisitID=?"
            );
            medQuery.setInt(1, visitID);
            ResultSet rs = medQuery.executeQuery();
            rs.next();
            double medicineCost = rs.getDouble("total");

            // Consultation fee — 0 if Medicine Purchase
            double consultationFee = 0;
            if(!visitType.equals("Medicine Purchase") &&
               !consultationField.getText().trim().isEmpty()){
                consultationFee = Double.parseDouble(consultationField.getText().trim());
            }

            double procedureFee = procedureField.getText().trim().isEmpty() ? 0 :
                                  Double.parseDouble(procedureField.getText().trim());
            double roomDays     = roomDaysField.getText().trim().isEmpty() ? 0 :
                                  Double.parseDouble(roomDaysField.getText().trim());
            double roomRate     = roomRateField.getText().trim().isEmpty() ? 0 :
                                  Double.parseDouble(roomRateField.getText().trim());
            double roomFee      = roomDays * roomRate;
            double total        = medicineCost + consultationFee + procedureFee + roomFee;

            // Breakdown dialog
            String breakdown =
                "Visit Type:    " + visitType                                    + "\n" +
                "Medicine:      ₱" + String.format("%.2f", medicineCost)         + "\n" +
                "Consultation:  ₱" + String.format("%.2f", consultationFee)      + "\n" +
                "Procedure:     ₱" + String.format("%.2f", procedureFee)         + "\n" +
                "Room (" + (int)roomDays + " days × ₱" +
                    String.format("%.2f", roomRate) + "):  ₱" +
                    String.format("%.2f", roomFee)                               + "\n" +
                "─────────────────────\n" +
                "Total:         ₱" + String.format("%.2f", total);

            int confirm = JOptionPane.showConfirmDialog(this,
                breakdown, "Confirm Bill", JOptionPane.YES_NO_OPTION);
            if(confirm != JOptionPane.YES_OPTION) return;

            PreparedStatement stmt = conn.prepareStatement(
                "INSERT INTO billing(VisitID,BillingDate,TotalAmount,Balance,Status) " +
                "VALUES (?,CURDATE(),?,?,?)"
            );
            stmt.setInt(1, visitID);
            stmt.setDouble(2, total);
            stmt.setDouble(3, total);
            stmt.setString(4, "Unpaid");
            stmt.executeUpdate();

            JOptionPane.showMessageDialog(this,
                "Bill generated. Total: ₱" + String.format("%.2f", total));

            loadVisits();
            loadBills();

        }catch(NumberFormatException e){
            JOptionPane.showMessageDialog(this, "All fee fields must be valid numbers.");
        }catch(Exception e){ e.printStackTrace(); }
    }

    public void loadBills(){
        try{
            Connection conn = DBConnection.getConnection();
            ResultSet rs    = conn.createStatement().executeQuery(
                "SELECT b.BillingID,b.VisitID,p.PatientName,b.TotalAmount,b.Balance,b.Status " +
                "FROM billing b " +
                "JOIN visit v ON b.VisitID=v.VisitID " +
                "JOIN patient p ON v.PatientID=p.PatientID"
            );

            model.setRowCount(0);

            while(rs.next()){
                model.addRow(new Object[]{
                    rs.getInt(1),
                    rs.getInt(2),
                    rs.getString(3),
                    String.format("₱%.2f", rs.getDouble(4)),
                    String.format("₱%.2f", rs.getDouble(5)),
                    rs.getString(6)
                });
            }
        }catch(Exception e){ e.printStackTrace(); }
    }
}