private static void run3x3Verification(
            int games,
            long seed,
            Path outputDirectory) throws IOException {
        BoardData.configure(3, 3);
        int verifyIterations = 1500;
        StringBuilder csv = new StringBuilder(
            "opponent,iterations,games,wins,draws,losses,loss_rate\n"
        );

        String[] opponents = {"Random", "Minimax_Optimal"};
        for (String oppType : opponents) {
            Result res = new Result();
            java.util.Random rng = new java.util.Random(seed);
            MinimaxAlphaBeta minimax = new MinimaxAlphaBeta();

            for (int game = 0; game < games; game++) {
                BoardData.resetBoard();
                int mctsPlayer = (game % 2 == 0) ? BoardData.PLAYER_X : BoardData.PLAYER_O;
                int current = BoardData.PLAYER_X;
                MctsUct mcts = new MctsUct(seed + game);

                while (true) {
                    int r = -1, c = -1;
                    if (current == mctsPlayer) {
                        MctsUct.Move m = mcts.findBestMove(
                            mctsPlayer, verifyIterations, Math.sqrt(2.0), false
                        );
                        r = m.row;
                        c = m.col;
                    } else if ("Random".equals(oppType)) {
                        List<MctsUct.Move> empty = new ArrayList<>();
                        for (int i = 0; i < 3; i++) {
                            for (int j = 0; j < 3; j++) {
                                if (BoardData.getCell(i, j) == BoardData.EMPTY) {
                                    empty.add(new MctsUct.Move(i, j));
                                }
                            }
                        }
                        MctsUct.Move m = empty.get(rng.nextInt(empty.size()));
                        r = m.row;
                        c = m.col;
                    } else {
                        MinimaxAlphaBeta.Move m = minimax.findBestMove(current, 9);
                        r = m.row;
                        c = m.col;
                    }

                    BoardData.placeStone(r, c, current);
                    if (BoardData.hasWon(r, c, current)) {
                        if (current == mctsPlayer) res.wins++;
                        else res.losses++;
                        break;
                    }
                    if (BoardData.isFull()) {
                        res.draws++;
                        break;
                    }
                    current = otherPlayer(current);
                }
            }

            double lossRate = 100.0 * res.losses / games;
            csv.append(oppType).append(',')
               .append(verifyIterations).append(',')
               .append(games).append(',')
               .append(res.wins).append(',')
               .append(res.draws).append(',')
               .append(res.losses).append(',')
               .append(lossRate).append('\n');

            System.out.printf(
                "[3x3 Verification vs %s] W=%d D=%d L=%d (Loss rate = %.1f%%)%n",
                oppType, res.wins, res.draws, res.losses, lossRate
            );
        }

        Files.write(
            outputDirectory.resolve("tic_tac_toe_3x3_verification.csv"),
            csv.toString().getBytes(StandardCharsets.UTF_8)
        );
        BoardData.configure(15, 5);
    }