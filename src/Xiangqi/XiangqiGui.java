package src.Xiangqi;

import java.util.ArrayList;
import java.util.List;

import javafx.animation.PauseTransition;
import javafx.application.Application;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Group;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Line;
import javafx.scene.shape.Rectangle;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.Text;
import javafx.stage.Stage;
import javafx.util.Duration;

import src.Xiangqi.XiangqiMctsDemo.Move;
import src.Xiangqi.XiangqiMctsDemo.XiangqiState;

public class XiangqiGui extends Application {

    private static final int ROWS = 10;
    private static final int COLS = 9;
    private static final double CELL_SIZE = 56;
    private static final double BOARD_PAD = 42;
    private static final double PIECE_RADIUS = 23;

    private XiangqiState state = new XiangqiState();
    private int currentSide = 1; // 1 = Đỏ (dưới), -1 = Đen (trên)
    private boolean aiVsAiMode = false;
    private int mctsIterations = 400;
    private boolean gameOver = false;
    private int matchId = 0;

    private int selectedR = -1;
    private int selectedC = -1;
    private List<Move> legalMovesFromSelected = new ArrayList<>();
    private Move lastMove = null;

    private final Pane boardPane = new Pane();
    private final Group dynamicLayer = new Group();
    private final Label statusLabel = new Label();
    private final Label detailLabel = new Label();
    private final Button modeBtn = new Button();
    private final Button iterBtn = new Button();

    @Override
    public void start(Stage stage) {
        BorderPane root = new BorderPane();
        root.setStyle("-fx-background-color: #1e272e;");
        root.setPadding(new Insets(16));

        setupBoardCanvas();
        boardPane.getChildren().add(dynamicLayer);
        boardPane.setOnMouseClicked(this::handleBoardClick);

        VBox rightPanel = buildControlPanel();

        root.setCenter(boardPane);
        root.setRight(rightPanel);
        BorderPane.setMargin(rightPanel, new Insets(0, 0, 0, 18));

        resetGame();

        Scene scene = new Scene(root, 860, 640);
        stage.setTitle("Mở rộng Cờ Tướng - MCTS + UCT");
        stage.setResizable(false);
        stage.setScene(scene);
        stage.show();
    }

    private void setupBoardCanvas() {
        double gridW = (COLS - 1) * CELL_SIZE;
        double gridH = (ROWS - 1) * CELL_SIZE;
        double totalW = gridW + 2 * BOARD_PAD;
        double totalH = gridH + 2 * BOARD_PAD;

        boardPane.setPrefSize(totalW, totalH);
        boardPane.setMaxSize(totalW, totalH);

        Rectangle outerBg = new Rectangle(0, 0, totalW, totalH);
        outerBg.setFill(Color.web("#deb887"));
        outerBg.setStroke(Color.web("#8b5a2b"));
        outerBg.setStrokeWidth(3);
        outerBg.setArcWidth(12);
        outerBg.setArcHeight(12);
        boardPane.getChildren().add(outerBg);

        // 10 đường ngang
        for (int r = 0; r < ROWS; r++) {
            double y = BOARD_PAD + r * CELL_SIZE;
            Line line = new Line(BOARD_PAD, y, BOARD_PAD + gridW, y);
            line.setStroke(Color.web("#3b2613"));
            line.setStrokeWidth(r == 0 || r == ROWS - 1 ? 2.0 : 1.2);
            boardPane.getChildren().add(line);
        }

        // 9 đường dọc (ngắt quãng ở Sông giữa hàng 4 và 5 trừ 2 biên)
        for (int c = 0; c < COLS; c++) {
            double x = BOARD_PAD + c * CELL_SIZE;
            if (c == 0 || c == COLS - 1) {
                Line fullLine = new Line(x, BOARD_PAD, x, BOARD_PAD + gridH);
                fullLine.setStroke(Color.web("#3b2613"));
                fullLine.setStrokeWidth(2.0);
                boardPane.getChildren().add(fullLine);
            } else {
                Line topHalf = new Line(x, BOARD_PAD, x, BOARD_PAD + 4 * CELL_SIZE);
                Line bottomHalf = new Line(x, BOARD_PAD + 5 * CELL_SIZE, x, BOARD_PAD + gridH);
                topHalf.setStroke(Color.web("#3b2613"));
                bottomHalf.setStroke(Color.web("#3b2613"));
                boardPane.getChildren().addAll(topHalf, bottomHalf);
            }
        }

        // Đường chéo Cung Tướng trên (Đen) và dưới (Đỏ)
        drawPalaceCross(0, 3);
        drawPalaceCross(7, 3);

        // Chữ Sở Hà - Hán Giới ở giữa sông
        Text riverLeft = new Text(BOARD_PAD + 1.3 * CELL_SIZE, BOARD_PAD + 4.62 * CELL_SIZE, "楚 河");
        Text riverRight = new Text(BOARD_PAD + 5.3 * CELL_SIZE, BOARD_PAD + 4.62 * CELL_SIZE, "漢 界");
        Font riverFont = Font.font("Serif", FontWeight.BOLD, 22);
        riverLeft.setFont(riverFont);
        riverRight.setFont(riverFont);
        riverLeft.setFill(Color.web("#5c3a1d"));
        riverRight.setFill(Color.web("#5c3a1d"));
        boardPane.getChildren().addAll(riverLeft, riverRight);
    }

    private void drawPalaceCross(int startRow, int startCol) {
        double x1 = BOARD_PAD + startCol * CELL_SIZE;
        double y1 = BOARD_PAD + startRow * CELL_SIZE;
        double x2 = BOARD_PAD + (startCol + 2) * CELL_SIZE;
        double y2 = BOARD_PAD + (startRow + 2) * CELL_SIZE;

        Line d1 = new Line(x1, y1, x2, y2);
        Line d2 = new Line(x2, y1, x1, y2);
        d1.setStroke(Color.web("#3b2613"));
        d2.setStroke(Color.web("#3b2613"));
        boardPane.getChildren().addAll(d1, d2);
    }

    private VBox buildControlPanel() {
        VBox panel = new VBox(14);
        panel.setPrefWidth(270);
        panel.setPadding(new Insets(16));
        panel.setStyle("-fx-background-color: #2f3640; -fx-background-radius: 10;");
        panel.setAlignment(Pos.TOP_LEFT);

        Label title = new Label("CỜ TƯỚNG MCTS-UCT");
        title.setTextFill(Color.web("#fbc531"));
        title.setFont(Font.font("SansSerif", FontWeight.BOLD, 18));

        statusLabel.setTextFill(Color.WHITE);
        statusLabel.setFont(Font.font("SansSerif", FontWeight.BOLD, 15));
        statusLabel.setWrapText(true);

        detailLabel.setTextFill(Color.LIGHTGRAY);
        detailLabel.setFont(Font.font("SansSerif", 13));
        detailLabel.setWrapText(true);

        String btnCss = "-fx-font-size: 13px; -fx-font-weight: bold; -fx-padding: 8 12; -fx-cursor: hand; -fx-max-width: Infinity;";
        modeBtn.setStyle(btnCss);
        iterBtn.setStyle(btnCss);
        Button resetBtn = new Button("Ván mới");
        resetBtn.setStyle(btnCss);

        modeBtn.setOnAction(e -> {
            aiVsAiMode = !aiVsAiMode;
            updateButtonTexts();
            resetGame();
        });

        iterBtn.setOnAction(e -> {
            mctsIterations = (mctsIterations == 400) ? 800 : 400;
            updateButtonTexts();
        });

        resetBtn.setOnAction(e -> resetGame());
        updateButtonTexts();

        Label legendTitle = new Label("Ký hiệu quân cờ:");
        legendTitle.setTextFill(Color.web("#fbc531"));
        legendTitle.setFont(Font.font("SansSerif", FontWeight.BOLD, 14));

        Label legendBody = new Label(
            "• 帥 / 將 : Tướng (General)\n" +
            "• 仕 / 士 : Sĩ (Advisor)\n" +
            "• 相 / 象 : Tượng (Elephant)\n" +
            "• 傌 / 馬 : Mã (Horse)\n" +
            "• 車 / 車 : Xe (Chariot)\n" +
            "• 炮 / 砲 : Pháo (Cannon)\n" +
            "• 兵 / 卒 : Tốt (Soldier)\n\n" +
            "Cắt ngắn rollout: 10 nước\n" +
            "Lượng giá: Chất quân + tanh()"
        );
        legendBody.setTextFill(Color.web("#dcdde1"));
        legendBody.setFont(Font.font("SansSerif", 12.5));

        panel.getChildren().addAll(
            title, statusLabel, detailLabel,
            modeBtn, iterBtn, resetBtn,
            legendTitle, legendBody
        );
        return panel;
    }

    private void updateButtonTexts() {
        modeBtn.setText(aiVsAiMode ? "Chế độ: AI vs AI (Tự đấu)" : "Chế độ: Người (Đỏ) vs AI");
        iterBtn.setText("MCTS Iterations: " + mctsIterations);
    }

    private void handleBoardClick(MouseEvent event) {
        if (gameOver || aiVsAiMode || currentSide != 1) {
            return;
        }

        int c = (int) Math.round((event.getX() - BOARD_PAD) / CELL_SIZE);
        int r = (int) Math.round((event.getY() - BOARD_PAD) / CELL_SIZE);
        if (r < 0 || r >= ROWS || c < 0 || c >= COLS) {
            return;
        }

        double centerX = BOARD_PAD + c * CELL_SIZE;
        double centerY = BOARD_PAD + r * CELL_SIZE;
        if (Math.hypot(event.getX() - centerX, event.getY() - centerY) > PIECE_RADIUS + 4) {
            return;
        }

        // Kiểm tra nếu người chơi bấm vào ô đích hợp lệ của quân đang chọn
        for (Move m : legalMovesFromSelected) {
            if (m.toR == r && m.toC == c) {
                executeMove(m);
                return;
            }
        }

        // Nếu bấm vào quân Đỏ của mình -> chọn quân đó và hiện gợi ý nước đi
        int piece = state.getPiece(r, c);
        if (piece > 0) {
            selectedR = r;
            selectedC = c;
            legalMovesFromSelected.clear();
            for (Move m : state.generateLegalMoves(1)) {
                if (m.fromR == r && m.fromC == c) {
                    legalMovesFromSelected.add(m);
                }
            }
            detailLabel.setText("Đã chọn quân tại (" + r + "," + c + ") - " + legalMovesFromSelected.size() + " nước hợp lệ.");
        } else {
            clearSelection();
        }
        redrawBoard();
    }

    private void executeMove(Move move) {
        state.applyMove(move);
        lastMove = move;
        clearSelection();
        currentSide = -currentSide;
        redrawBoard();

        if (checkGameOver()) {
            return;
        }

        updateStatus();
        if (aiVsAiMode || currentSide == -1) {
            scheduleAiMove(matchId);
        }
    }

    private void scheduleAiMove(int expectedMatchId) {
        PauseTransition pause = new PauseTransition(Duration.millis(250));
        pause.setOnFinished(e -> {
            if (expectedMatchId != matchId || gameOver) {
                return;
            }
            Move aiMove = XiangqiMctsDemo.findBestMove(state, currentSide, mctsIterations, 1.0);
            if (aiMove == null) {
                checkGameOver();
                return;
            }
            detailLabel.setText("AI (" + (currentSide == 1 ? "Đỏ" : "Đen") + ") đi: " + aiMove);
            executeMove(aiMove);
        });
        pause.play();
    }

    private boolean checkGameOver() {
        List<Move> nextMoves = state.generateLegalMoves(currentSide);
        if (nextMoves.isEmpty()) {
            gameOver = true;
            String winner = (currentSide == 1) ? "ĐEN (AI)" : "ĐỎ (Bạn / AI)";
            statusLabel.setText("KẾT THÚC: " + winner + " THẮNG!");
            detailLabel.setText("Đối phương bị chiếu bí hoặc không còn nước đi hợp lệ.");
            return true;
        }
        return false;
    }

    private void clearSelection() {
        selectedR = -1;
        selectedC = -1;
        legalMovesFromSelected.clear();
    }

    private void updateStatus() {
        if (aiVsAiMode) {
            statusLabel.setText("Lượt AI " + (currentSide == 1 ? "ĐỎ" : "ĐEN") + " đang tính...");
        } else {
            statusLabel.setText(currentSide == 1 ? "Lượt của BẠN (Quân Đỏ)" : "Lượt AI ĐEN đang tính...");
        }
    }

    private void redrawBoard() {
        dynamicLayer.getChildren().clear();

        // Đánh dấu nước đi vừa thực hiện
        if (lastMove != null) {
            drawSquareMarker(lastMove.fromR, lastMove.fromC, Color.web("#00a8ff", 0.35));
            drawSquareMarker(lastMove.toR, lastMove.toC, Color.web("#00a8ff", 0.55));
        }

        // Đánh dấu quân đang chọn
        if (selectedR != -1 && selectedC != -1) {
            drawSquareMarker(selectedR, selectedC, Color.web("#fbc531", 0.65));
        }

        // Vẽ toàn bộ quân cờ hiện có
        for (int r = 0; r < ROWS; r++) {
            for (int c = 0; c < COLS; c++) {
                int piece = state.getPiece(r, c);
                if (piece != 0) {
                    drawPiece(r, c, piece);
                }
            }
        }

        // Vẽ chấm xanh gợi ý các nước đi hợp lệ
        for (Move m : legalMovesFromSelected) {
            double cx = BOARD_PAD + m.toC * CELL_SIZE;
            double cy = BOARD_PAD + m.toR * CELL_SIZE;
            Circle dot = new Circle(cx, cy, 7, Color.web("#2ecc71", 0.85));
            dot.setStroke(Color.WHITE);
            dynamicLayer.getChildren().add(dot);
        }
    }

    private void drawSquareMarker(int r, int c, Color color) {
        double cx = BOARD_PAD + c * CELL_SIZE;
        double cy = BOARD_PAD + r * CELL_SIZE;
        Rectangle rect = new Rectangle(
            cx - PIECE_RADIUS - 2,
            cy - PIECE_RADIUS - 2,
            (PIECE_RADIUS + 2) * 2,
            (PIECE_RADIUS + 2) * 2
        );
        rect.setFill(Color.TRANSPARENT);
        rect.setStroke(color);
        rect.setStrokeWidth(3);
        rect.setArcWidth(8);
        rect.setArcHeight(8);
        dynamicLayer.getChildren().add(rect);
    }

    private void drawPiece(int r, int c, int piece) {
        double cx = BOARD_PAD + c * CELL_SIZE;
        double cy = BOARD_PAD + r * CELL_SIZE;
        boolean isRed = piece > 0;

        Circle disc = new Circle(cx, cy, PIECE_RADIUS);
        disc.setFill(Color.web("#fdf5e6"));
        disc.setStroke(isRed ? Color.web("#c23616") : Color.web("#2f3640"));
        disc.setStrokeWidth(2.6);

        Circle innerRing = new Circle(cx, cy, PIECE_RADIUS - 3.5);
        innerRing.setFill(Color.TRANSPARENT);
        innerRing.setStroke(isRed ? Color.web("#c23616", 0.5) : Color.web("#2f3640", 0.5));
        innerRing.setStrokeWidth(1.0);

        Text label = new Text(getPieceCharacter(piece));
        label.setFont(Font.font("Serif", FontWeight.BOLD, 22));
        label.setFill(isRed ? Color.web("#c23616") : Color.web("#1e272e"));
        label.setX(cx - 11);
        label.setY(cy + 8);

        dynamicLayer.getChildren().addAll(disc, innerRing, label);
    }

    private String getPieceCharacter(int piece) {
        switch (piece) {
            case 1:  return "帥";
            case 2:  return "仕";
            case 3:  return "相";
            case 4:  return "傌";
            case 5:  return "車";
            case 6:  return "炮";
            case 7:  return "兵";
            case -1: return "將";
            case -2: return "士";
            case -3: return "象";
            case -4: return "馬";
            case -5: return "車";
            case -6: return "砲";
            case -7: return "卒";
            default: return "";
        }
    }

    public void resetGame() {
        matchId++;
        state = new XiangqiState();
        currentSide = 1;
        gameOver = false;
        lastMove = null;
        clearSelection();
        detailLabel.setText("Bấm vào quân Đỏ để xem các nước đi hợp lệ.");
        updateStatus();
        redrawBoard();

        if (aiVsAiMode) {
            scheduleAiMove(matchId);
        }
    }

    public static void main(String[] args) {
        launch(args);
    }
}