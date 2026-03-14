import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.sql.*;

public class InventoryPanel extends JPanel {

    JTextField nameField;
    JTextField stockField;
    JTextField reorderField;
    JTextField priceField;

    JComboBox<String> unitBox;
    JComboBox<String> locationBox;

    JTable table;
    DefaultTableModel model;

    int selectedID = -1;

    public InventoryPanel(){

        setLayout(new BorderLayout(10,10));
        setBackground(UITheme.BACKGROUND);
        setBorder(BorderFactory.createEmptyBorder(15,15,15,15));

        JLabel title = new JLabel("Inventory Management");
        title.setFont(UITheme.TITLE_FONT);
        add(title, BorderLayout.NORTH);

        JPanel formCard = UITheme.createCard("Medicine Information");
        JPanel form = new JPanel(new GridLayout(2,6,10,10));

        nameField    = new JTextField();
        stockField   = new JTextField();
        reorderField = new JTextField();
        priceField   = new JTextField("0.00");

        unitBox = new JComboBox<>(new String[]{
            "Tablet","Capsule","Bottle","Box","Vial","Ampule","Piece"
        });

        JButton addBtn     = UITheme.createButton("Add");
        JButton restockBtn = UITheme.createButton("Restock");
        JButton updateBtn  = UITheme.createButton("Update");
        JButton deleteBtn  = UITheme.createButton("Delete");

        form.add(new JLabel("Name"));
        form.add(new JLabel("Unit"));
        form.add(new JLabel("Stock"));
        form.add(new JLabel("Reorder Level"));
        form.add(new JLabel("Unit Price (₱)"));
        form.add(new JLabel(""));

        form.add(nameField);
        form.add(unitBox);
        form.add(stockField);
        form.add(reorderField);
        form.add(priceField);

        JPanel btnPanel = new JPanel();
        btnPanel.add(addBtn);
        btnPanel.add(restockBtn);
        btnPanel.add(updateBtn);
        btnPanel.add(deleteBtn);
        form.add(btnPanel);

        formCard.add(form, BorderLayout.CENTER);
        add(formCard, BorderLayout.NORTH);

        model = new DefaultTableModel(){
            public boolean isCellEditable(int r, int c){
                return false;
            }
        };

        model.addColumn("SupplyID");
        model.addColumn("Medicine");
        model.addColumn("Unit");
        model.addColumn("Stock");
        model.addColumn("Reorder Level");
        model.addColumn("Unit Price");

        table = new JTable(model);
        UITheme.styleTable(table);

        JPanel tableCard = UITheme.createCard("Inventory List");
        tableCard.add(new JScrollPane(table), BorderLayout.CENTER);
        add(tableCard, BorderLayout.CENTER);

        loadInventory();

        table.getSelectionModel().addListSelectionListener(e -> fillFields());
        addBtn.addActionListener(e -> addMedicine());
        restockBtn.addActionListener(e -> restockMedicine());
        updateBtn.addActionListener(e -> updateMedicine());
        deleteBtn.addActionListener(e -> deleteMedicine());
    }

    public void loadInventory(){
        try{
            Connection conn = DBConnection.getConnection();
            ResultSet rs    = conn.createStatement().executeQuery(
                "SELECT m.SupplyID, m.SupplyName, m.Unit, i.QuantityOnHand, " +
                "i.ReorderLevel, m.UnitPrice " +
                "FROM medical_supply m JOIN inventory i ON m.SupplyID=i.SupplyID"
            );

            model.setRowCount(0);

            while(rs.next()){
                model.addRow(new Object[]{
                    rs.getInt(1),
                    rs.getString(2),
                    rs.getString(3),
                    rs.getInt(4),
                    rs.getInt(5),
                    String.format("₱%.2f", rs.getDouble(6))
                });
            }
        }catch(Exception e){ e.printStackTrace(); }
    }

    void fillFields(){
        int row = table.getSelectedRow();
        if(row == -1) return;

        selectedID = (int) model.getValueAt(row, 0);
        nameField.setText(model.getValueAt(row, 1).toString());

        String unit = model.getValueAt(row, 2).toString();
        for(int i = 0; i < unitBox.getItemCount(); i++){
            if(unitBox.getItemAt(i).equals(unit)){
                unitBox.setSelectedIndex(i);
                break;
            }
        }

        stockField.setText(model.getValueAt(row, 3).toString());
        reorderField.setText(model.getValueAt(row, 4).toString());
        priceField.setText(
            model.getValueAt(row, 5).toString().replace("₱","").trim()
        );
    }

    void addMedicine(){
        String name = nameField.getText().trim();
        if(name.isEmpty()){
            JOptionPane.showMessageDialog(this, "Medicine name is required.");
            return;
        }

        try{
            double price  = Double.parseDouble(priceField.getText().trim());
            int stock     = Integer.parseInt(stockField.getText().trim());
            int reorder   = Integer.parseInt(reorderField.getText().trim());
            String unit   = unitBox.getSelectedItem().toString();

            Connection conn = DBConnection.getConnection();

            PreparedStatement ps1 = conn.prepareStatement(
                "INSERT INTO medical_supply(SupplyName,Category,Unit,UnitPrice) VALUES (?,?,?,?)",
                Statement.RETURN_GENERATED_KEYS
            );
            ps1.setString(1, name);
            ps1.setString(2, "Medicine");
            ps1.setString(3, unit);
            ps1.setDouble(4, price);
            ps1.executeUpdate();

            ResultSet rs = ps1.getGeneratedKeys();
            rs.next();
            int supplyID = rs.getInt(1);

            PreparedStatement ps2 = conn.prepareStatement(
                "INSERT INTO inventory(SupplyID,QuantityOnHand,ReorderLevel) VALUES (?,?,?)"
            );
            ps2.setInt(1, supplyID);
            ps2.setInt(2, stock);
            ps2.setInt(3, reorder);
            ps2.executeUpdate();

            clearFields();
            loadInventory();

        }catch(NumberFormatException e){
            JOptionPane.showMessageDialog(this, "Stock, reorder level and price must be valid numbers.");
        }catch(Exception e){ e.printStackTrace(); }
    }

    void updateMedicine(){
        if(selectedID == -1){
            JOptionPane.showMessageDialog(this, "Select a medicine to update.");
            return;
        }

        try{
            String name  = nameField.getText().trim();
            double price = Double.parseDouble(priceField.getText().trim());
            int stock    = Integer.parseInt(stockField.getText().trim());
            int reorder  = Integer.parseInt(reorderField.getText().trim());

            Connection conn = DBConnection.getConnection();

            PreparedStatement ps1 = conn.prepareStatement(
                "UPDATE medical_supply SET SupplyName=?, Unit=?, UnitPrice=? WHERE SupplyID=?"
            );
            ps1.setString(1, name);
            ps1.setString(2, unitBox.getSelectedItem().toString());
            ps1.setDouble(3, price);
            ps1.setInt(4, selectedID);
            ps1.executeUpdate();

            PreparedStatement ps2 = conn.prepareStatement(
                "UPDATE inventory SET QuantityOnHand=?, ReorderLevel=? WHERE SupplyID=?"
            );
            ps2.setInt(1, stock);
            ps2.setInt(2, reorder);
            ps2.setInt(3, selectedID);
            ps2.executeUpdate();

            clearFields();
            loadInventory();

        }catch(NumberFormatException e){
            JOptionPane.showMessageDialog(this, "Stock, reorder level and price must be valid numbers.");
        }catch(Exception e){ e.printStackTrace(); }
    }

    void deleteMedicine(){
        if(selectedID == -1){
            JOptionPane.showMessageDialog(this, "Select a medicine to delete.");
            return;
        }

        try{
            Connection conn         = DBConnection.getConnection();
            PreparedStatement check = conn.prepareStatement(
                "SELECT COUNT(*) FROM supply_issue_details WHERE SupplyID=?"
            );
            check.setInt(1, selectedID);
            ResultSet rs = check.executeQuery();
            rs.next();

            if(rs.getInt(1) > 0){
                JOptionPane.showMessageDialog(this,
                    "Cannot delete — this medicine has been issued in visit records.",
                    "Delete Blocked", JOptionPane.WARNING_MESSAGE);
                return;
            }

            int confirm = JOptionPane.showConfirmDialog(this,
                "Delete \"" + nameField.getText() + "\"? This cannot be undone.",
                "Confirm Delete", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
            if(confirm != JOptionPane.YES_OPTION) return;

            conn.prepareStatement(
                "DELETE FROM inventory WHERE SupplyID=" + selectedID
            ).executeUpdate();
            conn.prepareStatement(
                "DELETE FROM medical_supply WHERE SupplyID=" + selectedID
            ).executeUpdate();

            clearFields();
            loadInventory();

        }catch(Exception e){
            e.printStackTrace();
            JOptionPane.showMessageDialog(this,
                "Delete failed: " + e.getMessage(),
                "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    void restockMedicine(){
        if(selectedID == -1){
            JOptionPane.showMessageDialog(this, "Select a medicine to restock.");
            return;
        }

        String input = JOptionPane.showInputDialog(this, "Enter quantity to add:");
        if(input == null || input.trim().isEmpty()) return;

        try{
            int addQty = Integer.parseInt(input.trim());
            if(addQty <= 0){
                JOptionPane.showMessageDialog(this, "Quantity must be greater than zero.");
                return;
            }

            Connection conn      = DBConnection.getConnection();
            PreparedStatement ps = conn.prepareStatement(
                "UPDATE inventory SET QuantityOnHand = QuantityOnHand + ? WHERE SupplyID=?"
            );
            ps.setInt(1, addQty);
            ps.setInt(2, selectedID);
            ps.executeUpdate();

            loadInventory();

        }catch(NumberFormatException e){
            JOptionPane.showMessageDialog(this, "Please enter a valid number.");
        }catch(Exception e){ e.printStackTrace(); }
    }

    void clearFields(){
        nameField.setText("");
        stockField.setText("");
        reorderField.setText("");
        priceField.setText("0.00");
        selectedID = -1;
    }
}