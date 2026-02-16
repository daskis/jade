package bookTrading;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;

/**
 * GUI для агента-продавца книг
 * Лабораторная работа №2 - Торговля книгами
 *
 * Позволяет добавлять книги в каталог продавца
 */
public class BookSellerGui extends JFrame {

    private BookSellerAgent myAgent;

    private JTextField titleField;
    private JTextField priceField;

    public BookSellerGui(BookSellerAgent agent) {
        super(agent.getLocalName() + " - Каталог книг");

        myAgent = agent;

        // Создаем панель ввода
        JPanel inputPanel = new JPanel();
        inputPanel.setLayout(new GridLayout(3, 2, 5, 5));
        inputPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        inputPanel.add(new JLabel("Название книги:"));
        titleField = new JTextField(20);
        inputPanel.add(titleField);

        inputPanel.add(new JLabel("Цена:"));
        priceField = new JTextField(10);
        inputPanel.add(priceField);

        // Кнопка добавления
        JButton addButton = new JButton("Добавить в каталог");
        addButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                try {
                    String title = titleField.getText().trim();
                    String priceStr = priceField.getText().trim();

                    if (title.isEmpty()) {
                        JOptionPane.showMessageDialog(BookSellerGui.this,
                            "Введите название книги!", "Ошибка", JOptionPane.ERROR_MESSAGE);
                        return;
                    }

                    if (priceStr.isEmpty()) {
                        JOptionPane.showMessageDialog(BookSellerGui.this,
                            "Введите цену!", "Ошибка", JOptionPane.ERROR_MESSAGE);
                        return;
                    }

                    int price = Integer.parseInt(priceStr);
                    if (price <= 0) {
                        JOptionPane.showMessageDialog(BookSellerGui.this,
                            "Цена должна быть положительным числом!", "Ошибка", JOptionPane.ERROR_MESSAGE);
                        return;
                    }

                    // Добавляем книгу в каталог агента
                    myAgent.updateCatalogue(title, price);

                    // Очищаем поля ввода
                    titleField.setText("");
                    priceField.setText("");

                    JOptionPane.showMessageDialog(BookSellerGui.this,
                        "Книга '" + title + "' добавлена по цене " + price,
                        "Успех", JOptionPane.INFORMATION_MESSAGE);

                } catch (NumberFormatException ex) {
                    JOptionPane.showMessageDialog(BookSellerGui.this,
                        "Цена должна быть числом!", "Ошибка", JOptionPane.ERROR_MESSAGE);
                }
            }
        });

        // Панель с кнопкой
        JPanel buttonPanel = new JPanel();
        buttonPanel.add(addButton);

        // Собираем интерфейс
        getContentPane().add(inputPanel, BorderLayout.CENTER);
        getContentPane().add(buttonPanel, BorderLayout.SOUTH);

        // Обработка закрытия окна
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                myAgent.doDelete();
            }
        });

        setResizable(false);
    }

    /**
     * Показать GUI
     */
    public void showGui() {
        pack();
        // Центрируем окно
        Dimension screenSize = Toolkit.getDefaultToolkit().getScreenSize();
        int centerX = (int) screenSize.getWidth() / 2;
        int centerY = (int) screenSize.getHeight() / 2;
        setLocation(centerX - getWidth() / 2, centerY - getHeight() / 2);
        setVisible(true);
    }
}
