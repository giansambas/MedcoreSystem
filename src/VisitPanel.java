import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.sql.*;
import java.time.LocalDate;

public class VisitPanel extends JPanel {

    JTable table;

    JComboBox<ComboItem> patientBox;
    JComboBox<ComboItem> employeeBox;
    JComboBox<String>    typeBox;

    JTextField dateField;

    DefaultTableModel model;

    public VisitPanel(){

        setLayout(new BorderLayout(10,10));
        setBackground(UITheme.BACKGROUND);
        setBorder(BorderFactory.createEmptyBorder(15,15,15,15));

        JLabel title = new JLabel("Visit Management");
        title.setFont(UITheme.TITLE_FONT);
        add(title, BorderLayout.NORTH);

        // Initialize fields first
        patientBox  = new JComboBox<>();
        employeeBox = new JComboBox<>();
        typeBox     = new JComboBox<>(new String[]{
            "Checkup","Consultation","Medicine Purchase","Follow-up","Emergency"
        });

        dateField = new JTextField(10);
        dateField.setText(LocalDate.now().toString());
        dateField.setEditable(false);

        JPanel formCard = UITheme.createCard("Create Visit");

        JPanel form = new JPanel(new GridLayout(2,4,10,10));

        form.add(new JLabel("Patient"));
        form.add(new JLabel("Employee"));
        form.add(new JLabel("Date"));
        form.add(new JLabel("Type"));

        form.add(patientBox);
        form.add(employeeBox);
        form.add(dateField);
        form.add(typeBox);

        JButton addBtn = UITheme.createButton("Add Visit");

        JPanel btnPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        btnPanel.setBackground(Color.WHITE);
        btnPanel.add(addBtn);

        formCard.add(form, BorderLayout.CENTER);
        formCard.add(btnPanel, BorderLayout.SOUTH);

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
            public boolean isCellEditable(int row, int column){ return false; }
        };

        model.addColumn("VisitID");
        model.addColumn("Patient");
        model.addColumn("Employee");
        model.addColumn("Date");
        model.addColumn("Type");

        table = new JTable(model);
        UITheme.styleTable(table);

        JPanel tableCard = UITheme.createCard("Visits");
        tableCard.add(filterPanel, BorderLayout.NORTH);
        tableCard.add(new JScrollPane(table), BorderLayout.CENTER);
        add(tableCard, BorderLayout.CENTER);

        loadPatients();
        loadEmployees();
        loadVisits("ALL");

        addBtn.addActionListener(e -> addVisit());
        allBtn.addActionListener(e -> loadVisits("ALL"));
        todayBtn.addActionListener(e -> loadVisits("TODAY"));
        weekBtn.addActionListener(e -> loadVisits("WEEK"));
        monthBtn.addActionListener(e -> loadVisits("MONTH"));
    }

    public void loadPatients(){
        try{
            Connection conn = DBConnection.getConnection();
            ResultSet rs    = conn.createStatement().executeQuery(
                "SELECT PatientID, PatientName FROM patient"
            );
            patientBox.removeAllItems();
            while(rs.next()){
                patientBox.addItem(new ComboItem(
                    rs.getInt("PatientID"),
                    rs.getString("PatientName")
                ));
            }
        }catch(Exception e){ e.printStackTrace(); }
    }

    public void loadEmployees(){
        try{
            Connection conn = DBConnection.getConnection();
            ResultSet rs    = conn.createStatement().executeQuery(
                "SELECT e.EmployeeID, CONCAT(e.EmployeeName,' (',d.DepartmentName,')') AS emp " +
                "FROM employee e JOIN department d ON e.DepartmentID=d.DepartmentID"
            );
            employeeBox.removeAllItems();
            while(rs.next()){
                employeeBox.addItem(new ComboItem(
                    rs.getInt("EmployeeID"),
                    rs.getString("emp")
                ));
            }
        }catch(Exception e){ e.printStackTrace(); }
    }

    public void loadVisits(String filter){
        try{
            String dateCondition;
            switch(filter){
                case "TODAY": dateCondition = "WHERE v.VisitDate = CURDATE()"; break;
                case "WEEK":  dateCondition = "WHERE YEARWEEK(v.VisitDate, 1) = YEARWEEK(CURDATE(), 1)"; break;
                case "MONTH": dateCondition = "WHERE MONTH(v.VisitDate) = MONTH(CURDATE()) AND YEAR(v.VisitDate) = YEAR(CURDATE())"; break;
                default:      dateCondition = ""; break;
            }

            Connection conn = DBConnection.getConnection();
            ResultSet rs    = conn.createStatement().executeQuery(
                "SELECT v.VisitID,p.PatientName,e.EmployeeName,v.VisitDate,v.VisitType " +
                "FROM visit v " +
                "JOIN patient p ON v.PatientID=p.PatientID " +
                "JOIN employee e ON v.EmployeeID=e.EmployeeID " +
                dateCondition
            );

            model.setRowCount(0);

            while(rs.next()){
                model.addRow(new Object[]{
                    rs.getInt(1),
                    rs.getString(2),
                    rs.getString(3),
                    rs.getDate(4),
                    rs.getString(5)
                });
            }
        }catch(Exception e){ e.printStackTrace(); }
    }

    public void loadVisits(){
        loadVisits("ALL");
    }

    void addVisit(){
        if(patientBox.getSelectedItem() == null){
            JOptionPane.showMessageDialog(this, "No patients available.");
            return;
        }
        if(employeeBox.getSelectedItem() == null){
            JOptionPane.showMessageDialog(this, "No employees available.");
            return;
        }

        try{
            int patientID  = ((ComboItem) patientBox.getSelectedItem()).getId();
            int employeeID = ((ComboItem) employeeBox.getSelectedItem()).getId();

            Connection conn      = DBConnection.getConnection();
            PreparedStatement ps = conn.prepareStatement(
                "INSERT INTO visit(PatientID,EmployeeID,VisitDate,VisitType) VALUES (?,?,?,?)"
            );
            ps.setInt(1, patientID);
            ps.setInt(2, employeeID);
            ps.setString(3, dateField.getText());
            ps.setString(4, typeBox.getSelectedItem().toString());
            ps.executeUpdate();

            loadVisits("ALL");
        }catch(Exception e){ e.printStackTrace(); }
    }
}