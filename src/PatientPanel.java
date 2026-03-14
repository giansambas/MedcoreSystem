import javax.swing.*;
import javax.swing.table.TableRowSorter;
import javax.swing.table.DefaultTableModel;
import javax.swing.event.*;
import java.awt.*;
import java.sql.*;

public class PatientPanel extends JPanel {

    JTextField nameField;
    JTextField phoneField;
    JTextField searchField;

    JTable table;
    DefaultTableModel model;

    TableRowSorter<DefaultTableModel> sorter;

    int selectedID = -1;

    public PatientPanel(){

        setLayout(new BorderLayout(10,10));
        setBackground(UITheme.BACKGROUND);
        setBorder(BorderFactory.createEmptyBorder(15,15,15,15));

        JLabel title = new JLabel("Patient Management");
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

        model.addColumn("ID");
        model.addColumn("Name");
        model.addColumn("Contact");

        table = new JTable(model);
        UITheme.styleTable(table);

        sorter = new TableRowSorter<>(model);
        table.setRowSorter(sorter);

        JPanel tableCard = UITheme.createCard("Patient List");
        tableCard.add(new JScrollPane(table), BorderLayout.CENTER);
        centerPanel.add(tableCard, BorderLayout.CENTER);

        add(centerPanel, BorderLayout.CENTER);

        JPanel formCard = UITheme.createCard("Patient Information");
        JPanel form = new JPanel(new GridLayout(2,3,10,10));

        nameField  = new JTextField();
        phoneField = new JTextField();

        JButton addBtn    = UITheme.createButton("Add");
        JButton updateBtn = UITheme.createButton("Update");
        JButton deleteBtn = UITheme.createButton("Delete");

        form.add(new JLabel("Name"));
        form.add(new JLabel("Contact"));
        form.add(new JLabel(""));
        form.add(nameField);
        form.add(phoneField);

        JPanel btnPanel = new JPanel();
        btnPanel.add(addBtn);
        btnPanel.add(updateBtn);
        btnPanel.add(deleteBtn);
        form.add(btnPanel);

        formCard.add(form, BorderLayout.CENTER);
        add(formCard, BorderLayout.SOUTH);

        loadPatients();

        table.getSelectionModel().addListSelectionListener(e -> fillFields());
        addBtn.addActionListener(e -> addPatient());
        updateBtn.addActionListener(e -> updatePatient());
        deleteBtn.addActionListener(e -> deletePatient());

        searchField.getDocument().addDocumentListener(new DocumentListener(){
            public void insertUpdate(DocumentEvent e)  { filter(); }
            public void removeUpdate(DocumentEvent e)  { filter(); }
            public void changedUpdate(DocumentEvent e) { filter(); }
        });
    }

    void filter(){
        String text = searchField.getText().trim();
        if(text.isEmpty()){
            sorter.setRowFilter(null);
        } else {
            sorter.setRowFilter(RowFilter.regexFilter("(?i)" + text));
        }
    }

    public void loadPatients(){
        try{
            Connection conn = DBConnection.getConnection();
            Statement stmt  = conn.createStatement();
            ResultSet rs    = stmt.executeQuery("SELECT * FROM patient");

            model.setRowCount(0);

            while(rs.next()){
                model.addRow(new Object[]{
                    rs.getInt("PatientID"),
                    rs.getString("PatientName"),
                    rs.getString("ContactInfo")
                });
            }
        }catch(Exception e){
            e.printStackTrace();
        }
    }

    void fillFields(){
        int row = table.getSelectedRow();
        if(row == -1) return;

        row = table.convertRowIndexToModel(row);
        selectedID = (int) model.getValueAt(row, 0);
        nameField.setText(model.getValueAt(row, 1).toString());
        phoneField.setText(model.getValueAt(row, 2).toString());
    }

    void addPatient(){
        String name  = nameField.getText().trim();
        String phone = phoneField.getText().trim();

        if(name.isEmpty()){
            JOptionPane.showMessageDialog(this, "Patient name is required.");
            return;
        }

        try{
            Connection conn       = DBConnection.getConnection();
            PreparedStatement ps  = conn.prepareStatement(
                "INSERT INTO patient(PatientName,ContactInfo) VALUES (?,?)"
            );
            ps.setString(1, name);
            ps.setString(2, phone);
            ps.executeUpdate();

            clearFields();
            loadPatients();
        }catch(Exception e){
            e.printStackTrace();
        }
    }

    void updatePatient(){
        if(selectedID == -1){
            JOptionPane.showMessageDialog(this, "Select a patient to update.");
            return;
        }

        String name  = nameField.getText().trim();
        String phone = phoneField.getText().trim();

        if(name.isEmpty()){
            JOptionPane.showMessageDialog(this, "Patient name is required.");
            return;
        }

        try{
            Connection conn      = DBConnection.getConnection();
            PreparedStatement ps = conn.prepareStatement(
                "UPDATE patient SET PatientName=?,ContactInfo=? WHERE PatientID=?"
            );
            ps.setString(1, name);
            ps.setString(2, phone);
            ps.setInt(3, selectedID);
            ps.executeUpdate();

            clearFields();
            loadPatients();
        }catch(Exception e){
            e.printStackTrace();
        }
    }

    void deletePatient(){
        if(selectedID == -1){
            JOptionPane.showMessageDialog(this, "Select a patient to delete.");
            return;
        }

        try{
            Connection conn = DBConnection.getConnection();

            // Check for any linked visits before attempting delete
            PreparedStatement check = conn.prepareStatement(
                "SELECT COUNT(*) FROM visit WHERE PatientID=?"
            );
            check.setInt(1, selectedID);
            ResultSet rs = check.executeQuery();
            rs.next();

            int visitCount = rs.getInt(1);

            if(visitCount > 0){
                JOptionPane.showMessageDialog(this,
                    "Cannot delete — this patient has " + visitCount +
                    " visit record(s) on file.\n" +
                    "Remove their visits, bills, and payments first.",
                    "Delete Blocked",
                    JOptionPane.WARNING_MESSAGE
                );
                return;
            }

            // No linked records — confirm before deleting
            int confirm = JOptionPane.showConfirmDialog(this,
                "Delete patient \"" + nameField.getText() + "\"? This cannot be undone.",
                "Confirm Delete",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE
            );

            if(confirm != JOptionPane.YES_OPTION) return;

            PreparedStatement ps = conn.prepareStatement(
                "DELETE FROM patient WHERE PatientID=?"
            );
            ps.setInt(1, selectedID);
            ps.executeUpdate();

            clearFields();
            loadPatients();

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
        phoneField.setText("");
        selectedID = -1;
    }
}