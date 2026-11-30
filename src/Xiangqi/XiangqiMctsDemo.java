package src.Xiangqi;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class XiangqiMctsDemo {

    // Mã quân cờ: Dương = Đỏ (Red), Âm = Đen (Black)
    // 1: Tướng, 2: Sĩ, 3: Tượng, 4: Mã, 5: Xe, 6: Pháo, 7: Tốt
    private static final int EMPTY = 0;
    private static final int GENERAL = 1;
    private static final int ADVISOR = 2;
    private static final int ELEPHANT = 3;
    private static final int HORSE = 4;
    private static final int CHARIOT = 5;
    private static final int CANNON = 6;
    private static final int SOLDIER = 7;

    private static final int ROWS = 10;
    private static final int COLS = 9;
    private static final int MAX_ROLLOUT_DEPTH = 10;

    public static final class Move {
        public final int fromR, fromC, toR, toC;

        public Move(int fromR, int fromC, int toR, int toC) {
            this.fromR = fromR;
            this.fromC = fromC;
            this.toR = toR;
            this.toC = toC;
        }

        @Override
        public String toString() {
            return "(" + fromR + "," + fromC + ")->(" + toR + "," + toC + ")";
        }
    }

    public static final class XiangqiState {
        private final int[][] board = new int[ROWS][COLS];

        public XiangqiState() {
            initStandardBoard();
        }

        public XiangqiState(XiangqiState src) {
            for (int r = 0; r < ROWS; r++) {
                System.arraycopy(src.board[r], 0, this.board[r], 0, COLS);
            }
        }

        private void initStandardBoard() {
            int[][] initial = {
                {-5, -4, -3, -2, -1, -2, -3, -4, -5},
                { 0,  0,  0,  0,  0,  0,  0,  0,  0},
                { 0, -6,  0,  0,  0,  0,  0, -6,  0},
                {-7,  0, -7,  0, -7,  0, -7,  0, -7},
                { 0,  0,  0,  0,  0,  0,  0,  0,  0},
                { 0,  0,  0,  0,  0,  0,  0,  0,  0},
                { 7,  0,  7,  0,  7,  0,  7,  0,  7},
                { 0,  6,  0,  0,  0,  0,  0,  6,  0},
                { 0,  0,  0,  0,  0,  0,  0,  0,  0},
                { 5,  4,  3,  2,  1,  2,  3,  4,  5}
            };
            for (int r = 0; r < ROWS; r++) {
                System.arraycopy(initial[r], 0, board[r], 0, COLS);
            }
        }

        public void applyMove(Move m) {
            board[m.toR][m.toC] = board[m.fromR][m.fromC];
            board[m.fromR][m.fromC] = EMPTY;
        }
        public int getPiece(int r, int c) {
            return board[r][c];
        }

        public List<Move> generateLegalMoves(int side) {
            List<Move> pseudo = generatePseudoMoves(side);
            List<Move> legal = new ArrayList<>();
            for (Move m : pseudo) {
                XiangqiState next = new XiangqiState(this);
                next.applyMove(m);
                if (!next.areGeneralsFacing() && !next.isGeneralInCheck(side)) {
                    legal.add(m);
                }
            }
            return legal;
        }

        private boolean areGeneralsFacing() {
            int redR = -1, redC = -1, blackR = -1, blackC = -1;
            for (int r = 0; r < ROWS; r++) {
                for (int c = 3; c <= 5; c++) {
                    if (board[r][c] == GENERAL) {
                        redR = r;
                        redC = c;
                    } else if (board[r][c] == -GENERAL) {
                        blackR = r;
                        blackC = c;
                    }
                }
            }
            if (redC == -1 || blackC == -1 || redC != blackC) {
                return false;
            }
            for (int r = blackR + 1; r < redR; r++) {
                if (board[r][redC] != EMPTY) {
                    return false;
                }
            }
            return true;
        }

        private boolean isGeneralInCheck(int side) {
            int targetGeneral = side * GENERAL;
            int gR = -1, gC = -1;
            for (int r = 0; r < ROWS; r++) {
                for (int c = 3; c <= 5; c++) {
                    if (board[r][c] == targetGeneral) {
                        gR = r;
                        gC = c;
                        break;
                    }
                }
            }
            if (gR == -1) return true;

            for (Move m : generatePseudoMoves(-side)) {
                if (m.toR == gR && m.toC == gC) {
                    return true;
                }
            }
            return false;
        }

        private List<Move> generatePseudoMoves(int side) {
            List<Move> moves = new ArrayList<>();
            for (int r = 0; r < ROWS; r++) {
                for (int c = 0; c < COLS; c++) {
                    int piece = board[r][c];
                    if (piece == EMPTY || Integer.signum(piece) != side) {
                        continue;
                    }
                    int type = Math.abs(piece);
                    switch (type) {
                        case GENERAL: addGeneralMoves(moves, r, c, side); break;
                        case ADVISOR: addAdvisorMoves(moves, r, c, side); break;
                        case ELEPHANT: addElephantMoves(moves, r, c, side); break;
                        case HORSE: addHorseMoves(moves, r, c, side); break;
                        case CHARIOT: addChariotMoves(moves, r, c, side); break;
                        case CANNON: addCannonMoves(moves, r, c, side); break;
                        case SOLDIER: addSoldierMoves(moves, r, c, side); break;
                    }
                }
            }
            return moves;
        }

        private void addGeneralMoves(List<Move> moves, int r, int c, int side) {
            int[][] dirs = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
            for (int[] d : dirs) {
                int nr = r + d[0], nc = c + d[1];
                if (inPalace(nr, nc, side) && !isFriendly(nr, nc, side)) {
                    moves.add(new Move(r, c, nr, nc));
                }
            }
        }

        private void addAdvisorMoves(List<Move> moves, int r, int c, int side) {
            int[][] dirs = {{1, 1}, {1, -1}, {-1, 1}, {-1, -1}};
            for (int[] d : dirs) {
                int nr = r + d[0], nc = c + d[1];
                if (inPalace(nr, nc, side) && !isFriendly(nr, nc, side)) {
                    moves.add(new Move(r, c, nr, nc));
                }
            }
        }

        private void addElephantMoves(List<Move> moves, int r, int c, int side) {
            int[][] dirs = {{2, 2}, {2, -2}, {-2, 2}, {-2, -2}};
            for (int[] d : dirs) {
                int nr = r + d[0], nc = c + d[1];
                int eyeR = r + d[0] / 2, eyeC = c + d[1] / 2;
                if (inside(nr, nc) && !crossedRiver(nr, side)
                        && board[eyeR][eyeC] == EMPTY && !isFriendly(nr, nc, side)) {
                    moves.add(new Move(r, c, nr, nc));
                }
            }
        }

        private void addHorseMoves(List<Move> moves, int r, int c, int side) {
            int[][] jumps = {
                {-2, -1, -1, 0}, {-2, 1, -1, 0},
                { 2, -1,  1, 0}, { 2, 1,  1, 0},
                {-1, -2,  0, -1}, {1, -2,  0, -1},
                {-1,  2,  0,  1}, {1,  2,  0,  1}
            };
            for (int[] j : jumps) {
                int nr = r + j[0], nc = c + j[1];
                int legR = r + j[2], legC = c + j[3];
                if (inside(nr, nc) && board[legR][legC] == EMPTY && !isFriendly(nr, nc, side)) {
                    moves.add(new Move(r, c, nr, nc));
                }
            }
        }

        private void addChariotMoves(List<Move> moves, int r, int c, int side) {
            int[][] dirs = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
            for (int[] d : dirs) {
                int nr = r + d[0], nc = c + d[1];
                while (inside(nr, nc)) {
                    if (board[nr][nc] == EMPTY) {
                        moves.add(new Move(r, c, nr, nc));
                    } else {
                        if (!isFriendly(nr, nc, side)) {
                            moves.add(new Move(r, c, nr, nc));
                        }
                        break;
                    }
                    nr += d[0];
                    nc += d[1];
                }
            }
        }

        private void addCannonMoves(List<Move> moves, int r, int c, int side) {
            int[][] dirs = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
            for (int[] d : dirs) {
                int nr = r + d[0], nc = c + d[1];
                boolean jumped = false;
                while (inside(nr, nc)) {
                    if (!jumped) {
                        if (board[nr][nc] == EMPTY) {
                            moves.add(new Move(r, c, nr, nc));
                        } else {
                            jumped = true;
                        }
                    } else if (board[nr][nc] != EMPTY) {
                        if (!isFriendly(nr, nc, side)) {
                            moves.add(new Move(r, c, nr, nc));
                        }
                        break;
                    }
                    nr += d[0];
                    nc += d[1];
                }
            }
        }

        private void addSoldierMoves(List<Move> moves, int r, int c, int side) {
            int forward = (side == 1) ? -1 : 1;
            int nr = r + forward;
            if (inside(nr, c) && !isFriendly(nr, c, side)) {
                moves.add(new Move(r, c, nr, c));
            }
            if (crossedRiver(r, side)) {
                for (int dc : new int[]{-1, 1}) {
                    int nc = c + dc;
                    if (inside(r, nc) && !isFriendly(r, nc, side)) {
                        moves.add(new Move(r, c, r, nc));
                    }
                }
            }
        }

        private boolean inside(int r, int c) {
            return r >= 0 && r < ROWS && c >= 0 && c < COLS;
        }

        private boolean inPalace(int r, int c, int side) {
            if (c < 3 || c > 5) return false;
            return (side == 1) ? (r >= 7 && r <= 9) : (r >= 0 && r <= 2);
        }

        private boolean crossedRiver(int r, int side) {
            return (side == 1) ? (r <= 4) : (r >= 5);
        }

        private boolean isFriendly(int r, int c, int side) {
            return Integer.signum(board[r][c]) == side;
        }

        // Hàm lượng giá thế cờ (Chất quân + vị trí qua sông)
        public double evaluateHeuristic(int rootSide) {
            int[] values = {0, 10000, 200, 200, 400, 900, 450, 100};
            double score = 0;
            for (int r = 0; r < ROWS; r++) {
                for (int c = 0; c < COLS; c++) {
                    int p = board[r][c];
                    if (p == EMPTY) continue;
                    int side = Integer.signum(p);
                    int type = Math.abs(p);
                    double val = values[type];
                    if (type == SOLDIER && crossedRiver(r, side)) {
                        val += 80; // Tốt qua sông tăng giá trị
                    }
                    if (type == HORSE || type == CANNON) {
                        val += (4 - Math.abs(c - 4)) * 8; // Ưu tiên kiểm soát trung lộ
                    }
                    score += (side == rootSide) ? val : -val;
                }
            }
            // Chuẩn hóa về [-1, 1] bằng hàm tanh (tương đương Sigmoid Value Network)
            return Math.tanh(score / 400.0);
        }

        public void printBoard() {
            String[] names = {" . ", " T ", " S ", " V ", " M ", " X ", " P ", " C "};
            for (int r = 0; r < ROWS; r++) {
                System.out.printf("%d |", r);
                for (int c = 0; c < COLS; c++) {
                    int p = board[r][c];
                    if (p == 0) System.out.print(" . ");
                    else if (p > 0) System.out.print(names[p]);
                    else System.out.print(names[-p].toLowerCase());
                }
                System.out.println();
                if (r == 4) System.out.println("  +--------- SÔNG ---------");
            }
        }
    }

    private static final class Node {
        final XiangqiState state;
        final Node parent;
        final Move move;
        final int playerToMove;
        final int rootSide;
        final List<Node> children = new ArrayList<>();
        final List<Move> untriedMoves;
        int visits;
        double reward;

        Node(XiangqiState state, Node parent, Move move, int playerToMove, int rootSide) {
            this.state = state;
            this.parent = parent;
            this.move = move;
            this.playerToMove = playerToMove;
            this.rootSide = rootSide;
            this.untriedMoves = state.generateLegalMoves(playerToMove);
        }

        Node selectChild(double c) {
            Node best = null;
            double bestUct = Double.NEGATIVE_INFINITY;
            for (Node child : children) {
                double exploit = child.reward / child.visits;
                if (playerToMove != rootSide) {
                    exploit = -exploit;
                }
                double explore = c * Math.sqrt(Math.log(Math.max(1, visits)) / child.visits);
                if (exploit + explore > bestUct) {
                    bestUct = exploit + explore;
                    best = child;
                }
            }
            return best;
        }
    }

    public static Move findBestMove(XiangqiState rootState, int side, int iterations, double c) {
        Random rng = new Random(2026);
        Node root = new Node(new XiangqiState(rootState), null, null, side, side);

        for (int i = 0; i < iterations; i++) {
            Node node = root;
            // 1. Selection
            while (node.untriedMoves.isEmpty() && !node.children.isEmpty()) {
                node = node.selectChild(c);
            }
            // 2. Expansion
            if (!node.untriedMoves.isEmpty()) {
                Move m = node.untriedMoves.remove(rng.nextInt(node.untriedMoves.size()));
                XiangqiState nextState = new XiangqiState(node.state);
                nextState.applyMove(m);
                Node child = new Node(nextState, node, m, -node.playerToMove, side);
                node.children.add(child);
                node = child;
            }
            // 3. Early Cutoff Simulation (Rollout có định hướng ăn quân trong 10 nước)
            XiangqiState simState = new XiangqiState(node.state);
            int simSide = node.playerToMove;
            double value = Double.NaN;
            for (int step = 0; step < MAX_ROLLOUT_DEPTH; step++) {
                List<Move> moves = simState.generateLegalMoves(simSide);
                if (moves.isEmpty()) {
                    value = (simSide == side) ? -1.0 : 1.0;
                    break;
                }
                Move chosen = moves.get(rng.nextInt(moves.size()));
                if (rng.nextDouble() < 0.7) {
                    for (Move m : moves) {
                        if (simState.board[m.toR][m.toC] != EMPTY) {
                            chosen = m;
                            break;
                        }
                    }
                }
                simState.applyMove(chosen);
                simSide = -simSide;
            }
            if (Double.isNaN(value)) {
                value = simState.evaluateHeuristic(side);
            }
            // 4. Backpropagation
            while (node != null) {
                node.visits++;
                node.reward += value;
                node = node.parent;
            }
        }

        // Chọn nước đi có số lần thăm N lớn nhất (Robust Child)
        Node bestChild = null;
        for (Node child : root.children) {
            if (bestChild == null || child.visits > bestChild.visits) {
                bestChild = child;
            }
        }
        if (bestChild != null) {
            System.out.printf(
                "  -> Chon nuoc %s | N = %d | W/N = %.3f%n",
                bestChild.move, bestChild.visits, bestChild.reward / bestChild.visits
            );
            return bestChild.move;
        }
        return null;
    }

    public static void main(String[] args) {
        XiangqiState game = new XiangqiState();
        int currentSide = 1; // 1 = Đỏ (chữ hoa), -1 = Đen (chữ thường)
        System.out.println("=== DEMO MO RONG CO TUONG BANG MCTS + UCT ===");
        game.printBoard();

        for (int turn = 1; turn <= 10; turn++) {
            System.out.println("\nLuot " + turn + " (" + (currentSide == 1 ? "DO" : "DEN") + "):");
            Move best = findBestMove(game, currentSide, 400, 1.0);
            if (best == null) {
                System.out.println("Het nuoc di! Ket thuc van dau.");
                break;
            }
            game.applyMove(best);
            game.printBoard();
            currentSide = -currentSide;
        }
    }
}