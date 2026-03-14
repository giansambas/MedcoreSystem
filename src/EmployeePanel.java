import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;
import javax.swing.event.*;
import java.awt.*;
import java.sql.*;

public class EmployeePanel extends JPanel {

    JTextField nameField;
    JTextField searchField;
    JTextField feeField;

    JComboBox<ComboItem> departmentBox;
    JComboBox<String>    roleBox;

    JTable table;
    DefaultTableModel model;
    TableRowSorter<DefaultTableModel> sorter;

    int selectedID = -1;

    public EmployeePanel(){

        setLayout(new BorderLayout(10,10));
        setBackground(UITheme.BACKGROUND);
        setBorder(BorderFactory.createEmptyBorder(15,15,15,15));

        JLabel title = new JLabel("Employee Management");
        title.setFont(UITheme.TITLE_FONT);
        add(title, BorderLayout.NORTH);

        JPanel centerPanel = new JPanel(new BorderLayout(10,10));
        centerPanel.setBackground(UITheme.BACKGROUND);

        JPanel searchPanel = UITheme.createCard("Search");
        searchField = new JTextField();
        searchPanel.add(searchField, BorderLayout.CENTER);
        centerPanel.add(searchPanel, BorderLayout.NORTH);

        model = new DefaultTableModel(){
            public boolean isCellEditable(int r, int c){
                return false;
            }
        };

        model.addColumn("EmployeeID");
        model.addColumn("Name");
        model.addColumn("Role");
        model.addColumn("Department");
        model.addColumn("Consultation Fee");

        table = new JTable(model);
        UITheme.styleTable(table);

        sorter = new TableRowSorter<>(model);
        table.setRowSorter(sorter);

        JPanel tableCard = UITheme.createCard("Employee List");
        tableCard.add(new JScrollPane(table), BorderLayout.CENTER);
        centerPanel.add(tableCard, BorderLayout.CENTER);
        add(centerPanel, BorderLayout.CENTER);

        JPanel formCard = UITheme.createCard("Employee Information");
        JPanel form = new JPanel(new GridLayout(2,6,10,10));

        nameField     = new JTextField();
        feeField      = new JTextField("0.00");
        departmentBox = new JComboBox<>();
        roleBox       = new JComboBox<>(new String[]{
            "Doctor","Nurse","Pharmacist",
            "Receptionist","Technician","Administrator"
        });

        JButton addBtn        = UITheme.createButton("Add");
        JButton updateBtn     = UITheme.createButton("Update");
        JButton deleteBtn     = UITheme.createButton("Delete");
        JButton manageDeptBtn = UITheme.createButton("Manage Departments");

        form.add(new JLabel("Name"));
        form.add(new JLabel("Role"));
        form.add(new JLabel("Department"));
        form.add(new JLabel("Consultation Fee (₱)"));
        form.add(new JLabel(""));
        form.add(new JLabel(""));

        form.add(nameField);
        form.add(roleBox);
        form.add(departmentBox);
        form.add(feeField);

        JPanel btnPanel = new JPanel();
        btnPanel.add(addBtn);
        btnPanel.add(updateBtn);
        btnPanel.add(deleteBtn);
        btnPanel.add(manageDeptBtn);
        form.add(btnPanel);
        form.add(new JLabel(""));

        formCard.add(form, BorderLayout.CENTER);
        add(formCard, BorderLayout.SOUTH);

        loadDepartments();
        loadEmployees();

        table.getSelectionModel().addListSelectionListener(e -> fillFields());
        addBtn.addActionListener(e -> addEmployee());
        updateBtn.addActionListener(e -> updateEmployee());
        deleteBtn.addActionListener(e -> deleteEmployee());
        manageDeptBtn.addActionListener(e -> openDepartmentDialog());

        searchField.getDocument().addDocumentListener(new DocumentListener(){
            public void insertUpdate(DocumentEvent e)  { filter(); }
            public void removeUpdate(DocumentEvent e)  { filter(); }
            public void changedUpdate(DocumentEvent e) { filter(); }
        });
    }

    void openDepartmentDialog(){
        JDialog dialog = new JDialog(
            SwingUtilities.getWindowAncestor(this),
            "Manage Departments",
            java.awt.Dialog.ModalityType.APPLICATION_MODAL
        );
        dialog.setSize(500,400);
        dialog.setLocationRelativeTo(this);
        dialog.setLayout(new BorderLayout(10,10));

        DefaultTableModel deptModel = new DefaultTableModel(){
            public boolean isCellEditable(int r, int c){ return false; }
        };
        deptModel.addColumn("ID");
        deptModel.addColumn("Department Name");
        deptModel.addColumn("Employees");

        JTable deptTable = new JTable(deptModel);
        UITheme.styleTable(deptTable);

        JTextField deptNameField = new JTextField(12);
        int[] selectedDeptID     = {-1};

        JButton deptAddBtn    = UITheme.createButton("Add");
        JButton deptUpdateBtn = UITheme.createButton("Update");
        JButton deptDeleteBtn = UITheme.createButton("Delete");

        JPanel deptForm = new JPanel();
        deptForm.add(new JLabel("Name"));
        deptForm.add(deptNameField);
        deptForm.add(deptAddBtn);
        deptForm.add(deptUpdateBtn);
        deptForm.add(deptDeleteBtn);

        dialog.add(new JScrollPane(deptTable), BorderLayout.CENTER);
        dialog.add(deptForm, BorderLayout.SOUTH);

        Runnable loadDepts = () -> {
            try{
                Connection conn = DBConnection.getConnection();
                ResultSet rs = conn.createStatement().executeQuery(
                    "SELECT d.DepartmentID, d.DepartmentName, COUNT(e.EmployeeID) AS cnt " +
                    "FROM department d " +
                    "LEFT JOIN employee e ON d.DepartmentID=e.DepartmentID " +
                    "GROUP BY d.DepartmentID, d.DepartmentName"
                );
                deptModel.setRowCount(0);
                while(rs.next()){
                    deptModel.addRow(new Object[]{
                        rs.getInt(1),
                        rs.getString(2),
                        rs.getInt(3)
                    });
                }
            }catch(Exception ex){ ex.printStackTrace(); }
        };

        loadDepts.run();

        deptTable.getSelectionModel().addListSelectionListener(e -> {
            int row = deptTable.getSelectedRow();
            if(row == -1) return;
            selectedDeptID[0] = (int) deptModel.getValueAt(row, 0);
            deptNameField.setText(deptModel.getValueAt(row, 1).toString());
        });

        deptAddBtn.addActionListener(e -> {
            String name = deptNameField.getText().trim();
            if(name.isEmpty()){
                JOptionPane.showMessageDialog(dialog, "Department name is required.");
                return;
            }
            try{
                Connection conn      = DBConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(
                    "INSERT INTO department(DepartmentName) VALUES (?)"
                );
                ps.setString(1, name);
                ps.executeUpdate();
                deptNameField.setText("");
                selectedDeptID[0] = -1;
                loadDepts.run();
                loadDepartments();
            }catch(Exception ex){ ex.printStackTrace(); }
        });

        deptUpdateBtn.addActionListener(e -> {
            if(selectedDeptID[0] == -1){
                JOptionPane.showMessageDialog(dialog, "Select a department to update.");
                return;
            }
            String name = deptNameField.getText().trim();
            if(name.isEmpty()){
                JOptionPane.showMessageDialog(dialog, "Department name is required.");
                return;
            }
            try{
                Connection conn      = DBConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(
                    "UPDATE department SET DepartmentName=? WHERE DepartmentID=?"
                );
                ps.setString(1, name);
                ps.setInt(2, selectedDeptID[0]);
                ps.executeUpdate();
                deptNameField.setText("");
                selectedDeptID[0] = -1;
                loadDepts.run();
                loadDepartments();
            }catch(Exception ex){ ex.printStackTrace(); }
        });

        deptDeleteBtn.addActionListener(e -> {
            if(selectedDeptID[0] == -1){
                JOptionPane.showMessageDialog(dialog, "Select a department to delete.");
                return;
            }
            try{
                Connection conn         = DBConnection.getConnection();
                PreparedStatement check = conn.prepareStatement(
                    "SELECT COUNT(*) FROM employee WHERE DepartmentID=?"
                );
                check.setInt(1, selectedDeptID[0]);
                ResultSet rs = check.executeQuery();
                rs.next();
                if(rs.getInt(1) > 0){
                    JOptionPane.showMessageDialog(dialog,
                        "Cannot delete — department still has employees assigned.",
                        "Delete Blocked", JOptionPane.WARNING_MESSAGE);
                    return;
                }
                int confirm = JOptionPane.showConfirmDialog(dialog,
                    "Delete \"" + deptNameField.getText() + "\"? This cannot be undone.",
                    "Confirm Delete", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
                if(confirm != JOptionPane.YES_OPTION) return;

                PreparedStatement ps = conn.prepareStatement(
                    "DELETE FROM department WHERE DepartmentID=?"
                );
                ps.setInt(1, selectedDeptID[0]);
                ps.executeUpdate();
                deptNameField.setText("");
                selectedDeptID[0] = -1;
                loadDepts.run();
                loadDepartments();
            }catch(Exception ex){
                ex.printStackTrace();
                JOptionPane.showMessageDialog(dialog,
                    "Delete failed: " + ex.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
            }
        });

        dialog.setVisible(true);
    }

    void filter(){
        String text = searchField.getText().trim();
        sorter.setRowFilter(text.isEmpty() ? null : RowFilter.regexFilter("(?i)" + text));
    }

    public void loadDepartments(){
        try{
            Connection conn = DBConnection.getConnection();
            ResultSet rs    = conn.createStatement().executeQuery(
                "SELECT DepartmentID, DepartmentName FROM department"
            );
            departmentBox.removeAllItems();
            while(rs.next()){
                departmentBox.addItem(new ComboItem(
                    rs.getInt("DepartmentID"),
                    rs.getString("DepartmentName")
                ));
            }
        }catch(Exception e){ e.printStackTrace(); }
    }

    public void loadEmployees(){
        try{
            Connection conn = DBConnection.getConnection();
            ResultSet rs    = conn.createStatement().executeQuery(
                "SELECT e.EmployeeID, e.EmployeeName, e.Role, d.DepartmentName, e.ConsultationFee " +
                "FROM employee e " +
                "JOIN department d ON e.DepartmentID=d.DepartmentID"
            );
            model.setRowCount(0);
            while(rs.next()){
                model.addRow(new Object[]{
                    rs.getInt(1),
                    rs.getString(2),
                    rs.getString(3),
                    rs.getString(4),
                    String.format("₱%.2f", rs.getDouble(5))
                });
            }
        }catch(Exception e){ e.printStackTrace(); }
    }

    void fillFields(){
        int row = table.getSelectedRow();
        if(row == -1) return;
        row = table.convertRowIndexToModel(row);
        selectedID = (int) model.getValueAt(row, 0);
        nameField.setText(model.getValueAt(row, 1).toString());

        String role = model.getValueAt(row, 2).toString();
        for(int i = 0; i < roleBox.getItemCount(); i++){
            if(roleBox.getItemAt(i).equals(role)){
                roleBox.setSelectedIndex(i);
                break;
            }
        }

        String dept = model.getValueAt(row, 3).toString();
        for(int i = 0; i < departmentBox.getItemCount(); i++){
            if(departmentBox.getItemAt(i).toString().equals(dept)){
                departmentBox.setSelectedIndex(i);
                break;
            }
        }

        // Strip ₱ sign before putting in field
        String fee = model.getValueAt(row, 4).toString().replace("₱","").trim();
        feeField.setText(fee);
    }

    void addEmployee(){
        String name = nameField.getText().trim();
        if(name.isEmpty()){
            JOptionPane.showMessageDialog(this, "Employee name is required.");
            return;
        }
        if(departmentBox.getSelectedItem() == null){
            JOptionPane.showMessageDialog(this, "Please add a department first.");
            return;
        }
        try{
            double fee = feeField.getText().trim().isEmpty() ? 0 :
                         Double.parseDouble(feeField.getText().trim());

            Connection conn      = DBConnection.getConnection();
            PreparedStatement ps = conn.prepareStatement(
                "INSERT INTO employee(EmployeeName,DepartmentID,Role,ConsultationFee) VALUES (?,?,?,?)"
            );
            ps.setString(1, name);
            ps.setInt(2, ((ComboItem) departmentBox.getSelectedItem()).getId());
            ps.setString(3, roleBox.getSelectedItem().toString());
            ps.setDouble(4, fee);
            ps.executeUpdate();
            clearFields();
            loadEmployees();
        }catch(NumberFormatException e){
            JOptionPane.showMessageDialog(this, "Consultation fee must be a valid number.");
        }catch(Exception e){ e.printStackTrace(); }
    }

    void updateEmployee(){
        if(selectedID == -1){
            JOptionPane.showMessageDialog(this, "Select an employee to update.");
            return;
        }
        String name = nameField.getText().trim();
        if(name.isEmpty()){
            JOptionPane.showMessageDialog(this, "Employee name is required.");
            return;
        }
        try{
            double fee = feeField.getText().trim().isEmpty() ? 0 :
                         Double.parseDouble(feeField.getText().trim());

            Connection conn      = DBConnection.getConnection();
            PreparedStatement ps = conn.prepareStatement(
                "UPDATE employee SET EmployeeName=?,DepartmentID=?,Role=?,ConsultationFee=? " +
                "WHERE EmployeeID=?"
            );
            ps.setString(1, name);
            ps.setInt(2, ((ComboItem) departmentBox.getSelectedItem()).getId());
            ps.setString(3, roleBox.getSelectedItem().toString());
            ps.setDouble(4, fee);
            ps.setInt(5, selectedID);
            ps.executeUpdate();
            clearFields();
            loadEmployees();
        }catch(NumberFormatException e){
            JOptionPane.showMessageDialog(this, "Consultation fee must be a valid number.");
        }catch(Exception e){ e.printStackTrace(); }
    }

    void deleteEmployee(){
        if(selectedID == -1){
            JOptionPane.showMessageDialog(this, "Select an employee to delete.");
            return;
        }
        try{
            Connection conn         = DBConnection.getConnection();
            PreparedStatement check = conn.prepareStatement(
                "SELECT COUNT(*) FROM visit WHERE EmployeeID=?"
            );
            check.setInt(1, selectedID);
            ResultSet rs = check.executeQuery();
            rs.next();
            if(rs.getInt(1) > 0){
                JOptionPane.showMessageDialog(this,
                    "Cannot delete — this employee is assigned to " + rs.getInt(1) +
                    " visit record(s).\nReassign those visits first.",
                    "Delete Blocked", JOptionPane.WARNING_MESSAGE);
                return;
            }
            int confirm = JOptionPane.showConfirmDialog(this,
                "Delete employee \"" + nameField.getText() + "\"? This cannot be undone.",
                "Confirm Delete", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
            if(confirm != JOptionPane.YES_OPTION) return;

            PreparedStatement ps = conn.prepareStatement(
                "DELETE FROM employee WHERE EmployeeID=?"
            );
            ps.setInt(1, selectedID);
            ps.executeUpdate();
            clearFields();
            loadEmployees();
        }catch(Exception e){
            e.printStackTrace();
            JOptionPane.showMessageDialog(this,
                "Delete failed: " + e.getMessage(),
                "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    void clearFields(){
        nameField.setText("");
        feeField.setText("0.00");
        selectedID = -1;
    }
}