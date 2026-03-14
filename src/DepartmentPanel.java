import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.sql.*;

public class DepartmentPanel extends JPanel {

    JTextField nameField;
    JTextField locationField;

    JTable table;
    DefaultTableModel model;

    int selectedID = -1;

    public DepartmentPanel(){

        setLayout(new BorderLayout(10,10));
        setBackground(UITheme.BACKGROUND);
        setBorder(BorderFactory.createEmptyBorder(15,15,15,15));

        JLabel title = new JLabel("Department Management");
        title.setFont(UITheme.TITLE_FONT);
        add(title, BorderLayout.NORTH);

        // Table
        model = new DefaultTableModel(){
            public boolean isCellEditable(int r, int c){
                return false;
            }
        };

        model.addColumn("DepartmentID");
        model.addColumn("Department Name");
        model.addColumn("Location");
        model.addColumn("Employees");

        table = new JTable(model);
        UITheme.styleTable(table);

        JPanel tableCard = UITheme.createCard("Departments");
        tableCard.add(new JScrollPane(table), BorderLayout.CENTER);
        add(tableCard, BorderLayout.CENTER);

        // Form
        JPanel formCard = UITheme.createCard("Department Information");
        JPanel form = new JPanel(new GridLayout(2,3,10,10));

        nameField     = new JTextField();
        locationField = new JTextField();

        JButton addBtn    = UITheme.createButton("Add");
        JButton updateBtn = UITheme.createButton("Update");
        JButton deleteBtn = UITheme.createButton("Delete");

        form.add(new JLabel("Department Name"));
        form.add(new JLabel("Location"));
        form.add(new JLabel(""));

        form.add(nameField);
        form.add(locationField);

        JPanel btnPanel = new JPanel();
        btnPanel.add(addBtn);
        btnPanel.add(updateBtn);
        btnPanel.add(deleteBtn);
        form.add(btnPanel);

        formCard.add(form, BorderLayout.CENTER);
        add(formCard, BorderLayout.SOUTH);

        loadDepartments();

        table.getSelectionModel().addListSelectionListener(e -> fillFields());
        addBtn.addActionListener(e -> addDepartment());
        updateBtn.addActionListener(e -> updateDepartment());
        deleteBtn.addActionListener(e -> deleteDepartment());
    }

    public void loadDepartments(){
        try{
            Connection conn = DBConnection.getConnection();
            Statement stmt  = conn.createStatement();
            ResultSet rs    = stmt.executeQuery(
                "SELECT d.DepartmentID, d.DepartmentName, d.Location, " +
                "COUNT(e.EmployeeID) AS EmployeeCount " +
                "FROM department d " +
                "LEFT JOIN employee e ON d.DepartmentID=e.DepartmentID " +
                "GROUP BY d.DepartmentID, d.DepartmentName, d.Location"
            );

            model.setRowCount(0);

            while(rs.next()){
                model.addRow(new Object[]{
                    rs.getInt(1),
                    rs.getString(2),
                    rs.getString(3),
                    rs.getInt(4)
                });
            }
        }catch(Exception e){
            e.printStackTrace();
        }
    }

    void fillFields(){
        int row = table.getSelectedRow();
        if(row == -1) return;

        selectedID = (int) model.getValueAt(row, 0);
        nameField.setText(model.getValueAt(row, 1).toString());
        locationField.setText(model.getValueAt(row, 2).toString());
    }

    void addDepartment(){
        String name     = nameField.getText().trim();
        String location = locationField.getText().trim();

        if(name.isEmpty()){
            JOptionPane.showMessageDialog(this, "Department name is required.");
            return;
        }

        try{
            Connection conn      = DBConnection.getConnection();
            PreparedStatement ps = conn.prepareStatement(
                "INSERT INTO department(DepartmentName, Location) VALUES (?,?)"
            );
            ps.setString(1, name);
            ps.setString(2, location);
            ps.executeUpdate();

            clearFields();
            loadDepartments();

        }catch(Exception e){
            e.printStackTrace();
        }
    }

    void updateDepartment(){
        if(selectedID == -1){
            JOptionPane.showMessageDialog(this, "Select a department to update.");
            return;
        }

        String name     = nameField.getText().trim();
        String location = locationField.getText().trim();

        if(name.isEmpty()){
            JOptionPane.showMessageDialog(this, "Department name is required.");
            return;
        }

        try{
            Connection conn      = DBConnection.getConnection();
            PreparedStatement ps = conn.prepareStatement(
                "UPDATE department SET DepartmentName=?, Location=? WHERE DepartmentID=?"
            );
            ps.setString(1, name);
            ps.setString(2, location);
            ps.setInt(3, selectedID);
            ps.executeUpdate();

            clearFields();
            loadDepartments();

        }catch(Exception e){
            e.printStackTrace();
        }
    }

    void deleteDepartment(){
        if(selectedID == -1){
            JOptionPane.showMessageDialog(this, "Select a department to delete.");
            return;
        }

        try{
            Connection conn = DBConnection.getConnection();

            // Block if department still has employees
            PreparedStatement check = conn.prepareStatement(
                "SELECT COUNT(*) FROM employee WHERE DepartmentID=?"
            );
            check.setInt(1, selectedID);
            ResultSet rs = check.executeQuery();
            rs.next();

            int empCount = rs.getInt(1);

            if(empCount > 0){
                JOptionPane.showMessageDialog(this,
                    "Cannot delete — this department still has " + empCount +
                    " employee(s) assigned.\n" +
                    "Reassign or remove them first.",
                    "Delete Blocked",
                    JOptionPane.WARNING_MESSAGE
                );
                return;
            }

            int confirm = JOptionPane.showConfirmDialog(this,
                "Delete department \"" + nameField.getText() + "\"? This cannot be undone.",
                "Confirm Delete",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE
            );

            if(confirm != JOptionPane.YES_OPTION) return;

            PreparedStatement ps = conn.prepareStatement(
                "DELETE FROM department WHERE DepartmentID=?"
            );
            ps.setInt(1, selectedID);
            ps.executeUpdate();

            clearFields();
            loadDepartments();

        }catch(Exception e){
            e.printStackTrace();
            JOptionPane.showMessageDialog(this,
                "Delete failed: " + e.getMessage(),
                "Error",
                JOptionPane.ERROR_MESSAGE
            );
        }
    }

    void clearFields(){
        nameField.setText("");
        locationField.setText("");
        selectedID = -1;
    }
}