package vn.dachienkhonggian.giaodien;

import javax.swing.*;
import java.awt.*;

/** Hộp thoại nhập tên người chơi khi đạt thành tích đủ điều kiện lưu. */
public class HopThoaiNhapTen extends JDialog {
    // Chỉ có giá trị sau khi người chơi xác nhận tên hợp lệ.
    private String playerName = null;
    private JTextField nameField;
    // Phân biệt xác nhận lưu với đóng/hủy hộp thoại.
    private boolean submitted = false;
    
    /** Tạo hộp thoại dạng modal gắn với cửa sổ game. */
    public HopThoaiNhapTen(JFrame parent, int score, int level) {
        super(parent, "Chúc mừng! Điểm cao mới", true);
        
        setupDialog(score, level);
        setupComponents();
        setupLayout();
        setupEvents();
        
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        pack();
        setLocationRelativeTo(parent);
    }
    
    /** Đặt kích thước và nền của hộp thoại modal. */
    private void setupDialog(int score, int level) {
        setSize(400, 250);
        setResizable(false);
        getContentPane().setBackground(Color.BLACK);
    }
    
    /** Tạo ô nhập tên và thiết lập màu chữ/nền dễ đọc. */
    private void setupComponents() {
        nameField = new JTextField(20);
        nameField.setFont(new Font("Arial", Font.PLAIN, 16));
        nameField.setBackground(Color.DARK_GRAY);
        nameField.setForeground(Color.WHITE);
        nameField.setCaretColor(Color.WHITE);
    }
    
    /** Bố trí thông báo, thông tin nhập liệu và các nút xác nhận/hủy. */
    private void setupLayout() {
        setLayout(new BorderLayout());
        
        // Khu vực đầu hộp thoại hiển thị thông báo.
        JPanel topPanel = new JPanel();
        topPanel.setBackground(Color.BLACK);
        JLabel messageLabel = new JLabel("CHÚC MỪNG!");
        messageLabel.setForeground(Color.YELLOW);
        messageLabel.setFont(new Font("Arial", Font.BOLD, 24));
        topPanel.add(messageLabel);
        
        // Khu vực giữa hiển thị thông tin và ô nhập tên.
        JPanel centerPanel = new JPanel(new GridLayout(3, 1, 5, 5));
        centerPanel.setBackground(Color.BLACK);
        centerPanel.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
        
        JLabel infoLabel = new JLabel("Bạn vừa đạt điểm cao mới!", SwingConstants.CENTER);
        infoLabel.setForeground(Color.WHITE);
        infoLabel.setFont(new Font("Arial", Font.BOLD, 16));
        
        JPanel inputPanel = new JPanel(new FlowLayout());
        inputPanel.setBackground(Color.BLACK);
        JLabel nameLabel = new JLabel("Nhập tên của bạn: ");
        nameLabel.setForeground(Color.WHITE);
        nameLabel.setFont(new Font("Arial", Font.PLAIN, 14));
        inputPanel.add(nameLabel);
        inputPanel.add(nameField);
        
        centerPanel.add(infoLabel);
        centerPanel.add(inputPanel);
        
        // Khu vực cuối chứa các nút xác nhận và hủy.
        JPanel bottomPanel = new JPanel();
        bottomPanel.setBackground(Color.BLACK);
        
        JButton submitButton = new JButton("Lưu điểm");
        JButton cancelButton = new JButton("Hủy");
        
        styleButton(submitButton, Color.GREEN);
        styleButton(cancelButton, Color.RED);
        
        submitButton.addActionListener(e -> submitName());
        cancelButton.addActionListener(e -> dispose());
        
        bottomPanel.add(submitButton);
        bottomPanel.add(cancelButton);
        
        add(topPanel, BorderLayout.NORTH);
        add(centerPanel, BorderLayout.CENTER);
        add(bottomPanel, BorderLayout.SOUTH);
    }
    
    /** Áp dụng kiểu chung cho nút của hộp thoại. */
    private void styleButton(JButton button, Color color) {
        button.setBackground(color);
        button.setForeground(Color.WHITE);
        button.setFont(new Font("Arial", Font.BOLD, 14));
        button.setFocusPainted(false);
        button.setBorderPainted(false);
    }
    
    /** Cho phép xác nhận bằng Enter và đặt focus vào trường tên khi mở. */
    private void setupEvents() {
        // Cho phép nhấn Enter để gửi tên.
        nameField.addActionListener(e -> submitName());
        
        // Tự động đặt con trỏ vào ô nhập khi hộp thoại mở.
        addWindowListener(new java.awt.event.WindowAdapter() {
            @Override
            public void windowOpened(java.awt.event.WindowEvent e) {
                nameField.requestFocusInWindow();
            }
        });
    }
    
    /** Kiểm tra tên (không rỗng, tối đa 20 ký tự) trước khi xác nhận lưu. */
    private void submitName() {
        String name = nameField.getText().trim();
        if (!name.isEmpty() && name.length() <= 20) {
            playerName = name;
            submitted = true;
            dispose();
        } else {
            String message = name.isEmpty() ? 
                "Vui lòng nhập tên hợp lệ" : 
                "Tên không được vượt quá 20 ký tự";
            
            JOptionPane.showMessageDialog(this, 
                message, 
                "Lỗi", 
                JOptionPane.ERROR_MESSAGE);
            nameField.requestFocusInWindow();
        }
    }
    
    /** Trả về tên đã gửi, hoặc null nếu người chơi hủy hộp thoại. */
    public String getPlayerName() {
        return playerName;
    }
    
    /** Cho biết hộp thoại được xác nhận hay chỉ bị đóng/hủy. */
    public boolean wasSubmitted() {
        return submitted;
    }
}
