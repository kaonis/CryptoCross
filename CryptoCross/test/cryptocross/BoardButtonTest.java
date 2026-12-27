package cryptocross;

import java.awt.Color;
import java.util.ArrayList;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.SwingUtilities;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class BoardButtonTest {
    private final ArrayList<Letter> word = new ArrayList<>();
    private final JButton[][] buttons = new JButton[5][5];
    private Board board;
    private JLabel points;
    private CryptoCross.TileClicks clicks;
    private int swaps;

    @BeforeEach
    void setup() throws Exception {
        Letter[][] letters = new Letter[5][5];
        for (int row = 0; row < letters.length; row++) {
            for (int column = 0; column < letters.length; column++) {
                letters[row][column] = new WhiteLetter('Α');
            }
        }
        letters[0][1] = new BlueLetter('Β');
        letters[2][3] = new RedLetter('Γ');
        board = new Board(5, "test-dictionary.txt", letters);

        SwingUtilities.invokeAndWait(() -> {
            points = new JLabel("0");
            clicks = new CryptoCross.TileClicks(board, word, new WordSelectionService(true),
                    points, new JLabel(), () -> {
                        swaps++;
                        clicks.setSwapMode(false);
                    }, this::refresh);
            for (int row = 0; row < buttons.length; row++) {
                for (int column = 0; column < buttons.length; column++) {
                    buttons[row][column] = new JButton();
                    clicks.bind(buttons[row][column], row, column);
                }
            }
            refresh();
        });
    }

    private void refresh() {
        for (int row = 0; row < buttons.length; row++) {
            for (int column = 0; column < buttons.length; column++) {
                Letter letter = board.getBoardArray()[row][column];
                buttons[row][column].setText(letter.getLetterChar().toString());
                buttons[row][column].setBackground(letter.getColor());
            }
        }
    }

    @Test
    void selectsScoresAndSwapsTheVisibleLetterTwice() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            Letter beta = board.getBoardArray()[0][1];
            Letter gamma = board.getBoardArray()[2][3];
            clicks.setSwapMode(true);
            buttons[0][0].doClick(0);
            buttons[0][1].doClick(0);
            assertSame(beta, board.getBoardArray()[0][0]);
            assertEquals("Β", buttons[0][0].getText());
            assertSelection(0, 0);

            clicks.setSwapMode(true);
            buttons[0][0].doClick(0);
            buttons[2][3].doClick(0);
            assertEquals(2, swaps);
            assertSame(gamma, board.getBoardArray()[0][0]);
            assertSame(beta, board.getBoardArray()[2][3]);
            assertSelection(0, 0);
            assertSelection(2, 3);

            buttons[2][3].doClick(0);
            assertEquals("8", points.getText());
            buttons[0][1].doClick(0); // Far from the new position of Β.
            assertEquals(1, word.size());
            buttons[2][4].doClick(0);
            assertEquals(2, word.size());
            buttons[2][3].doClick(0); // Strict mode only permits deselecting the last letter.
            assertEquals(2, word.size());
            assertEquals(Color.YELLOW, buttons[2][3].getBackground());
        });
    }

    @Test
    void usesReplacementLettersAfterRowDeletion() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            board.deleteRow(2);
            refresh();
            for (int column = 0; column < buttons.length; column++) {
                assertSelection(2, column);
            }
        });
    }

    @Test
    void followsEveryTileThroughShufflesWithoutRebinding() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            board.reorderRow(0);
            refresh();
            board.reorderColumn(3);
            refresh();
            board.reorderBoard();
            refresh();
            for (int row = 0; row < buttons.length; row++) {
                for (int column = 0; column < buttons.length; column++) {
                    assertSelection(row, column);
                }
            }
        });
    }

    private void assertSelection(int row, int column) {
        JButton button = buttons[row][column];
        Letter visible = board.getBoardArray()[row][column];
        assertEquals(1, button.getActionListeners().length);
        button.doClick(0);
        assertEquals(1, word.size());
        Letter selected = word.get(0);
        assertSame(visible, selected);
        assertEquals(button.getText(), selected.getLetterChar().toString());
        assertEquals(row, selected.getXcoord());
        assertEquals(column, selected.getYcoord());
        assertEquals(visible.getPoints().toString(), points.getText());
        assertEquals(Color.YELLOW, button.getBackground());

        button.doClick(0);
        assertTrue(word.isEmpty());
        assertEquals("0", points.getText());
        assertEquals(visible.getColor(), button.getBackground());
    }
}
