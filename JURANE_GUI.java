import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.geom.RoundRectangle2D;
import java.io.*;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.util.*;
import java.util.List;

public class JURANE_GUI {

    static class DayRecord {
        int steps = 0;
        int calories = 0;
        int water = 0;
        List<String> logs = new ArrayList<>();
    }

    static Map<String, DayRecord> days = new HashMap<>();
    static String todayKey = LocalDate.now().toString();
    static YearMonth currentMonth = YearMonth.now();
    static String selectedCalDate = todayKey;
    static String bmiScore = "--";
    static String bmiCategory = "Not calculated";
    static Color bmiColor = new Color(224, 64, 251);
    static String chartMetric = "calories";
    static final String SAVE_FILE = "fitness_squad_data.txt";

    static final Color BG_TOP = new Color(27, 7, 24);
    static final Color BG_BOTTOM = new Color(9, 9, 14);
    static final Color CARD_BG = new Color(20, 20, 29);
    static final Color CARD_BORDER = new Color(45, 45, 58);
    static final Color INPUT_BG = new Color(34, 34, 46);
    static final Color TEAL = new Color(0, 173, 181);
    static final Color GREEN = new Color(76, 175, 80);
    static final Color ORANGE = new Color(255, 87, 34);
    static final Color PURPLE = new Color(224, 64, 251);
    static final Color YELLOW = new Color(255, 193, 7);
    static final Color RED = new Color(244, 67, 54);
    static final Color TEXT_SUB = new Color(158, 158, 158);

    static JLabel stepsValLbl, stepsSubLbl, calValLbl, calSubLbl, waterValLbl, waterSubLbl, bmiValLbl, bmiCatLbl;
    static RoundedBar stepsBar, calBar, waterBar, bmiBar;
    static ChartPanel chartPanel;
    static JLabel activeDaysLbl, streakLbl;
    static JButton tabCalBtn, tabStepsBtn, tabWorkBtn;
    static DefaultListModel<String> historyModel = new DefaultListModel<>();

    static JLabel monthLabel, selDateTitle, calSummaryLbl;
    static JPanel calGridPanel;
    static DefaultListModel<String> calLogModel = new DefaultListModel<>();

    public static void main(String[] args) {
        loadData(new File(SAVE_FILE));
        ensureDay(todayKey);
        SwingUtilities.invokeLater(JURANE_GUI::buildUI);
    }

    static DayRecord ensureDay(String key) {
        days.putIfAbsent(key, new DayRecord());
        return days.get(key);
    }

    static void buildUI() {
        JFrame frame = new JFrame("TRACK YOUR FIT");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setSize(1120, 780);

        JPanel root = new JPanel(new BorderLayout(16, 16)) {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g;
                g2.setPaint(new GradientPaint(0, 0, BG_TOP, getWidth(), getHeight(), BG_BOTTOM));
                g2.fillRect(0, 0, getWidth(), getHeight());
            }
        };
        root.setBorder(new EmptyBorder(20, 24, 20, 24));

        RoundedPanel topBar = new RoundedPanel(18, CARD_BG);
        topBar.setLayout(new BorderLayout());
        topBar.setBorder(new EmptyBorder(16, 22, 16, 22));

        JPanel brandBox = new JPanel(new GridLayout(2, 1, 0, 2));
        brandBox.setOpaque(false);
        JLabel brandTitle = new JLabel("TRACK YOUR FIT");
        brandTitle.setForeground(TEAL);
        brandTitle.setFont(new Font("Segoe UI", Font.BOLD, 21));
        String dateText = LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE, MMMM d, yyyy"));
        JLabel brandSub = new JLabel(dateText);
        brandSub.setForeground(TEXT_SUB);
        brandSub.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        brandBox.add(brandTitle);
        brandBox.add(brandSub);
        topBar.add(brandBox, BorderLayout.WEST);

        JPanel navActions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 2));
        navActions.setOpaque(false);
        JButton btnDash = makeBtn("Dashboard", TEAL);
        JButton btnCal = makeBtn("Exercise Calendar", INPUT_BG);
        JButton btnExport = makeBtn("Export Backup", INPUT_BG);
        JButton btnImport = makeBtn("Import Backup", INPUT_BG);
        JButton btnReset = makeBtn("Reset Today", INPUT_BG);

        navActions.add(btnDash);
        navActions.add(btnCal);
        navActions.add(btnExport);
        navActions.add(btnImport);
        navActions.add(btnReset);
        topBar.add(navActions, BorderLayout.EAST);
        root.add(topBar, BorderLayout.NORTH);

        CardLayout views = new CardLayout();
        JPanel viewContainer = new JPanel(views);
        viewContainer.setOpaque(false);
        viewContainer.add(createDashboardView(frame), "DASH");
        viewContainer.add(createCalendarView(), "CAL");
        root.add(viewContainer, BorderLayout.CENTER);

        btnDash.addActionListener(e -> {
            btnDash.setBackground(TEAL);
            btnCal.setBackground(INPUT_BG);
            refreshDashboard();
            views.show(viewContainer, "DASH");
        });

        btnCal.addActionListener(e -> {
            btnCal.setBackground(TEAL);
            btnDash.setBackground(INPUT_BG);
            refreshCalendar();
            views.show(viewContainer, "CAL");
        });

        btnExport.addActionListener(e -> {
            JFileChooser chooser = new JFileChooser();
            chooser.setSelectedFile(new File("fitness_squad_backup.txt"));
            if (chooser.showSaveDialog(frame) == JFileChooser.APPROVE_OPTION) {
                saveData(chooser.getSelectedFile());
                JOptionPane.showMessageDialog(frame, "Backup exported!");
            }
        });

        btnImport.addActionListener(e -> {
            JFileChooser chooser = new JFileChooser();
            if (chooser.showOpenDialog(frame) == JFileChooser.APPROVE_OPTION) {
                loadData(chooser.getSelectedFile());
                ensureDay(todayKey);
                saveData(new File(SAVE_FILE));
                refreshDashboard();
                JOptionPane.showMessageDialog(frame, "Backup restored!");
            }
        });

        btnReset.addActionListener(e -> {
            int ok = JOptionPane.showConfirmDialog(frame, "Reset all stats and logs for today?", "Reset Today", JOptionPane.YES_NO_OPTION);
            if (ok == JOptionPane.YES_OPTION) {
                days.put(todayKey, new DayRecord());
                saveData(new File(SAVE_FILE));
                refreshDashboard();
            }
        });

        frame.setContentPane(root);
        refreshDashboard();
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);
    }

    static JPanel createDashboardView(JFrame frame) {
        JPanel wrap = new JPanel(new BorderLayout(16, 16));
        wrap.setOpaque(false);

        JPanel kpiGrid = new JPanel(new GridLayout(1, 4, 16, 0));
        kpiGrid.setOpaque(false);

        stepsValLbl = new JLabel("0");
        stepsSubLbl = new JLabel("Goal: 10,000 steps (0%)");
        stepsBar = new RoundedBar(GREEN);
        kpiGrid.add(makeKpiCard("STEPS TAKEN", stepsValLbl, stepsSubLbl, stepsBar, GREEN));

        calValLbl = new JLabel("0 kcal");
        calSubLbl = new JLabel("Goal: 500 kcal (0%)");
        calBar = new RoundedBar(ORANGE);
        kpiGrid.add(makeKpiCard("CALORIES BURNED", calValLbl, calSubLbl, calBar, ORANGE));

        waterValLbl = new JLabel("0 ml");
        waterSubLbl = new JLabel("Goal: 2,500 ml (0%)");
        waterBar = new RoundedBar(TEAL);
        kpiGrid.add(makeKpiCard("WATER INTAKE", waterValLbl, waterSubLbl, waterBar, TEAL));

        bmiValLbl = new JLabel("--");
        bmiCatLbl = new JLabel("Not calculated");
        bmiBar = new RoundedBar(PURPLE);
        kpiGrid.add(makeKpiCard("LATEST BMI", bmiValLbl, bmiCatLbl, bmiBar, PURPLE));

        wrap.add(kpiGrid, BorderLayout.NORTH);

        RoundedPanel chartCard = new RoundedPanel(18, CARD_BG);
        chartCard.setLayout(new BorderLayout(10, 10));
        chartCard.setBorder(new EmptyBorder(16, 20, 14, 20));

        JPanel chartHeader = new JPanel(new BorderLayout());
        chartHeader.setOpaque(false);
        JLabel chartTitle = new JLabel("7-Day Exercise Consistency");
        chartTitle.setForeground(Color.WHITE);
        chartTitle.setFont(new Font("Segoe UI", Font.BOLD, 15));
        chartHeader.add(chartTitle, BorderLayout.WEST);

        JPanel tabBox = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        tabBox.setOpaque(false);
        tabCalBtn = makeSmallTab("Calories", true);
        tabStepsBtn = makeSmallTab("Steps", false);
        tabWorkBtn = makeSmallTab("Workouts", false);

        tabCalBtn.addActionListener(e -> setChartMetric("calories"));
        tabStepsBtn.addActionListener(e -> setChartMetric("steps"));
        tabWorkBtn.addActionListener(e -> setChartMetric("workouts"));

        tabBox.add(tabCalBtn);
        tabBox.add(tabStepsBtn);
        tabBox.add(tabWorkBtn);
        chartHeader.add(tabBox, BorderLayout.EAST);
        chartCard.add(chartHeader, BorderLayout.NORTH);

        chartPanel = new ChartPanel();
        chartPanel.setPreferredSize(new Dimension(800, 185));
        chartCard.add(chartPanel, BorderLayout.CENTER);

        JPanel chartFooter = new JPanel(new BorderLayout());
        chartFooter.setOpaque(false);
        activeDaysLbl = new JLabel("Active Days: 0 / 7 days");
        activeDaysLbl.setForeground(TEXT_SUB);
        activeDaysLbl.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        streakLbl = new JLabel("Current Streak: 0 days");
        streakLbl.setForeground(TEXT_SUB);
        streakLbl.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        chartFooter.add(activeDaysLbl, BorderLayout.WEST);
        chartFooter.add(streakLbl, BorderLayout.EAST);
        chartCard.add(chartFooter, BorderLayout.SOUTH);

        wrap.add(chartCard, BorderLayout.CENTER);

        JPanel bottomGrid = new JPanel(new GridLayout(1, 2, 16, 0));
        bottomGrid.setOpaque(false);

        RoundedPanel logPanel = new RoundedPanel(18, CARD_BG);
        logPanel.setLayout(new GridLayout(4, 1, 8, 8));
        logPanel.setBorder(new EmptyBorder(14, 18, 14, 18));

        JTextField stepField = makeInput();
        JButton addStepBtn = makeBtn("Add Steps", GREEN);
        addStepBtn.addActionListener(e -> {
            try {
                int s = Integer.parseInt(stepField.getText().trim());
                if (s > 0) {
                    DayRecord t = ensureDay(todayKey);
                    t.steps += s;
                    t.calories += Math.round(s * 0.04);
                    stepField.setText("");
                    addTodayLog(String.format("Walked %,d steps", s));
                }
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(frame, "Enter a valid step count.");
            }
        });
        logPanel.add(makeRow("Steps:", stepField, addStepBtn));

        JComboBox<String> waterCombo = new JComboBox<>(new String[]{"250", "500", "750", "1000"});
        JButton addWaterBtn = makeBtn("Add Water (ml)", TEAL);
        addWaterBtn.addActionListener(e -> {
            int ml = Integer.parseInt((String) waterCombo.getSelectedItem());
            ensureDay(todayKey).water += ml;
            addTodayLog("Drank " + ml + " ml water");
        });
        logPanel.add(makeRow("Water:", waterCombo, addWaterBtn));

        JPanel wRow = new JPanel(new GridLayout(1, 3, 6, 0));
        wRow.setOpaque(false);
        JTextField wName = makeInput();
        JTextField wKcal = makeInput();
        JButton addWorkBtn = makeBtn("Log Workout", ORANGE);
        addWorkBtn.addActionListener(e -> {
            try {
                String n = wName.getText().trim();
                int k = Integer.parseInt(wKcal.getText().trim());
                if (!n.isEmpty() && k > 0) {
                    ensureDay(todayKey).calories += k;
                    wName.setText("");
                    wKcal.setText("");
                    addTodayLog(n + " (" + k + " kcal burned)");
                }
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(frame, "Enter workout name & calories.");
            }
        });
        wRow.add(wName);
        wRow.add(wKcal);
        wRow.add(addWorkBtn);
        logPanel.add(wRow);

        JPanel bmiRow = new JPanel(new GridLayout(1, 3, 6, 0));
        bmiRow.setOpaque(false);
        JTextField weightIn = makeInput();
        JTextField heightIn = makeInput();
        JButton calcBmiBtn = makeBtn("Calculate BMI", new Color(160, 6, 112));
        calcBmiBtn.addActionListener(e -> {
            try {
                double w = Double.parseDouble(weightIn.getText().trim());
                double h = Double.parseDouble(heightIn.getText().trim());
                if (w > 0 && h > 0) {
                    double bmi = w / Math.pow(h / 100.0, 2);
                    bmiScore = String.format("%.1f", bmi);
                    if (bmi < 18.5) { bmiCategory = "Underweight (Small)"; bmiColor = TEAL; }
                    else if (bmi <= 24.9) { bmiCategory = "Normal Weight"; bmiColor = GREEN; }
                    else if (bmi <= 29.9) { bmiCategory = "Overweight"; bmiColor = YELLOW; }
                    else { bmiCategory = "Obese"; bmiColor = RED; }
                    addTodayLog("Calculated BMI: " + bmiScore + " (" + bmiCategory + ")");
                }
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(frame, "Enter weight (kg) and height (cm).");
            }
        });
        bmiRow.add(weightIn);
        bmiRow.add(heightIn);
        bmiRow.add(calcBmiBtn);
        logPanel.add(bmiRow);

        RoundedPanel histCard = new RoundedPanel(18, CARD_BG);
        histCard.setLayout(new BorderLayout(8, 8));
        histCard.setBorder(new EmptyBorder(14, 18, 14, 18));
        JLabel hTitle = new JLabel("TODAY'S ACTIVITY LOG");
        hTitle.setForeground(Color.WHITE);
        hTitle.setFont(new Font("Segoe UI", Font.BOLD, 13));
        histCard.add(hTitle, BorderLayout.NORTH);

        JList<String> hList = new JList<>(historyModel);
        hList.setBackground(INPUT_BG);
        hList.setForeground(Color.WHITE);
        hList.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        JScrollPane scroll = new JScrollPane(hList);
        scroll.setPreferredSize(new Dimension(400, 120));
        histCard.add(scroll, BorderLayout.CENTER);

        bottomGrid.add(logPanel);
        bottomGrid.add(histCard);
        wrap.add(bottomGrid, BorderLayout.SOUTH);

        return wrap;
    }

    static JPanel createCalendarView() {
        JPanel grid = new JPanel(new GridLayout(1, 2, 16, 0));
        grid.setOpaque(false);

        RoundedPanel left = new RoundedPanel(18, CARD_BG);
        left.setLayout(new BorderLayout(10, 10));
        left.setBorder(new EmptyBorder(18, 20, 18, 20));

        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        JButton prev = makeBtn("< Prev", INPUT_BG);
        JButton next = makeBtn("Next >", INPUT_BG);
        monthLabel = new JLabel("", SwingConstants.CENTER);
        monthLabel.setForeground(Color.WHITE);
        monthLabel.setFont(new Font("Segoe UI", Font.BOLD, 16));

        prev.addActionListener(e -> { currentMonth = currentMonth.minusMonths(1); refreshCalendar(); });
        next.addActionListener(e -> { currentMonth = currentMonth.plusMonths(1); refreshCalendar(); });

        header.add(prev, BorderLayout.WEST);
        header.add(monthLabel, BorderLayout.CENTER);
        header.add(next, BorderLayout.EAST);

        JPanel centerBox = new JPanel(new BorderLayout(6, 6));
        centerBox.setOpaque(false);
        JPanel daysHeader = new JPanel(new GridLayout(1, 7, 6, 0));
        daysHeader.setOpaque(false);
        for (String d : new String[]{"Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat"}) {
            JLabel l = new JLabel(d, SwingConstants.CENTER);
            l.setForeground(TEXT_SUB);
            l.setFont(new Font("Segoe UI", Font.BOLD, 12));
            daysHeader.add(l);
        }

        calGridPanel = new JPanel(new GridLayout(0, 7, 6, 6));
        calGridPanel.setOpaque(false);
        centerBox.add(daysHeader, BorderLayout.NORTH);
        centerBox.add(calGridPanel, BorderLayout.CENTER);

        left.add(header, BorderLayout.NORTH);
        left.add(centerBox, BorderLayout.CENTER);

        RoundedPanel right = new RoundedPanel(18, CARD_BG);
        right.setLayout(new BorderLayout(10, 10));
        right.setBorder(new EmptyBorder(18, 20, 18, 20));

        JPanel info = new JPanel(new GridLayout(2, 1, 4, 4));
        info.setOpaque(false);
        selDateTitle = new JLabel("Records for " + selectedCalDate);
        selDateTitle.setForeground(TEAL);
        selDateTitle.setFont(new Font("Segoe UI", Font.BOLD, 16));
        calSummaryLbl = new JLabel("Steps: 0 | Calories: 0 kcal | Water: 0 ml");
        calSummaryLbl.setForeground(Color.WHITE);
        calSummaryLbl.setFont(new Font("Segoe UI", Font.BOLD, 13));
        info.add(selDateTitle);
        info.add(calSummaryLbl);
        right.add(info, BorderLayout.NORTH);

        JList<String> cList = new JList<>(calLogModel);
        cList.setBackground(INPUT_BG);
        cList.setForeground(Color.WHITE);
        cList.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        right.add(new JScrollPane(cList), BorderLayout.CENTER);

        grid.add(left);
        grid.add(right);
        return grid;
    }

    static void setChartMetric(String metric) {
        chartMetric = metric;
        tabCalBtn.setBackground(metric.equals("calories") ? TEAL : INPUT_BG);
        tabCalBtn.setForeground(metric.equals("calories") ? Color.WHITE : TEXT_SUB);
        tabStepsBtn.setBackground(metric.equals("steps") ? TEAL : INPUT_BG);
        tabStepsBtn.setForeground(metric.equals("steps") ? Color.WHITE : TEXT_SUB);
        tabWorkBtn.setBackground(metric.equals("workouts") ? TEAL : INPUT_BG);
        tabWorkBtn.setForeground(metric.equals("workouts") ? Color.WHITE : TEXT_SUB);
        refreshDashboard();
    }

    static void addTodayLog(String text) {
        String time = LocalTime.now().format(DateTimeFormatter.ofPattern("hh:mm a"));
        ensureDay(todayKey).logs.add(0, "[" + time + "] " + text);
        saveData(new File(SAVE_FILE));
        refreshDashboard();
    }

    static void refreshDashboard() {
        DayRecord today = ensureDay(todayKey);

        int sPct = Math.min(100, Math.round((today.steps / 10000.0f) * 100));
        stepsValLbl.setText(String.format("%,d", today.steps));
        stepsSubLbl.setText(String.format("Goal: 10,000 steps (%d%%)", sPct));
        stepsBar.setProgress(sPct / 100.0);

        int cPct = Math.min(100, Math.round((today.calories / 500.0f) * 100));
        calValLbl.setText(String.format("%,d kcal", today.calories));
        calSubLbl.setText(String.format("Goal: 500 kcal (%d%%)", cPct));
        calBar.setProgress(cPct / 100.0);

        int wPct = Math.min(100, Math.round((today.water / 2500.0f) * 100));
        waterValLbl.setText(String.format("%,d ml", today.water));
        waterSubLbl.setText(String.format("Goal: 2,500 ml (%d%%)", wPct));
        waterBar.setProgress(wPct / 100.0);

        bmiValLbl.setText(bmiScore);
        bmiValLbl.setForeground(bmiColor);
        bmiCatLbl.setText(bmiCategory);
        bmiBar.setFillColor(bmiColor);
        bmiBar.setProgress(bmiScore.equals("--") ? 0.0 : 1.0);

        historyModel.clear();
        if (today.logs.isEmpty()) {
            historyModel.addElement("No activities logged yet today.");
        } else {
            for (String s : today.logs) historyModel.addElement(s);
        }

        int active = 0;
        for (int i = 6; i >= 0; i--) {
            DayRecord r = days.get(LocalDate.now().minusDays(i).toString());
            if (r != null && (r.calories > 0 || r.steps > 0 || !r.logs.isEmpty())) active++;
        }
        int streak = 0;
        for (int s = 0; s < 365; s++) {
            DayRecord r = days.get(LocalDate.now().minusDays(s).toString());
            if (r != null && (r.calories > 0 || r.steps > 0 || !r.logs.isEmpty())) streak++;
            else if (s > 0) break;
        }
        activeDaysLbl.setText("Active Days: " + active + " / 7 days");
        streakLbl.setText("Current Streak: " + streak + (streak == 1 ? " day" : " days"));
        chartPanel.repaint();
    }

    static void refreshCalendar() {
        String mName = currentMonth.getMonth().getDisplayName(TextStyle.FULL, Locale.ENGLISH);
        monthLabel.setText(mName + " " + currentMonth.getYear());
        calGridPanel.removeAll();

        int firstDow = currentMonth.atDay(1).getDayOfWeek().getValue() % 7;
        for (int b = 0; b < firstDow; b++) {
            JPanel blank = new JPanel();
            blank.setOpaque(false);
            calGridPanel.add(blank);
        }

        for (int d = 1; d <= currentMonth.lengthOfMonth(); d++) {
            String key = currentMonth.atDay(d).toString();
            DayRecord r = days.get(key);
            boolean hasData = r != null && (r.calories > 0 || r.steps > 0 || !r.logs.isEmpty());

            JButton btn = new JButton(hasData ? d + " •" : String.valueOf(d));
            btn.setFocusPainted(false);
            btn.setFont(new Font("Segoe UI", Font.BOLD, 13));
            if (key.equals(selectedCalDate)) {
                btn.setBackground(TEAL);
                btn.setForeground(Color.WHITE);
            } else {
                btn.setBackground(INPUT_BG);
                btn.setForeground(hasData ? GREEN : Color.WHITE);
            }
            btn.addActionListener(e -> { selectedCalDate = key; refreshCalendar(); });
            calGridPanel.add(btn);
        }
        calGridPanel.revalidate();
        calGridPanel.repaint();

        selDateTitle.setText("Records for " + selectedCalDate);
        DayRecord rec = days.get(selectedCalDate);
        calLogModel.clear();
        if (rec == null) {
            calSummaryLbl.setText("Steps: 0 | Calories: 0 kcal | Water: 0 ml");
            calLogModel.addElement("No exercise records saved for this date.");
        } else {
            calSummaryLbl.setText(String.format("Steps: %,d | Calories: %,d kcal | Water: %,d ml", rec.steps, rec.calories, rec.water));
            if (rec.logs.isEmpty()) calLogModel.addElement("No exercise records saved for this date.");
            else for (String l : rec.logs) calLogModel.addElement(l);
        }
    }

    static RoundedPanel makeKpiCard(String title, JLabel val, JLabel sub, RoundedBar bar, Color accent) {
        RoundedPanel card = new RoundedPanel(18, CARD_BG);
        card.setLayout(new GridLayout(4, 1, 0, 4));
        card.setBorder(new EmptyBorder(14, 18, 14, 18));
        JLabel t = new JLabel(title);
        t.setForeground(TEXT_SUB);
        t.setFont(new Font("Segoe UI", Font.BOLD, 11));
        val.setForeground(accent);
        val.setFont(new Font("Segoe UI", Font.BOLD, 24));
        sub.setForeground(TEXT_SUB);
        sub.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        card.add(t);
        card.add(val);
        card.add(sub);
        card.add(bar);
        return card;
    }

    static JPanel makeRow(String lbl, JComponent in, JButton btn) {
        JPanel p = new JPanel(new BorderLayout(8, 0));
        p.setOpaque(false);
        JLabel l = new JLabel(lbl);
        l.setForeground(TEXT_SUB);
        l.setPreferredSize(new Dimension(55, 28));
        p.add(l, BorderLayout.WEST);
        p.add(in, BorderLayout.CENTER);
        p.add(btn, BorderLayout.EAST);
        return p;
    }

    static JTextField makeInput() {
        JTextField tf = new JTextField();
        tf.setBackground(INPUT_BG);
        tf.setForeground(Color.WHITE);
        tf.setCaretColor(Color.WHITE);
        tf.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(CARD_BORDER),
                new EmptyBorder(4, 8, 4, 8)));
        return tf;
    }

    static JButton makeBtn(String text, Color bg) {
        JButton b = new JButton(text);
        b.setBackground(bg);
        b.setForeground(Color.WHITE);
        b.setFocusPainted(false);
        b.setFont(new Font("Segoe UI", Font.BOLD, 12));
        return b;
    }

    static JButton makeSmallTab(String text, boolean active) {
        JButton b = new JButton(text);
        b.setBackground(active ? TEAL : INPUT_BG);
        b.setForeground(active ? Color.WHITE : TEXT_SUB);
        b.setFocusPainted(false);
        b.setFont(new Font("Segoe UI", Font.BOLD, 11));
        return b;
    }

    static class RoundedPanel extends JPanel {
        int radius;
        Color bg;
        RoundedPanel(int radius, Color bg) {
            this.radius = radius;
            this.bg = bg;
            setOpaque(false);
        }
        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(bg);
            g2.fill(new RoundRectangle2D.Double(0, 0, getWidth() - 1, getHeight() - 1, radius, radius));
            g2.setColor(CARD_BORDER);
            g2.draw(new RoundRectangle2D.Double(0, 0, getWidth() - 1, getHeight() - 1, radius, radius));
            g2.dispose();
            super.paintComponent(g);
        }
    }

    static class RoundedBar extends JPanel {
        Color fill;
        double progress = 0.0;
        RoundedBar(Color fill) {
            this.fill = fill;
            setOpaque(false);
        }
        void setProgress(double p) { this.progress = Math.max(0, Math.min(1, p)); repaint(); }
        void setFillColor(Color c) { this.fill = c; repaint(); }
        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int h = 8;
            int y = (getHeight() - h) / 2;
            g2.setColor(new Color(40, 40, 52));
            g2.fill(new RoundRectangle2D.Double(0, y, getWidth(), h, h, h));
            if (progress > 0) {
                g2.setColor(fill);
                g2.fill(new RoundRectangle2D.Double(0, y, getWidth() * progress, h, h, h));
            }
            g2.dispose();
        }
    }

        static class ChartPanel extends JPanel {
        ChartPanel() { setOpaque(false); }
        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            int w = getWidth();
            int h = getHeight();
            int colW = w / 7;
            int trackW = 34;
            int trackTop = 28;
            int trackH = h - 55;

            List<Integer> vals = new ArrayList<>();
            List<String> labels = new ArrayList<>();
            int maxVal = 1;

            for (int offset = 6; offset >= 0; offset--) {
                LocalDate d = LocalDate.now().minusDays(offset);
                DayRecord r = days.getOrDefault(d.toString(), new DayRecord());
                int v = chartMetric.equals("calories") ? r.calories : (chartMetric.equals("steps") ? r.steps : r.logs.size());
                vals.add(v);
                if (v > maxVal) maxVal = v;
                labels.add(offset == 0 ? "Today" : d.getDayOfWeek().getDisplayName(TextStyle.SHORT, Locale.ENGLISH));
            }

            Color barColor = chartMetric.equals("calories") ? ORANGE : (chartMetric.equals("steps") ? GREEN : PURPLE);

            for (int i = 0; i < 7; i++) {
                int cx = i * colW + colW / 2;
                int tx = cx - trackW / 2;

                g2.setColor(TEXT_SUB);
                g2.setFont(new Font("Segoe UI", Font.BOLD, 11));
                String vStr = String.format("%,d", vals.get(i));
                int sw = g2.getFontMetrics().stringWidth(vStr);
                g2.drawString(vStr, cx - sw / 2, 18);

                g2.setColor(new Color(32, 32, 44));
                g2.fill(new RoundRectangle2D.Double(tx, trackTop, trackW, trackH, 10, 10));

                int fillH = vals.get(i) > 0 ? Math.max(10, (int) ((vals.get(i) / (double) maxVal) * trackH)) : 5;
                g2.setColor(i == 6 ? TEAL : barColor);
                g2.fill(new RoundRectangle2D.Double(tx, trackTop + trackH - fillH, trackW, fillH, 10, 10));

                g2.setColor(TEXT_SUB);
                int lw = g2.getFontMetrics().stringWidth(labels.get(i));
                g2.drawString(labels.get(i), cx - lw / 2, h - 8);
            }
            g2.dispose();
        }
    }

    static void saveData(File file) {
        try (PrintWriter out = new PrintWriter(new FileWriter(file))) {
            out.println("BMI|" + bmiScore + "|" + bmiCategory);
            for (Map.Entry<String, DayRecord> e : days.entrySet()) {
                DayRecord r = e.getValue();
                out.println("DAY|" + e.getKey() + "|" + r.steps + "|" + r.calories + "|" + r.water);
                for (String l : r.logs) out.println("LOG|" + e.getKey() + "|" + l);
            }
        } catch (IOException ignored) {}
    }

        static void loadData(File file) {
        if (!file.exists()) return;
        days.clear();
        try (BufferedReader br = new BufferedReader(new FileReader(file))) {
            String line;
            while ((line = br.readLine()) != null) {
                List<String> p = Arrays.asList(line.split("\\|", 3));
                if (p.get(0).equals("BMI") && p.size() == 3) {
                    bmiScore = p.get(1);
                    bmiCategory = p.get(2);
                } else if (p.get(0).equals("DAY")) {
                    List<String> d = Arrays.asList(line.split("\\|"));
                    if (d.size() >= 5) {
                        DayRecord r = ensureDay(d.get(1));
                        r.steps = Integer.parseInt(d.get(2));
                        r.calories = Integer.parseInt(d.get(3));
                        r.water = Integer.parseInt(d.get(4));
                    }
                } else if (p.get(0).equals("LOG") && p.size() == 3) {
                    ensureDay(p.get(1)).logs.add(p.get(2));
                }
            }
        } catch (Exception ignored) {}
    }
}
