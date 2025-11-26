import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.sql.*;

public class HealthTracker extends JFrame {

    // DB Credentials (CHANGE THIS!)
    private static final String DB_URL = "jdbc:mysql://localhost:3306/health_tracker";
    private static final String DB_USER = "test";
    private static final String DB_PASS = "test";

    // GUI Components
    private JTextField tfFood, tfQty;
    private JLabel lbCal, lbCarb, lbProtein, lbFat;
    private DefaultTableModel tableModel;

    public HealthTracker() {
        setTitle("Health Tracker");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(820, 560);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout());

        JPanel main = new JPanel(new BorderLayout());
        main.setBorder(new EmptyBorder(18, 18, 18, 18));
        add(main, BorderLayout.CENTER);

        JLabel header = new JLabel("Health Tracker");
        header.setFont(new Font("Inter", Font.BOLD, 26));
        header.setBorder(new EmptyBorder(0, 0, 14, 0));
        main.add(header, BorderLayout.NORTH);

        JPanel center = new JPanel(new GridBagLayout());
        main.add(center, BorderLayout.CENTER);
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(8, 8, 8, 8);
        c.fill = GridBagConstraints.BOTH;

        // Left Card (Input Panel)
        JPanel cardInput = createCardPanel();
        cardInput.setPreferredSize(new Dimension(340, 300));
        c.gridx = 0; c.gridy = 0; c.weightx = 0.4; c.weighty = 1.0;
        center.add(cardInput, c);

        JPanel inputContent = new JPanel();
        inputContent.setLayout(new BoxLayout(inputContent, BoxLayout.Y_AXIS));
        inputContent.setOpaque(false);

        tfFood = new JTextField();
        tfQty = new JTextField();
        tfFood.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
        tfQty.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));

        inputContent.add(new JLabel("Food name:"));
        inputContent.add(Box.createVerticalStrut(6));
        inputContent.add(tfFood);
        inputContent.add(Box.createVerticalStrut(12));
        inputContent.add(new JLabel("Quantity (grams):"));
        inputContent.add(Box.createVerticalStrut(6));
        inputContent.add(tfQty);
        inputContent.add(Box.createVerticalStrut(18));

        JButton btnAdd = new JButton("Add & Calculate");
        btnAdd.setAlignmentX(Component.LEFT_ALIGNMENT);
        inputContent.add(btnAdd);

        cardInput.add(inputContent);

        // Right Card (Results + Table)
        JPanel cardRight = createCardPanel();
        c.gridx = 1; c.gridy = 0; c.weightx = 0.6; c.weighty = 1.0;
        center.add(cardRight, c);
        cardRight.setLayout(new BorderLayout());

        JPanel results = new JPanel(new GridLayout(2, 2, 10, 10));
        results.setBorder(new EmptyBorder(12, 12, 12, 12));

        lbCal = bigLabel("Calories: 0");
        lbCarb = bigLabel("Carbs: 0 g");
        lbProtein = bigLabel("Protein: 0 g");
        lbFat = bigLabel("Fat: 0 g");

        results.add(lbCal); results.add(lbCarb);
        results.add(lbProtein); results.add(lbFat);

        cardRight.add(results, BorderLayout.NORTH);

        tableModel = new DefaultTableModel(new Object[]{"Food", "Qty(g)", "Calories", "Carbs(g)", "Protein(g)", "Fat(g)"}, 0);
        JTable table = new JTable(tableModel);
        cardRight.add(new JScrollPane(table), BorderLayout.CENTER);

        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JButton btnClear = new JButton("Clear");
        bottom.add(btnClear);
        cardRight.add(bottom, BorderLayout.SOUTH);

        // Action Listeners
        btnAdd.addActionListener(e -> onAdd());
        btnClear.addActionListener(e -> clearAll());

        setVisible(true);
    }

    // Create Card Style Panel
    private JPanel createCardPanel() {
        JPanel p = new JPanel();
        p.setBackground(new Color(250, 250, 250));
        p.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(230, 230, 230)),
                new EmptyBorder(12, 12, 12, 12)
        ));
        p.setLayout(new FlowLayout(FlowLayout.LEFT));
        return p;
    }

    private JLabel bigLabel(String text) {
        JLabel l = new JLabel(text);
        l.setFont(new Font("Inter", Font.PLAIN, 14));
        return l;
    }

    // Add & Calculate
    private void onAdd() {
        String food = tfFood.getText().trim();
        String qtyStr = tfQty.getText().trim();

        if (food.isEmpty() || qtyStr.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Enter food name and quantity.");
            return;
        }

        double qty;
        try {
            qty = Double.parseDouble(qtyStr);
            if (qty <= 0) throw new NumberFormatException();
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Invalid quantity!");
            return;
        }

        try (Connection conn = DriverManager.getConnection(DB_URL, DB_USER, DB_PASS)) {

            PreparedStatement pst = conn.prepareStatement(
                    "SELECT * FROM food_nutrition WHERE LOWER(food_name) = LOWER(?)"
            );
            pst.setString(1, food);
            ResultSet rs = pst.executeQuery();

            if (!rs.next()) {
                int opt = JOptionPane.showConfirmDialog(this, "Food not found. Add new?", "Not Found", JOptionPane.YES_NO_OPTION);
                if (opt == JOptionPane.YES_OPTION) addFoodDialog(food);
                return;
            }

            double cal = rs.getDouble("calories_per_100g") * qty / 100.0;
            double carb = rs.getDouble("carbs_per_100g") * qty / 100.0;
            double prot = rs.getDouble("protein_per_100g") * qty / 100.0;
            double fat = rs.getDouble("fat_per_100g") * qty / 100.0;

            tableModel.addRow(new Object[]{
                    food, qty, round(cal), round(carb), round(prot), round(fat)
            });

            updateTotals();

        } catch (SQLException ex) {
            ex.printStackTrace();
            JOptionPane.showMessageDialog(this, "DB Error: " + ex.getMessage());
        }
    }

    // Add Food Dialog (Insert New Food)
    private void addFoodDialog(String food) {
        JTextField calF = new JTextField();
        JTextField carbF = new JTextField();
        JTextField protF = new JTextField();
        JTextField fatF = new JTextField();

        JPanel p = new JPanel(new GridLayout(0, 1, 6, 6));
        p.add(new JLabel("Food: " + food));
        p.add(new JLabel("Calories/100g:")); p.add(calF);
        p.add(new JLabel("Carbs/100g:")); p.add(carbF);
        p.add(new JLabel("Protein/100g:")); p.add(protF);
        p.add(new JLabel("Fat/100g:")); p.add(fatF);

        int res = JOptionPane.showConfirmDialog(this, p, "Add Food", JOptionPane.OK_CANCEL_OPTION);

        if (res == JOptionPane.OK_OPTION) {
            try (Connection conn = DriverManager.getConnection(DB_URL, DB_USER, DB_PASS)) {

                PreparedStatement pst = conn.prepareStatement(
                        "INSERT INTO food_nutrition(food_name,calories_per_100g,carbs_per_100g,protein_per_100g,fat_per_100g) VALUES(?,?,?,?,?)"
                );

                pst.setString(1, food);
                pst.setDouble(2, Double.parseDouble(calF.getText()));
                pst.setDouble(3, Double.parseDouble(carbF.getText()));
                pst.setDouble(4, Double.parseDouble(protF.getText()));
                pst.setDouble(5, Double.parseDouble(fatF.getText()));

                pst.executeUpdate();
                JOptionPane.showMessageDialog(this, "Food added!");

            } catch (Exception e) {
                JOptionPane.showMessageDialog(this, "Error adding food: " + e.getMessage());
            }
        }
    }

    private void updateTotals() {
        double tCal = 0, tCarb = 0, tProt = 0, tFat = 0;

        for (int i = 0; i < tableModel.getRowCount(); i++) {
            tCal += Double.parseDouble(tableModel.getValueAt(i, 2).toString());
            tCarb += Double.parseDouble(tableModel.getValueAt(i, 3).toString());
            tProt += Double.parseDouble(tableModel.getValueAt(i, 4).toString());
            tFat += Double.parseDouble(tableModel.getValueAt(i, 5).toString());
        }

        lbCal.setText("Calories: " + round(tCal));
        lbCarb.setText("Carbs: " + round(tCarb) + " g");
        lbProtein.setText("Protein: " + round(tProt) + " g");
        lbFat.setText("Fat: " + round(tFat) + " g");
    }

    private void clearAll() {
        tableModel.setRowCount(0);
        updateTotals();
    }

    private String round(double v) {
        return String.format("%.2f", v);
    }

    public static void main(String[] args) {
        try { Class.forName("com.mysql.cj.jdbc.Driver"); }
        catch (Exception ignored) {}

        SwingUtilities.invokeLater(HealthTracker::new);
    }
}
