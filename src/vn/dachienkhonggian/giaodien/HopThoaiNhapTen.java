package vn.dachienkhonggian.giaodien;

import javax.swing.*;
import java.awt.*;

/** Kế thừa JDialog để nhận tên trước khi lưu điểm và chặn thao tác trên cửa sổ chủ trong lúc nhập. */
public class HopThoaiNhapTen extends JDialog {
    // Màu nền và viền dùng chung cho ô tên và các nút xác nhận.
    private static final Color OCEAN=new Color(4,21,38);
    private static final Color CYAN=new Color(157,232,243);
    // Chỉ có giá trị sau khi người chơi xác nhận tên hợp lệ.
    private String playerName = null;
    private JTextField nameField;
    // Phân biệt xác nhận lưu với đóng/hủy hộp thoại.
    private boolean submitted = false;
    
    /** Tạo hộp thoại dạng modal gắn với cửa sổ game. */
    public HopThoaiNhapTen(JFrame parent, int score, int level) {
        // Gắn hộp thoại với parent ở chế độ chờ đóng. Điểm score và cấp level được chuyển cho phần bố trí.
        super(parent, "Chúc mừng! Điểm cao mới", true);
        
        setResizable(false);
        getContentPane().setBackground(OCEAN);
        setupComponents();
        setupLayout(score,level);
        setupEvents();
        
        // Đóng hộp thoại chỉ giải phóng cửa sổ này. Tính kích thước theo nội dung trước khi căn giữa.
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        pack();
        setLocationRelativeTo(parent);
    }
    
    /** Tạo ô nhập tên và thiết lập màu chữ/nền dễ đọc. */
    private void setupComponents() {
        // Số 20 quy định độ rộng ô nhập theo cột. Giới hạn độ dài được kiểm tra riêng khi gửi.
        nameField = new JTextField(20);
        nameField.setFont(new Font("Arial", Font.PLAIN, 16));
        nameField.setBackground(new Color(12,44,65));
        nameField.setForeground(Color.WHITE);
        nameField.setCaretColor(Color.WHITE);
        nameField.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(CYAN),BorderFactory.createEmptyBorder(5,8,5,8)));
    }
    
    /** Bố trí thông báo, điểm score, cấp level, ô nhập tên và các nút xác nhận hoặc hủy. */
    private void setupLayout(int score,int level) {
        setLayout(new BorderLayout());
        
        // Khu vực đầu hộp thoại hiển thị thông báo.
        JPanel topPanel = new JPanel();
        topPanel.setBackground(OCEAN);
        topPanel.setBorder(BorderFactory.createEmptyBorder(14,0,0,0));
        JLabel messageLabel = new JLabel("CHÚC MỪNG!");
        messageLabel.setForeground(CYAN);
        messageLabel.setFont(new Font("Arial", Font.BOLD, 24));
        topPanel.add(messageLabel);
        
        // Khu vực giữa hiển thị thông tin và ô nhập tên.
        JPanel centerPanel = new JPanel(new GridLayout(2, 1, 0, 8));
        centerPanel.setBackground(OCEAN);
        centerPanel.setBorder(BorderFactory.createEmptyBorder(8,20,8,20));
        
        JLabel infoLabel = new JLabel(String.format("%,d điểm  •  Cấp %d",score,level), SwingConstants.CENTER);
        infoLabel.setForeground(Color.WHITE);
        infoLabel.setFont(new Font("Arial", Font.BOLD, 16));
        
        JPanel inputPanel = new JPanel(new FlowLayout());
        inputPanel.setBackground(OCEAN);
        JLabel nameLabel = new JLabel("Nhập tên của bạn: ");
        nameLabel.setForeground(Color.WHITE);
        nameLabel.setFont(new Font("Arial", Font.PLAIN, 14));
        inputPanel.add(nameLabel);
        inputPanel.add(nameField);
        
        centerPanel.add(infoLabel);
        centerPanel.add(inputPanel);
        
        // Khu vực cuối chứa các nút xác nhận và hủy.
        JPanel bottomPanel = new JPanel();
        bottomPanel.setBackground(OCEAN);
        bottomPanel.setBorder(BorderFactory.createEmptyBorder(0,0,12,0));
        
        JButton submitButton = new JButton("Lưu điểm");
        JButton cancelButton = new JButton("Hủy");
        
        styleButton(submitButton, new Color(18,91,111));
        styleButton(cancelButton, new Color(12,44,65));
        // Nút lưu là lựa chọn mặc định. Hủy chỉ đóng hộp thoại và giữ submitted ở false.
        getRootPane().setDefaultButton(submitButton);
        
        submitButton.addActionListener(e -> submitName());
        cancelButton.addActionListener(e -> dispose());
        
        bottomPanel.add(submitButton);
        bottomPanel.add(cancelButton);
        
        // Ghép ba vùng tiêu đề, nhập liệu và thao tác theo chiều dọc của BorderLayout.
        add(topPanel, BorderLayout.NORTH);
        add(centerPanel, BorderLayout.CENTER);
        add(bottomPanel, BorderLayout.SOUTH);
    }
    
    /** Áp dụng kiểu chung cho nút của hộp thoại. */
    private void styleButton(JButton button, Color color) {
        // Giao diện Windows mặc định tự tô nền sáng, làm mất tương phản với chữ trắng.
        button.setUI(new javax.swing.plaf.basic.BasicButtonUI());
        button.setBackground(color);
        button.setForeground(Color.WHITE);
        button.setFont(new Font("Arial", Font.BOLD, 14));
        button.setRolloverEnabled(true);
        // Dùng màu color của button làm gốc, tối đi khi nhấn và sáng lên khi trỏ chuột.
        button.getModel().addChangeListener(e->button.setBackground(
                button.getModel().isPressed()?color.darker():button.getModel().isRollover()?color.brighter():color));
        button.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(CYAN),BorderFactory.createEmptyBorder(7,14,7,14)));
        button.addFocusListener(new java.awt.event.FocusAdapter() {
            /** Khi e báo nút nhận tiêu điểm, làm nổi viền cho người dùng bàn phím. */
            @Override public void focusGained(java.awt.event.FocusEvent e){updateFocusBorder();}
            /** Khi e báo nút mất tiêu điểm, đưa viền về trạng thái thường. */
            @Override public void focusLost(java.awt.event.FocusEvent e){updateFocusBorder();}
            /** Chọn màu theo tiêu điểm và bù khoảng đệm để viền dày hơn không làm nút đổi cỡ. */
            private void updateFocusBorder(){
                Color outline=button.hasFocus()?new Color(255,220,140):CYAN;
                button.setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createLineBorder(outline,2),BorderFactory.createEmptyBorder(6,13,6,13)));
            }
        });
    }
    
    /** Cho phép xác nhận bằng Enter và đặt focus vào trường tên khi mở. */
    private void setupEvents() {
        // Cho phép nhấn Enter để gửi tên.
        nameField.addActionListener(e -> submitName());
        
        // Tự động đặt con trỏ vào ô nhập khi hộp thoại mở.
        addWindowListener(new java.awt.event.WindowAdapter() {
            /** Đặt con trỏ nhập tên khi sự kiện e báo hộp thoại đã mở. */
            @Override
            public void windowOpened(java.awt.event.WindowEvent e) {
                nameField.requestFocusInWindow();
            }
        });
    }
    
    /** Kiểm tra tên (không rỗng, tối đa 20 ký tự) trước khi xác nhận lưu. */
    private void submitName() {
        // Bỏ khoảng trắng ở hai đầu trước khi xét độ dài. Chỉ tên hợp lệ mới được trả về cho màn chơi.
        String name = nameField.getText().trim();
        if (!name.isEmpty() && name.length() <= 20) {
            playerName = name;
            submitted = true;
            dispose();
        } else {
            // Phân biệt tên trống với tên quá dài rồi chuyển tiêu điểm về ô nhập để sửa.
            String message = name.isEmpty() ? 
                "Vui lòng nhập tên hợp lệ" : 
                "Tên không được vượt quá 20 ký tự";
            
            PopupTroChoi.thongBao(this, "Lỗi", message);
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
