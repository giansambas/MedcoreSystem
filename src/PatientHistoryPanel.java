import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.sql.*;

public class PatientHistoryPanel extends JPanel {

    JComboBox<ComboItem> patientBox;

    JTable table;
    DefaultTableModel model;

    public PatientHistoryPanel(){

        setLayout(new BorderLayout(10,10));
        setBackground(UITheme.BACKGROUND);
        setBorder(BorderFactory.createEmptyBorder(15,15,15,15));

        JLabel title = new JLabel("Patient History");
        title.setFont(UITheme.TITLE_FONT);
        add(title, BorderLayout.NORTH);

        JPanel formCard = UITheme.createCard("Select Patient");
        JPanel form = new JPanel();

        form.add(new JLabel("Patient"));
        patientBox = new JComboBox<>();
        patientBox.setPreferredSize(new Dimension(250,25));
        form.add(patientBox);

        JButton loadBtn = UITheme.createButton("Load History");
        form.add(loadBtn);

        formCard.add(form, BorderLayout.CENTER);
        add(formCard, BorderLayout.NORTH);

        model = new DefaultTableModel(){
            public boolean isCellEditable(int r, int c){
                return false;
            }
        };

        model.addColumn("VisitID");
        model.addColumn("Date");
        model.addColumn("Type");
        model.addColumn("Medicine");
        model.addColumn("Quantity");
        model.addColumn("Bill");
        model.addColumn("Status");

        table = new JTable(model);
        UITheme.styleTable(table);

        JPanel tableCard = UITheme.createCard("History");
        tableCard.add(new JScrollPane(table), BorderLayout.CENTER);
        add(tableCard, BorderLayout.CENTER);

        loadPatients();

        loadBtn.addActionListener(e -> loadHistory());
    }

    public void loadPatients(){
        try{
            Connection conn = DBConnection.getConnection();
            Statement stmt  = conn.createStatement();
            ResultSet rs    = stmt.executeQuery(
                "SELECT PatientID, PatientName FROM patient"
            );

            patientBox.removeAllItems();

            while(rs.next()){
                patientBox.addItem(new ComboItem(
                    rs.getInt("PatientID"),
                    rs.getString("PatientName")
                ));
            }
        }catch(Exception e){
            e.printStackTrace();
        }
    }

    void loadHistory(){
        try{
            if(patientBox.getSelectedItem() == null){
                JOptionPane.showMessageDialog(this, "No patients available.");
                return;
            }

            int patientID = ((ComboItem) patientBox.getSelectedItem()).getId();

            Connection conn      = DBConnection.getConnection();
            PreparedStatement ps = conn.prepareStatement(
                "SELECT v.VisitID,v.VisitDate,v.VisitType,ms.SupplyName," +
                "sid.Quantity,b.TotalAmount,b.Status " +
                "FROM visit v " +
                "LEFT JOIN supply_issue si ON v.VisitID=si.VisitID " +
                "LEFT JOIN supply_issue_details sid ON si.SupplyIssueID=sid.SupplyIssueID " +
                "LEFT JOIN medical_supply ms ON sid.SupplyID=ms.SupplyID " +
                "LEFT JOIN billing b ON v.VisitID=b.VisitID " +
                "WHERE v.PatientID=?"
            );
            ps.setInt(1, patientID);

            ResultSet rs = ps.executeQuery();
            model.setRowCount(0);

            while(rs.next()){
                model.addRow(new Object[]{
                    rs.getInt("VisitID"),
                    rs.getDate("VisitDate"),
                    rs.getString("VisitType"),
                    rs.getString("SupplyName"),
                    rs.getInt("Quantity"),
                    rs.getDouble("TotalAmount") == 0 ? "—" :
                        String.format("₱%.2f", rs.getDouble("TotalAmount")),
                    rs.getString("Status") == null ? "—" : rs.getString("Status")
                });
            }
        }catch(Exception e){
            e.printStackTrace();
        }
    }
}