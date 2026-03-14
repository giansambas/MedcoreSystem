import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.sql.*;

public class SupplyPanel extends JPanel {

    JTable table;

    JComboBox<ComboItem> visitBox;
    JComboBox<ComboItem> supplyBox;
    JComboBox<ComboItem> employeeBox;

    JTextField quantityField;
    JLabel     stockLabel;

    DefaultTableModel model;

    public SupplyPanel(){

        setLayout(new BorderLayout(10,10));
        setBackground(UITheme.BACKGROUND);
        setBorder(BorderFactory.createEmptyBorder(15,15,15,15));

        JLabel title = new JLabel("Dispense Medicine");
        title.setFont(UITheme.TITLE_FONT);
        add(title, BorderLayout.NORTH);

        JPanel formCard = UITheme.createCard("Issue Medicine");
        JPanel form = new JPanel(new GridLayout(2,4,10,8));

        visitBox    = new JComboBox<>();
        supplyBox   = new JComboBox<>();
        employeeBox = new JComboBox<>();

        stockLabel    = new JLabel("—");
        quantityField = new JTextField();

        form.add(new JLabel("Visit"));
        form.add(visitBox);
        form.add(new JLabel("Dispensed By"));
        form.add(employeeBox);

        form.add(new JLabel("Medicine"));
        form.add(supplyBox);
        form.add(new JLabel("Stock"));
        form.add(stockLabel);

        JPanel bottomForm = new JPanel(new GridLayout(1,4,10,8));
        bottomForm.add(new JLabel("Quantity"));
        bottomForm.add(quantityField);
        bottomForm.add(new JLabel(""));

        JButton issueBtn = UITheme.createButton("Dispense Medicine");
        bottomForm.add(issueBtn);

        JPanel formWrapper = new JPanel(new BorderLayout(0,8));
        formWrapper.setBackground(UITheme.CARD);
        formWrapper.add(form, BorderLayout.CENTER);
        formWrapper.add(bottomForm, BorderLayout.SOUTH);

        formCard.add(formWrapper, BorderLayout.CENTER);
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

        model.addColumn("IssueID");
        model.addColumn("Visit");
        model.addColumn("Patient");
        model.addColumn("Medicine");
        model.addColumn("Qty");
        model.addColumn("Unit Price");
        model.addColumn("Dispensed By");
        model.addColumn("Date");

        table = new JTable(model);
        UITheme.styleTable(table);

        JPanel tableCard = UITheme.createCard("Medicine Dispensed");
        tableCard.add(filterPanel, BorderLayout.NORTH);
        tableCard.add(new JScrollPane(table), BorderLayout.CENTER);
        add(tableCard, BorderLayout.CENTER);

        loadVisits();
        loadSupplies();
        loadEmployees();
        loadIssues("ALL");

        supplyBox.addActionListener(e -> updateStock());
        issueBtn.addActionListener(e -> issueMedicine());
        allBtn.addActionListener(e -> loadIssues("ALL"));
        todayBtn.addActionListener(e -> loadIssues("TODAY"));
        weekBtn.addActionListener(e -> loadIssues("WEEK"));
        monthBtn.addActionListener(e -> loadIssues("MONTH"));
    }

    public void loadVisits(){
        try{
            Connection conn = DBConnection.getConnection();
            ResultSet rs    = conn.createStatement().executeQuery(
                "SELECT v.VisitID, p.PatientName " +
                "FROM visit v JOIN patient p ON v.PatientID=p.PatientID"
            );
            visitBox.removeAllItems();
            while(rs.next()){
                visitBox.addItem(new ComboItem(
                    rs.getInt("VisitID"),
                    "Visit #" + rs.getInt("VisitID") + " — " + rs.getString("PatientName")
                ));
            }
        }catch(Exception e){ e.printStackTrace(); }
    }

    public void loadSupplies(){
        try{
            Connection conn = DBConnection.getConnection();
            ResultSet rs    = conn.createStatement().executeQuery(
                "SELECT SupplyID, SupplyName FROM medical_supply"
            );
            supplyBox.removeAllItems();
            while(rs.next()){
                supplyBox.addItem(new ComboItem(
                    rs.getInt("SupplyID"),
                    rs.getString("SupplyName")
                ));
            }
        }catch(Exception e){ e.printStackTrace(); }
    }

    public void loadEmployees(){
        try{
            Connection conn = DBConnection.getConnection();
            ResultSet rs    = conn.createStatement().executeQuery(
                "SELECT e.EmployeeID, CONCAT(e.EmployeeName,' (',d.DepartmentName,')') AS label " +
                "FROM employee e JOIN department d ON e.DepartmentID=d.DepartmentID"
            );
            employeeBox.removeAllItems();
            while(rs.next()){
                employeeBox.addItem(new ComboItem(
                    rs.getInt("EmployeeID"),
                    rs.getString("label")
                ));
            }
        }catch(Exception e){ e.printStackTrace(); }
    }

    void updateStock(){
        try{
            if(supplyBox.getSelectedItem() == null) return;
            int supplyID = ((ComboItem) supplyBox.getSelectedItem()).getId();

            Connection conn      = DBConnection.getConnection();
            PreparedStatement ps = conn.prepareStatement(
                "SELECT QuantityOnHand FROM inventory WHERE SupplyID=?"
            );
            ps.setInt(1, supplyID);
            ResultSet rs = ps.executeQuery();

            if(rs.next()) stockLabel.setText(rs.getInt(1) + "");
        }catch(Exception e){ e.printStackTrace(); }
    }

    public void loadIssues(String filter){
        try{
            String dateCondition;
            switch(filter){
                case "TODAY": dateCondition = "AND si.IssueDate = CURDATE()"; break;
                case "WEEK":  dateCondition = "AND YEARWEEK(si.IssueDate, 1) = YEARWEEK(CURDATE(), 1)"; break;
                case "MONTH": dateCondition = "AND MONTH(si.IssueDate) = MONTH(CURDATE()) AND YEAR(si.IssueDate) = YEAR(CURDATE())"; break;
                default:      dateCondition = ""; break;
            }

            Connection conn = DBConnection.getConnection();
            ResultSet rs    = conn.createStatement().executeQuery(
                "SELECT si.SupplyIssueID, v.VisitID, p.PatientName, ms.SupplyName, " +
                "sid.Quantity, ms.UnitPrice, e.EmployeeName, si.IssueDate " +
                "FROM supply_issue si " +
                "JOIN visit v ON si.VisitID=v.VisitID " +
                "JOIN patient p ON v.PatientID=p.PatientID " +
                "JOIN supply_issue_details sid ON si.SupplyIssueID=sid.SupplyIssueID " +
                "JOIN medical_supply ms ON sid.SupplyID=ms.SupplyID " +
                "JOIN employee e ON si.EmployeeID=e.EmployeeID " +
                "WHERE 1=1 " + dateCondition
            );

            model.setRowCount(0);

            while(rs.next()){
                model.addRow(new Object[]{
                    rs.getInt(1),
                    rs.getInt(2),
                    rs.getString(3),
                    rs.getString(4),
                    rs.getInt(5),
                    String.format("₱%.2f", rs.getDouble(6)),
                    rs.getString(7),
                    rs.getDate(8)
                });
            }
        }catch(Exception e){ e.printStackTrace(); }
    }

    public void loadIssues(){
        loadIssues("ALL");
    }

    void issueMedicine(){
        try{
            if(visitBox.getSelectedItem() == null){
                JOptionPane.showMessageDialog(this, "No visits available.");
                return;
            }
            if(supplyBox.getSelectedItem() == null){
                JOptionPane.showMessageDialog(this, "No medicines available.");
                return;
            }
            if(employeeBox.getSelectedItem() == null){
                JOptionPane.showMessageDialog(this, "Please select the dispensing employee.");
                return;
            }
            if(quantityField.getText().trim().isEmpty()){
                JOptionPane.showMessageDialog(this, "Enter a quantity.");
                return;
            }

            int visitID    = ((ComboItem) visitBox.getSelectedItem()).getId();
            int supplyID   = ((ComboItem) supplyBox.getSelectedItem()).getId();
            int employeeID = ((ComboItem) employeeBox.getSelectedItem()).getId();
            int quantity   = Integer.parseInt(quantityField.getText().trim());

            if(quantity <= 0){
                JOptionPane.showMessageDialog(this, "Quantity must be greater than zero.");
                return;
            }

            int stock = Integer.parseInt(
                stockLabel.getText().equals("—") ? "0" : stockLabel.getText()
            );

            if(quantity > stock){
                JOptionPane.showMessageDialog(this,
                    "Not enough stock. Available: " + stock);
                return;
            }

            Connection conn = DBConnection.getConnection();

            PreparedStatement issue = conn.prepareStatement(
                "INSERT INTO supply_issue(VisitID,IssueDate,EmployeeID) VALUES (?,CURDATE(),?)",
                Statement.RETURN_GENERATED_KEYS
            );
            issue.setInt(1, visitID);
            issue.setInt(2, employeeID);
            issue.executeUpdate();

            ResultSet keys = issue.getGeneratedKeys();
            keys.next();
            int issueID = keys.getInt(1);

            PreparedStatement detail = conn.prepareStatement(
                "INSERT INTO supply_issue_details VALUES (NULL,?,?,?)"
            );
            detail.setInt(1, issueID);
            detail.setInt(2, supplyID);
            detail.setInt(3, quantity);
            detail.executeUpdate();

            PreparedStatement stockUpdate = conn.prepareStatement(
                "UPDATE inventory SET QuantityOnHand = QuantityOnHand - ? WHERE SupplyID=?"
            );
            stockUpdate.setInt(1, quantity);
            stockUpdate.setInt(2, supplyID);
            stockUpdate.executeUpdate();

            quantityField.setText("");
            loadIssues("ALL");
            updateStock();

        }catch(NumberFormatException e){
            JOptionPane.showMessageDialog(this, "Quantity must be a valid number.");
        }catch(Exception e){ e.printStackTrace(); }
    }
}