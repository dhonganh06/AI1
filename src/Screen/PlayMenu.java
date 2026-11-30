package src.Screen;

import javafx.geometry.Point2D;
import javafx.scene.Group;
import javafx.scene.control.Button;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.HBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Line;
import javafx.scene.shape.Rectangle;
import javafx.scene.text.Text;

import src.Ai.MctsUct;
import src.Ai.MinimaxAlphaBeta;
import src.Board.BoardData;
import src.Main.StateMachine;
import src.Window.Window;

public class PlayMenu extends Screen {
    private static PlayMenu instance;
    private static final double BOARD_MARGIN = 24;
    private static final double WINDOW_WIDTH = 1280;
    private static final double WINDOW_HEIGHT = 720;
    private static final int MCTS_ITERATIONS = 1500;
    private static final double UCT_EXPLORATION = 0.5;
    private static final int MINIMAX_DEPTH_15X15 = 3;
    private static final int MINIMAX_DEPTH_3X3 = 9;

    private double gridSpacing = 36;
    private double gridLeft;
    private double gridTop;
    private int currentPlayer = BoardData.PLAYER_X;
    private boolean useMinimax = false;
    private boolean is3x3Mode = false;

    private final MctsUct mctsAi = new MctsUct();
    private final MinimaxAlphaBeta minimaxAi = new MinimaxAlphaBeta();
    private final Group boardGroup = new Group();
    private final Group stones = new Group();
    private final Text statusText = new Text();
    private final Button algoButton = new Button();
    private final Button modeButton = new Button();
    private final Button resetButton = new Button("Chơi lại");

    private PlayMenu() {
        super();
        this.root.setPrefSize(WINDOW_WIDTH, WINDOW_HEIGHT);
        root.setStyle("-fx-background-color: #202a32;");

        setupControls();
        drawBoard();

        statusText.setX(40);
        statusText.setY(44);
        statusText.setFill(Color.WHITE);
        statusText.setStyle("-fx-font-size: 19px; -fx-font-weight: bold;");
        updateTurnText();

        root.getChildren().addAll(boardGroup, stones, statusText);
        root.setOnMouseClicked(this::handleBoardClick);
    }

    private void setupControls() {
        updateControlLabels();
        String btnStyle = "-fx-font-size: 14px; -fx-font-weight: bold; -fx-padding: 6 14 6 14; -fx-cursor: hand;";
        algoButton.setStyle(btnStyle);
        modeButton.setStyle(btnStyle);
        resetButton.setStyle(btnStyle);

        algoButton.setOnAction(e -> {
            e.consume();
            useMinimax = !useMinimax;
            updateControlLabels();
            resetGame();
        });

        modeButton.setOnAction(e -> {
            e.consume();
            is3x3Mode = !is3x3Mode;
            if (is3x3Mode) {
                BoardData.configure(3, 3);
            } else {
                BoardData.configure(15, 5);
            }
            updateControlLabels();
            resetGame();
        });

        resetButton.setOnAction(e -> {
            e.consume();
            resetGame();
        });

        HBox controlBar = new HBox(12, algoButton, modeButton, resetButton);
        controlBar.setLayoutX(540);
        controlBar.setLayoutY(18);
        root.getChildren().add(controlBar);
    }

    private void updateControlLabels() {
        algoButton.setText(useMinimax ? "AI: MiniMax (Alpha-Beta)" : "AI: MCTS + UCT");
        modeButton.setText(is3x3Mode ? "Bàn cờ: 3x3 (3 quân)" : "Bàn cờ: 15x15 (5 quân)");
    }

    private void drawBoard() {
        boardGroup.getChildren().clear();
        gridSpacing = is3x3Mode ? 140 : 36;

        double gridWidth = BoardData.COLS * gridSpacing;
        double gridHeight = BoardData.ROWS * gridSpacing;
        double boardWidth = gridWidth + 2 * BOARD_MARGIN;
        double boardHeight = gridHeight + 2 * BOARD_MARGIN;
        double offsetX = (WINDOW_WIDTH - boardWidth) / 2;
        double offsetY = (WINDOW_HEIGHT - boardHeight) / 2 + 20;
        gridLeft = offsetX + BOARD_MARGIN;
        gridTop = offsetY + BOARD_MARGIN;

        Rectangle boardBackground = new Rectangle(
            offsetX,
            offsetY,
            boardWidth,
            boardHeight
        );
        boardBackground.setFill(Color.BURLYWOOD);
        boardBackground.setStroke(Color.DARKGOLDENROD);
        boardGroup.getChildren().add(boardBackground);

        for (int row = 0; row <= BoardData.ROWS; row++) {
            double y = gridTop + row * gridSpacing;
            boardGroup.getChildren().add(
                new Line(gridLeft, y, gridLeft + gridWidth, y)
            );
        }

        for (int col = 0; col <= BoardData.COLS; col++) {
            double x = gridLeft + col * gridSpacing;
            boardGroup.getChildren().add(
                new Line(x, gridTop, x, gridTop + gridHeight)
            );
        }
    }

    private void handleBoardClick(MouseEvent event) {
        if (event.getTarget() instanceof Button) {
            return;
        }
        Point2D point = root.sceneToLocal(event.getSceneX(), event.getSceneY());
        double gridWidth = BoardData.COLS * gridSpacing;
        double gridHeight = BoardData.ROWS * gridSpacing;

        if (point.getX() < gridLeft || point.getX() > gridLeft + gridWidth
                || point.getY() < gridTop || point.getY() > gridTop + gridHeight) {
            return;
        }

        int col = Math.min(
            (int) ((point.getX() - gridLeft) / gridSpacing),
            BoardData.COLS - 1
        );
        int row = Math.min(
            (int) ((point.getY() - gridTop) / gridSpacing),
            BoardData.ROWS - 1
        );
        if (!BoardData.placeStone(row, col, currentPlayer)) {
            statusText.setText("Ô này đã có quân!");
            return;
        }

        drawStone(row, col, currentPlayer);
        if (finishGameIfNeeded(row, col, currentPlayer)) {
            return;
        }

        currentPlayer = BoardData.PLAYER_O;
        statusText.setText("AI đang suy nghĩ...");
        playAiTurn();
    }

    private void playAiTurn() {
        int aiRow = -1;
        int aiCol = -1;

        if (useMinimax) {
            int depth = is3x3Mode ? MINIMAX_DEPTH_3X3 : MINIMAX_DEPTH_15X15;
            MinimaxAlphaBeta.Move move = minimaxAi.findBestMove(BoardData.PLAYER_O, depth);
            if (move != null) {
                aiRow = move.row;
                aiCol = move.col;
            }
        } else {
            double c = is3x3Mode ? Math.sqrt(2.0) : UCT_EXPLORATION;
            MctsUct.Move move = mctsAi.findBestMove(
                BoardData.PLAYER_O,
                MCTS_ITERATIONS,
                c,
                true
            );
            if (move != null) {
                aiRow = move.row;
                aiCol = move.col;
            }
        }

        if (aiRow == -1) {
            if (BoardData.isFull()) {
                showGameOver("Hòa");
                return;
            }
            throw new IllegalStateException("AI không tìm thấy nước đi hợp lệ.");
        }

        if (!BoardData.placeStone(aiRow, aiCol, BoardData.PLAYER_O)) {
            throw new IllegalStateException("AI chọn nước đi không hợp lệ.");
        }

        drawStone(aiRow, aiCol, BoardData.PLAYER_O);
        if (finishGameIfNeeded(aiRow, aiCol, BoardData.PLAYER_O)) {
            return;
        }

        currentPlayer = BoardData.PLAYER_X;
        updateTurnText();
    }

    private boolean finishGameIfNeeded(int row, int col, int player) {
        if (BoardData.hasWon(row, col, player)) {
            String winner = player == BoardData.PLAYER_X ? "Bạn" : "AI";
            showGameOver(winner + " thắng!");
            return true;
        }

        if (BoardData.isFull()) {
            showGameOver("Hòa");
            return true;
        }

        return false;
    }

    private void showGameOver(String result) {
        GameOver.getInstance().setResult(result);
        StateMachine.getInstance().setState(StateMachine.State.GAME_OVER);
        Window.getInstance().changeScreen();
    }

    private void drawStone(int row, int col, int player) {
        Color color = player == BoardData.PLAYER_X ? Color.BLACK : Color.WHITE;
        Circle stone = new Circle(
            gridLeft + (col + 0.5) * gridSpacing,
            gridTop + (row + 0.5) * gridSpacing,
            gridSpacing * 0.34,
            color
        );
        stone.setStroke(Color.DIMGRAY);
        stones.getChildren().add(stone);
    }

    private void updateTurnText() {
        String player = currentPlayer == BoardData.PLAYER_X ? "Bạn (Đen)" : "AI (Trắng)";
        statusText.setText("Lượt của " + player);
    }

    public void resetGame() {
        BoardData.resetBoard();
        drawBoard();
        currentPlayer = BoardData.PLAYER_X;
        stones.getChildren().clear();
        updateTurnText();
    }

    public static PlayMenu getInstance() {
        if (instance == null) {
            instance = new PlayMenu();
        }
        return instance;
    }
}