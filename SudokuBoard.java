import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.text.AttributeSet;
import javax.swing.text.BadLocationException;
import javax.swing.text.DocumentFilter;
import javax.swing.text.PlainDocument;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.*;
import java.awt.event.*;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Random;

public class SudokuBoard {
    // UI Constants (Vibrant Colors)
    private static final Color COLOR_PANEL = new Color(255, 255, 255, 235); // Glassmorphism white
    private static final Color COLOR_PRIMARY = new Color(108, 92, 231); // Vibrant purple
    private static final Color COLOR_PRIMARY_HOVER = new Color(85, 70, 190);
    private static final Color COLOR_SECONDARY = new Color(253, 121, 168); // Vibrant pink
    private static final Color COLOR_SECONDARY_HOVER = new Color(225, 95, 140);
    private static final Color COLOR_PREFILLED = new Color(241, 242, 246); // Very light gray-blue
    private static final Color COLOR_INPUT = Color.WHITE;
    private static final Color COLOR_ERROR = new Color(255, 118, 117); // Soft red
    private static final Color COLOR_HINT = new Color(255, 234, 167); // Pastel yellow
    private static final Color COLOR_HIGHLIGHT = new Color(129, 236, 236); // Cyan highlight

    private static final Font FONT_HEADER = new Font("Segoe UI", Font.BOLD, 32);
    private static final Font FONT_NORMAL = new Font("Segoe UI", Font.PLAIN, 16);
    private static final Font FONT_CELL = new Font("Segoe UI", Font.BOLD, 26);

    // Layout
    private static CardLayout cardLayout;
    private static JPanel mainContainer;

    // Data Store (In-Memory)
    private static final HashMap<String, String> userDatabase = new HashMap<>();

    // Sudoku State
    private static final JTextField[][] cells = new JTextField[9][9];
    private static int[][] currentPuzzle = new int[9][9];
    private static int[][] solution = new int[9][9];
    private static boolean[][] isHint = new boolean[9][9];
    private static boolean[][] isError = new boolean[9][9];

    private static int focusedRow = -1;
    private static int focusedCol = -1;
    private static Timer timer;
    private static int secondsElapsed = 0;
    private static JLabel timerLabel;

    // Custom Panel for beautiful background gradients
    static class GradientPanel extends JPanel {
        public GradientPanel(LayoutManager layout) {
            super(layout);
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2d = (Graphics2D) g;
            g2d.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
            int w = getWidth(), h = getHeight();
            // A beautiful purple to pink/orange gradient
            Color color1 = new Color(116, 235, 213);
            Color color2 = new Color(159, 172, 230);
            GradientPaint gp = new GradientPaint(0, 0, color1, w, h, color2);
            g2d.setPaint(gp);
            g2d.fillRect(0, 0, w, h);
        }
    }

    public static void main(String[] args) {
        userDatabase.put("admin", "password");

        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {
        }

        JFrame fr = new JFrame("Sudoku Pro");
        fr.setSize(1000, 750);
        fr.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        fr.setLocationRelativeTo(null);

        cardLayout = new CardLayout();
        mainContainer = new JPanel(cardLayout);

        mainContainer.add(createLoginPanel(), "LOGIN");
        mainContainer.add(createGamePanel(fr), "GAME");

        fr.add(mainContainer);
        fr.setVisible(true);
    }

    private static JPanel createLoginPanel() {
        JPanel wrapper = new GradientPanel(new GridBagLayout());

        JPanel loginBox = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(COLOR_PANEL);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 30, 30);
                super.paintComponent(g);
                g2.dispose();
            }
        };
        loginBox.setOpaque(false);
        loginBox.setLayout(new BoxLayout(loginBox, BoxLayout.Y_AXIS));
        loginBox.setBorder(new EmptyBorder(50, 60, 50, 60));

        JLabel titleLabel = new JLabel("Sudoku Pro");
        titleLabel.setFont(new Font("Segoe UI", Font.BOLD, 40));
        titleLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        titleLabel.setForeground(COLOR_PRIMARY);

        JLabel subtitleLabel = new JLabel("Welcome Back! Ready to play?");
        subtitleLabel.setFont(new Font("Segoe UI", Font.ITALIC, 16));
        subtitleLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        subtitleLabel.setForeground(new Color(100, 100, 100));

        JTextField userField = new JTextField(15);
        userField.setFont(FONT_NORMAL);
        userField.setMaximumSize(new Dimension(320, 45));
        userField.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(new Color(200, 200, 200), 2, true),
                new EmptyBorder(5, 15, 5, 15)));

        JPasswordField passField = new JPasswordField(15);
        passField.setFont(FONT_NORMAL);
        passField.setMaximumSize(new Dimension(320, 45));
        passField.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(new Color(200, 200, 200), 2, true),
                new EmptyBorder(5, 15, 5, 15)));

        JLabel errorLabel = new JLabel(" ");
        errorLabel.setForeground(Color.RED);
        errorLabel.setFont(new Font("Segoe UI", Font.BOLD, 13));
        errorLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 15, 0));
        buttonPanel.setOpaque(false);

        JButton loginButton = createStyledButton("Login", COLOR_PRIMARY, COLOR_PRIMARY_HOVER);
        JButton registerButton = createStyledButton("Register", COLOR_SECONDARY, COLOR_SECONDARY_HOVER);

        loginButton.addActionListener(e -> {
            String user = userField.getText().trim();
            String pass = new String(passField.getPassword());
            if (userDatabase.containsKey(user) && userDatabase.get(user).equals(pass)) {
                errorLabel.setText(" ");
                startGameFlow(wrapper);
            } else {
                errorLabel.setForeground(Color.RED);
                errorLabel.setText("Invalid username or password!");
            }
        });

        registerButton.addActionListener(e -> {
            String user = userField.getText().trim();
            String pass = new String(passField.getPassword());
            if (user.isEmpty() || pass.isEmpty()) {
                errorLabel.setForeground(Color.RED);
                errorLabel.setText("Username and password cannot be empty!");
            } else if (userDatabase.containsKey(user)) {
                errorLabel.setForeground(Color.RED);
                errorLabel.setText("Username already exists!");
            } else {
                userDatabase.put(user, pass);
                errorLabel.setForeground(new Color(39, 174, 96));
                errorLabel.setText("Registration successful! You can now login.");
            }
        });

        buttonPanel.add(loginButton);
        buttonPanel.add(registerButton);

        loginBox.add(titleLabel);
        loginBox.add(Box.createRigidArea(new Dimension(0, 10)));
        loginBox.add(subtitleLabel);
        loginBox.add(Box.createRigidArea(new Dimension(0, 40)));

        JPanel userPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        userPanel.setOpaque(false);
        JLabel uLabel = new JLabel("Username:  ");
        uLabel.setFont(FONT_NORMAL);
        userPanel.add(uLabel);
        userPanel.add(userField);
        loginBox.add(userPanel);

        loginBox.add(Box.createRigidArea(new Dimension(0, 10)));

        JPanel passPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        passPanel.setOpaque(false);
        JLabel pLabel = new JLabel("Password:   ");
        pLabel.setFont(FONT_NORMAL);
        passPanel.add(pLabel);
        passPanel.add(passField);
        loginBox.add(passPanel);

        loginBox.add(Box.createRigidArea(new Dimension(0, 15)));
        loginBox.add(errorLabel);
        loginBox.add(Box.createRigidArea(new Dimension(0, 25)));
        loginBox.add(buttonPanel);

        wrapper.add(loginBox);
        return wrapper;
    }

    private static void startGameFlow(Component parent) {
        // Custom colorful options dialog
        UIManager.put("OptionPane.background", Color.WHITE);
        UIManager.put("Panel.background", Color.WHITE);

        String[] options = { "Easy", "Medium", "Hard" };
        int choice = JOptionPane.showOptionDialog(parent,
                "Select Difficulty Level",
                "New Game",
                JOptionPane.DEFAULT_OPTION,
                JOptionPane.QUESTION_MESSAGE,
                null, options, options[0]);

        if (choice >= 0) {
            String difficulty = options[choice];
            generateNewPuzzle(difficulty);
            cardLayout.show(mainContainer, "GAME");
        }
    }

    private static JPanel createGamePanel(JFrame fr) {
        JPanel mainPanel = new GradientPanel(new BorderLayout(20, 20));
        mainPanel.setBorder(new EmptyBorder(30, 40, 30, 40));

        // Top Panel for Timer and Header
        JPanel topPanel = new JPanel(new BorderLayout());
        topPanel.setOpaque(false);

        JLabel headerLabel = new JLabel("Sudoku Pro");
        headerLabel.setFont(new Font("Segoe UI", Font.BOLD, 42));
        headerLabel.setForeground(Color.WHITE);

        timerLabel = new JLabel("00:00");
        timerLabel.setFont(new Font("Segoe UI", Font.BOLD, 36));
        timerLabel.setForeground(Color.WHITE);

        topPanel.add(headerLabel, BorderLayout.WEST);
        topPanel.add(timerLabel, BorderLayout.EAST);
        mainPanel.add(topPanel, BorderLayout.NORTH);

        // Sudoku Board Panel
        JPanel boardPanelWrapper = new JPanel(new GridBagLayout());
        boardPanelWrapper.setOpaque(false);

        JPanel boardPanel = new JPanel(new GridLayout(9, 9));
        boardPanel.setBackground(new Color(50, 50, 50));
        boardPanel.setBorder(new LineBorder(new Color(50, 50, 50), 3, true));

        for (int row = 0; row < 9; row++) {
            for (int col = 0; col < 9; col++) {
                JTextField cell = new JTextField();
                cell.setFont(FONT_CELL);
                cell.setHorizontalAlignment(JTextField.CENTER);
                cell.setBorder(BorderFactory.createEmptyBorder());

                PlainDocument doc = (PlainDocument) cell.getDocument();
                doc.setDocumentFilter(new DocumentFilter() {
                    @Override
                    public void replace(FilterBypass fb, int offset, int length, String text, AttributeSet attrs)
                            throws BadLocationException {
                        if (text == null)
                            return;
                        if (fb.getDocument().getLength() - length + text.length() > 1)
                            return;
                        if (text.matches("[1-9]")) {
                            super.replace(fb, offset, length, text, attrs);
                        } else if (text.isEmpty()) {
                            super.replace(fb, offset, length, text, attrs);
                        }
                    }
                });

                cell.getDocument().addDocumentListener(new DocumentListener() {
                    @Override
                    public void insertUpdate(DocumentEvent e) {
                        validateBoard();
                    }

                    @Override
                    public void removeUpdate(DocumentEvent e) {
                        validateBoard();
                    }

                    @Override
                    public void changedUpdate(DocumentEvent e) {
                        validateBoard();
                    }
                });

                final int r = row;
                final int c = col;
                cell.addFocusListener(new FocusAdapter() {
                    @Override
                    public void focusGained(FocusEvent e) {
                        focusedRow = r;
                        focusedCol = c;
                        updateCellColors();
                    }

                    @Override
                    public void focusLost(FocusEvent e) {
                        focusedRow = -1;
                        focusedCol = -1;
                        updateCellColors();
                    }
                });

                cells[row][col] = cell;

                JPanel cellContainer = new JPanel(new BorderLayout());
                cellContainer.setBackground(Color.WHITE);

                int top = (row % 3 == 0 && row != 0) ? 3 : 1;
                int left = (col % 3 == 0 && col != 0) ? 3 : 1;
                int bottom = 0;
                int right = 0;

                cellContainer
                        .setBorder(BorderFactory.createMatteBorder(top, left, bottom, right, new Color(50, 50, 50)));
                cellContainer.add(cell, BorderLayout.CENTER);

                boardPanel.add(cellContainer);
            }
        }

        boardPanel.setPreferredSize(new Dimension(550, 550));
        boardPanelWrapper.add(boardPanel);
        mainPanel.add(boardPanelWrapper, BorderLayout.CENTER);

        // Right Panel for Buttons
        JPanel rightPanel = new JPanel();
        rightPanel.setLayout(new BoxLayout(rightPanel, BoxLayout.Y_AXIS));
        rightPanel.setOpaque(false);
        rightPanel.setBorder(new EmptyBorder(20, 20, 20, 10));

        JButton newGameButton = createStyledButton("New Game", COLOR_PRIMARY, COLOR_PRIMARY_HOVER);
        JButton checkButton = createStyledButton("Check", COLOR_PRIMARY, COLOR_PRIMARY_HOVER);
        JButton hintButton = createStyledButton("Hint", COLOR_SECONDARY, COLOR_SECONDARY_HOVER);
        JButton solveButton = createStyledButton("Solve", COLOR_SECONDARY, COLOR_SECONDARY_HOVER);
        JButton resetButton = createStyledButton("Reset", new Color(253, 203, 110), new Color(225, 177, 44));
        JButton logoutButton = createStyledButton("Logout", new Color(214, 48, 49), new Color(190, 40, 40));

        newGameButton.addActionListener(e -> startGameFlow(fr));

        checkButton.addActionListener(e -> {
            if (isValidSudoku() && isBoardFull()) {
                if (timer != null)
                    timer.stop();
                JOptionPane.showMessageDialog(fr, "Congratulations! Sudoku is correct.");
            } else if (!isValidSudoku()) {
                JOptionPane.showMessageDialog(fr, "There are errors. Invalid inputs are highlighted in RED.");
            } else {
                JOptionPane.showMessageDialog(fr, "Board is valid so far, but incomplete.");
            }
        });

        hintButton.addActionListener(e -> provideHint(fr));

        solveButton.addActionListener(e -> {
            int[][] tempBoard = getCurrentBoardState();
            if (solveSudoku(tempBoard)) {
                for (int i = 0; i < 9; i++) {
                    for (int j = 0; j < 9; j++) {
                        if (currentPuzzle[i][j] == 0) {
                            cells[i][j].setText(String.valueOf(tempBoard[i][j]));
                            cells[i][j].setBackground(COLOR_HIGHLIGHT);
                        }
                    }
                }
                if (timer != null)
                    timer.stop();
            } else {
                JOptionPane.showMessageDialog(fr, "No solution exists for this puzzle state.");
            }
        });

        resetButton.addActionListener(e -> resetBoard());

        logoutButton.addActionListener(e -> {
            if (timer != null)
                timer.stop();
            cardLayout.show(mainContainer, "LOGIN");
        });

        rightPanel.add(Box.createVerticalGlue());
        rightPanel.add(newGameButton);
        rightPanel.add(Box.createRigidArea(new Dimension(0, 25)));
        rightPanel.add(checkButton);
        rightPanel.add(Box.createRigidArea(new Dimension(0, 25)));
        rightPanel.add(hintButton);
        rightPanel.add(Box.createRigidArea(new Dimension(0, 25)));
        rightPanel.add(solveButton);
        rightPanel.add(Box.createRigidArea(new Dimension(0, 25)));
        rightPanel.add(resetButton);
        rightPanel.add(Box.createRigidArea(new Dimension(0, 60)));
        rightPanel.add(logoutButton);
        rightPanel.add(Box.createVerticalGlue());

        mainPanel.add(rightPanel, BorderLayout.EAST);

        return mainPanel;
    }

    private static JButton createStyledButton(String text, Color bg, Color hoverBg) {
        JButton btn = new JButton(text) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(getBackground());
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 15, 15);
                super.paintComponent(g);
                g2.dispose();
            }
        };
        btn.setFont(new Font("Segoe UI", Font.BOLD, 16));
        btn.setForeground(Color.WHITE);
        btn.setBackground(bg);
        btn.setFocusPainted(false);
        btn.setContentAreaFilled(false);
        btn.setBorderPainted(false);
        btn.setOpaque(false);
        btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btn.setMaximumSize(new Dimension(150, 50));
        btn.setPreferredSize(new Dimension(150, 50));
        btn.setAlignmentX(Component.CENTER_ALIGNMENT);

        // Add drop shadow effect
        btn.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createEmptyBorder(2, 2, 5, 2),
                BorderFactory.createEmptyBorder(5, 10, 5, 10)));

        btn.addMouseListener(new MouseAdapter() {
            public void mouseEntered(MouseEvent e) {
                btn.setBackground(hoverBg);
            }

            public void mouseExited(MouseEvent e) {
                btn.setBackground(bg);
            }
        });

        return btn;
    }

    private static void setupTimer() {
        if (timer != null) {
            timer.stop();
        }
        secondsElapsed = 0;
        timerLabel.setText("00:00");
        timer = new Timer(1000, e -> {
            secondsElapsed++;
            int minutes = secondsElapsed / 60;
            int seconds = secondsElapsed % 60;
            timerLabel.setText(String.format("%02d:%02d", minutes, seconds));
        });
        timer.start();
    }

    private static void generateNewPuzzle(String difficulty) {
        int emptyCellsCount;
        switch (difficulty.toLowerCase()) {
            case "hard":
                emptyCellsCount = 55;
                break;
            case "medium":
                emptyCellsCount = 45;
                break;
            case "easy":
            default:
                emptyCellsCount = 30;
                break;
        }

        // Generate full solved board
        int[][] fullBoard = new int[9][9];
        fillBoardRandomly(fullBoard);

        // Save solution
        for (int i = 0; i < 9; i++) {
            System.arraycopy(fullBoard[i], 0, solution[i], 0, 9);
        }

        // Remove numbers to create puzzle
        int[][] puzzle = new int[9][9];
        for (int i = 0; i < 9; i++) {
            System.arraycopy(fullBoard[i], 0, puzzle[i], 0, 9);
        }

        Random rand = new Random();
        int cellsRemoved = 0;
        while (cellsRemoved < emptyCellsCount) {
            int r = rand.nextInt(9);
            int c = rand.nextInt(9);
            if (puzzle[r][c] != 0) {
                puzzle[r][c] = 0;
                cellsRemoved++;
            }
        }

        // Load into current puzzle state
        for (int i = 0; i < 9; i++) {
            System.arraycopy(puzzle[i], 0, currentPuzzle[i], 0, 9);
        }

        resetBoardStateVariables();
        populateBoardUI();
        setupTimer();
    }

    private static boolean fillBoardRandomly(int[][] board) {
        List<Integer> numbers = new ArrayList<>();
        for (int i = 1; i <= 9; i++)
            numbers.add(i);

        for (int row = 0; row < 9; row++) {
            for (int col = 0; col < 9; col++) {
                if (board[row][col] == 0) {
                    Collections.shuffle(numbers);
                    for (int num : numbers) {
                        if (isSafe(board, row, col, num)) {
                            board[row][col] = num;
                            if (fillBoardRandomly(board))
                                return true;
                            else
                                board[row][col] = 0;
                        }
                    }
                    return false;
                }
            }
        }
        return true;
    }

    private static void resetBoardStateVariables() {
        isHint = new boolean[9][9];
        isError = new boolean[9][9];
        focusedRow = -1;
        focusedCol = -1;
    }

    private static void populateBoardUI() {
        for (int row = 0; row < 9; row++) {
            for (int col = 0; col < 9; col++) {
                if (currentPuzzle[row][col] != 0) {
                    cells[row][col].setText(String.valueOf(currentPuzzle[row][col]));
                    cells[row][col].setEditable(false);
                    cells[row][col].setFocusable(false);
                } else {
                    cells[row][col].setText("");
                    cells[row][col].setEditable(true);
                    cells[row][col].setFocusable(true);
                }
            }
        }
        updateCellColors();
    }

    private static void resetBoard() {
        for (int row = 0; row < 9; row++) {
            for (int col = 0; col < 9; col++) {
                if (currentPuzzle[row][col] == 0) {
                    cells[row][col].setText("");
                    isHint[row][col] = false;
                }
            }
        }
        setupTimer();
        validateBoard();
    }

    private static void updateCellColors() {
        for (int r = 0; r < 9; r++) {
            for (int c = 0; c < 9; c++) {
                if (currentPuzzle[r][c] != 0) {
                    cells[r][c].setBackground(COLOR_PREFILLED);
                    cells[r][c].setForeground(new Color(60, 60, 60));
                } else if (isError[r][c]) {
                    cells[r][c].setBackground(COLOR_ERROR);
                    cells[r][c].setForeground(Color.BLACK);
                } else if (isHint[r][c]) {
                    cells[r][c].setBackground(COLOR_HINT);
                    cells[r][c].setForeground(Color.BLACK);
                } else if (focusedRow != -1 && focusedCol != -1 && (r == focusedRow || c == focusedCol)) {
                    cells[r][c].setBackground(COLOR_HIGHLIGHT);
                    cells[r][c].setForeground(Color.BLACK);
                } else {
                    cells[r][c].setBackground(COLOR_INPUT);
                    cells[r][c].setForeground(Color.BLACK);
                }
            }
        }
    }

    private static void validateBoard() {
        for (int i = 0; i < 9; i++) {
            for (int j = 0; j < 9; j++) {
                isError[i][j] = false;
            }
        }

        int[][] board = getCurrentBoardState();

        for (int i = 0; i < 9; i++) {
            int[] count = new int[10];
            for (int j = 0; j < 9; j++) {
                int val = board[i][j];
                if (val != 0)
                    count[val]++;
            }
            for (int j = 0; j < 9; j++) {
                int val = board[i][j];
                if (val != 0 && count[val] > 1 && currentPuzzle[i][j] == 0) {
                    isError[i][j] = true;
                }
            }
        }

        for (int i = 0; i < 9; i++) {
            int[] count = new int[10];
            for (int j = 0; j < 9; j++) {
                int val = board[j][i];
                if (val != 0)
                    count[val]++;
            }
            for (int j = 0; j < 9; j++) {
                int val = board[j][i];
                if (val != 0 && count[val] > 1 && currentPuzzle[j][i] == 0) {
                    isError[j][i] = true;
                }
            }
        }

        for (int block = 0; block < 9; block++) {
            int[] count = new int[10];
            int startRow = 3 * (block / 3);
            int startCol = 3 * (block % 3);

            for (int i = 0; i < 3; i++) {
                for (int j = 0; j < 3; j++) {
                    int val = board[startRow + i][startCol + j];
                    if (val != 0)
                        count[val]++;
                }
            }

            for (int i = 0; i < 3; i++) {
                for (int j = 0; j < 3; j++) {
                    int r = startRow + i;
                    int c = startCol + j;
                    int val = board[r][c];
                    if (val != 0 && count[val] > 1 && currentPuzzle[r][c] == 0) {
                        isError[r][c] = true;
                    }
                }
            }
        }
        SwingUtilities.invokeLater(SudokuBoard::updateCellColors);
    }

    private static int[][] getCurrentBoardState() {
        int[][] board = new int[9][9];
        for (int i = 0; i < 9; i++) {
            for (int j = 0; j < 9; j++) {
                if (currentPuzzle[i][j] != 0) {
                    board[i][j] = currentPuzzle[i][j];
                } else {
                    String text = cells[i][j].getText().trim();
                    board[i][j] = text.isEmpty() ? 0 : Integer.parseInt(text);
                }
            }
        }
        return board;
    }

    private static boolean isValidSudoku() {
        validateBoard();
        for (int i = 0; i < 9; i++) {
            for (int j = 0; j < 9; j++) {
                if (isError[i][j])
                    return false;
            }
        }
        return true;
    }

    private static boolean isBoardFull() {
        for (int i = 0; i < 9; i++) {
            for (int j = 0; j < 9; j++) {
                if (cells[i][j].getText().trim().isEmpty())
                    return false;
            }
        }
        return true;
    }

    private static void provideHint(JFrame fr) {
        if (!isValidSudoku()) {
            JOptionPane.showMessageDialog(fr, "Please fix highlighted errors before asking for a hint.");
            return;
        }

        List<int[]> emptyCells = new ArrayList<>();
        for (int r = 0; r < 9; r++) {
            for (int c = 0; c < 9; c++) {
                if (cells[r][c].getText().trim().isEmpty()) {
                    emptyCells.add(new int[] { r, c });
                }
            }
        }

        if (emptyCells.isEmpty()) {
            JOptionPane.showMessageDialog(fr, "Board is already full!");
            return;
        }

        Random rand = new Random();
        int[] hintCell = emptyCells.get(rand.nextInt(emptyCells.size()));
        int r = hintCell[0];
        int c = hintCell[1];

        cells[r][c].setText(String.valueOf(solution[r][c]));
        isHint[r][c] = true;
        updateCellColors();
    }

    private static boolean solveSudoku(int[][] board) {
        for (int row = 0; row < 9; row++) {
            for (int col = 0; col < 9; col++) {
                if (board[row][col] == 0) {
                    for (int num = 1; num <= 9; num++) {
                        if (isSafe(board, row, col, num)) {
                            board[row][col] = num;
                            if (solveSudoku(board))
                                return true;
                            else
                                board[row][col] = 0;
                        }
                    }
                    return false;
                }
            }
        }
        return true;
    }

    private static boolean isSafe(int[][] board, int row, int col, int num) {
        for (int i = 0; i < 9; i++) {
            if (board[row][i] == num || board[i][col] == num)
                return false;
        }

        int startRow = row - row % 3;
        int startCol = col - col % 3;

        for (int i = 0; i < 3; i++) {
            for (int j = 0; j < 3; j++) {
                if (board[startRow + i][startCol + j] == num)
                    return false;
            }
        }

        return true;
    }
}
