package uk.ac.bris.cs.scotlandyard.model;

import com.google.common.collect.ImmutableList;

import com.google.common.collect.ImmutableMap;
import com.google.common.collect.ImmutableSet;
import jakarta.annotation.Nonnull;

import org.checkerframework.checker.nullness.qual.NonNull;
import uk.ac.bris.cs.scotlandyard.model.Board.GameState;
import uk.ac.bris.cs.scotlandyard.model.ScotlandYard.Factory;

import javax.crypto.SecretKey;
import java.util.*;

// my import

/**
 * cw-model
 * Stage 1: Complete this class
 */
public final class MyGameStateFactory implements Factory<GameState> {

	private final class MyGameState implements GameState{
		private final GameSetup setup;
		private final Player mrX;
		private final ImmutableList<Player> detectives;
		private final ImmutableList<LogEntry> log;
		private ImmutableSet<Move> moves;
		private final ImmutableSet<Piece> winner;
		private final ImmutableSet<Piece> remaining;

		private static Player findDetectiveByPiece(ImmutableList<Player> detectives, Piece piece) {
			for (Player detective : detectives) {
				if (detective.piece() == piece) {
					return detective;
				}
			}
			throw new IllegalArgumentException("No detective for piece: " + piece);
		}
		private MyGameState(
				final GameSetup setup,
				final ImmutableSet<Piece> remaining,
				final ImmutableList<LogEntry> log,
				final Player mrX,
				final ImmutableList<Player> detectives) {
			//test mrx is null
			if (mrX == null)
			{
				throw new NullPointerException("mrX is NULL");
			}
			//test detectives is null
			if (detectives == null)
			{
				throw new NullPointerException("detectives is null");
			}
			//test any detectives is null
			for (Player i: detectives)
			{
				if (i == null)
					throw new NullPointerException("one of the detectives is null");
			}
			//test no mrx
			if (mrX.isMrX() == false)
				throw new IllegalArgumentException("no mrx");
			//test more than 1 mrx
			for (Player i: detectives)
			{
				if (i.isMrX() == true)
					throw new IllegalArgumentException("more than 1 mrx");
			}
			//test duplicate detectives
			Set<Piece> seenPieces = new HashSet<>();
			for(Player i : detectives)
			{
				if (seenPieces.add(i.piece()) == false)
					throw new IllegalArgumentException("same color detectives");

			}
			//test loacation similar
			Set<Integer> seenlocation = new HashSet<>();
			for (Player i : detectives)
			{
				if (seenlocation.add(i.location()) == false)
					throw new IllegalArgumentException("same location detectives");
			}
			//test detectives have secretticks or x2
			for (Player i : detectives)
			{
				if (i.tickets().get(ScotlandYard.Ticket.SECRET) != 0 || i.tickets().get(ScotlandYard.Ticket.DOUBLE) != 0)
					throw new IllegalArgumentException("detective has secret tickets or double");
			}
			//test empty moves
			if (setup.moves.isEmpty() == true)
				throw new IllegalArgumentException("empty moves");
			//test empty graphs
			if(setup.graph.nodes().isEmpty() == true)
				throw new IllegalArgumentException("empty graph");

			this.setup = setup;
			this.remaining = remaining;
			this.log = log;
			this.mrX = mrX;
			this.detectives = detectives;

			Set<Move> allmoves = new HashSet<>();
			//allmoves.addAll(makeSingleMoves(setup,detectives,mrX,mrX.location()));
			for (Piece i : remaining){
				if (i.isMrX())
				{
					allmoves.addAll(makeSingleMoves(setup,detectives,mrX,mrX.location()));
					allmoves.addAll(makeDoubleMoves(setup, detectives, mrX, mrX.location(), this.log));
				}
				else {
					Player detective = findDetectiveByPiece(detectives, i);
					allmoves.addAll(makeSingleMoves(setup, detectives, detective, detective.location()));
				}
			}
			ImmutableSet<Move> computedMoves = ImmutableSet.copyOf(allmoves);

			this.winner = computeWinner(computedMoves);

			if (!winner.isEmpty())
				this.moves = ImmutableSet.of();
			else
				this.moves = computedMoves;



		}


		@Override
		public @NonNull GameState advance(Move move) {
			if (move == null) throw new NullPointerException("move is null");
			if (!moves.contains(move)) throw new IllegalArgumentException("Illegal move");

			return move.accept(new Move.FunctionalVisitor<>(
					singleMove -> advanceSingleMove(singleMove),
					doubleMove -> advanceDoubleMove(doubleMove)));
		}
		private boolean anyDetectiveIn(Set<Piece> pieces) {
			for (Piece piece : pieces) {
				Player detective = findDetectiveByPiece(detectives, piece);
				if (!makeSingleMoves(setup, detectives, detective, detective.location()).isEmpty()) {
					return true;
				}
			}
			return false;
		}
		private ImmutableSet<Piece> allDetectivePieces() {
			Set<Piece> pieces = new HashSet<>();
			for (Player detective : detectives) {
				pieces.add(detective.piece());
			}
			return ImmutableSet.copyOf(pieces);
		}

		private boolean allDetectivesStuckForever() {
			for (Player detective : detectives) {
				if (!makeSingleMoves(setup, detectives, detective, detective.location()).isEmpty()) {
					return false;
				}
			}
			return true;
		}

		private GameState advanceSingleMove(Move.SingleMove move) {
			if (move.commencedBy().isMrX()) {

				Map<ScotlandYard.Ticket, Integer> newTickets = new HashMap<>(mrX.tickets());
				newTickets.put(move.ticket, newTickets.get(move.ticket) - 1);

				Player newMrX = new Player(
						mrX.piece(),
						ImmutableMap.copyOf(newTickets),
						move.destination
				);

				List<LogEntry> tempLog = new ArrayList<>(log);
				boolean reveal = setup.moves.get(log.size());
				if (reveal) {
					tempLog.add(LogEntry.reveal(move.ticket, move.destination));
				} else {
					tempLog.add(LogEntry.hidden(move.ticket));
				}
				ImmutableList<LogEntry> newLog = ImmutableList.copyOf(tempLog);

				Set<Piece> nextRemaining = new HashSet<>();
				for (Player detective : detectives) {
					nextRemaining.add(detective.piece());
				}

				return new MyGameState(
						setup,
						ImmutableSet.copyOf(nextRemaining),
						newLog,
						newMrX,
						detectives
				);
			}
			else{
				Player oldDetective = findDetectiveByPiece(detectives, move.commencedBy());

				Map<ScotlandYard.Ticket, Integer> detectiveTickets = new HashMap<>(oldDetective.tickets());
				detectiveTickets.put(move.ticket, detectiveTickets.get(move.ticket) - 1);

				Player newDetective = new Player(
						oldDetective.piece(),
						ImmutableMap.copyOf(detectiveTickets),
						move.destination
				);

				Map<ScotlandYard.Ticket, Integer> mrXTickets = new HashMap<>(mrX.tickets());
				mrXTickets.put(move.ticket, mrXTickets.get(move.ticket) + 1);

				Player newMrX = new Player(
						mrX.piece(),
						ImmutableMap.copyOf(mrXTickets),
						mrX.location()
				);

				List<Player> newDetectivesList = new ArrayList<>();
				for (Player detective : detectives) {
					if (detective.piece() == move.commencedBy()) {
						newDetectivesList.add(newDetective);
					} else {
						newDetectivesList.add(detective);
					}
				}
				ImmutableList<Player> newDetectives = ImmutableList.copyOf(newDetectivesList);

				Set<Piece> nextRemaining = new HashSet<>(remaining);
				nextRemaining.remove(move.commencedBy());

				if (nextRemaining.isEmpty() || !anyDetectiveIn(nextRemaining)) {
					nextRemaining.clear();
					nextRemaining.add(Piece.MrX.MRX);
				}

				return new MyGameState(
						setup,
						ImmutableSet.copyOf(nextRemaining),
						log,
						newMrX,
						newDetectives
				);
			}
			//return null;
		}

		private GameState advanceDoubleMove(Move.DoubleMove move) {
			Map<ScotlandYard.Ticket, Integer> newTickets = new HashMap<>(mrX.tickets());

			newTickets.put(move.ticket1, newTickets.get(move.ticket1) - 1);
			newTickets.put(move.ticket2, newTickets.get(move.ticket2) - 1);
			newTickets.put(ScotlandYard.Ticket.DOUBLE,
					newTickets.get(ScotlandYard.Ticket.DOUBLE) - 1);

			Player newMrX = new Player(
					mrX.piece(),
					ImmutableMap.copyOf(newTickets),
					move.destination2
			);

			List<LogEntry> tempLog = new ArrayList<>(log);

			boolean reveal1 = setup.moves.get(log.size());
			if (reveal1) {
				tempLog.add(LogEntry.reveal(move.ticket1, move.destination1));
			} else {
				tempLog.add(LogEntry.hidden(move.ticket1));
			}

			boolean reveal2 = setup.moves.get(log.size() + 1);
			if (reveal2) {
				tempLog.add(LogEntry.reveal(move.ticket2, move.destination2));
			} else {
				tempLog.add(LogEntry.hidden(move.ticket2));
			}

			ImmutableList<LogEntry> newLog = ImmutableList.copyOf(tempLog);

			Set<Piece> nextRemaining = new HashSet<>();
			for (Player detective : detectives) {
				nextRemaining.add(detective.piece());
			}

			return new MyGameState(
					setup,
					ImmutableSet.copyOf(nextRemaining),
					newLog,
					newMrX,
					detectives
			);
		}

		private boolean detectivesHaveNoMoves() {
			for (Player detective : detectives) {
				if (!makeSingleMoves(setup, detectives, detective, detective.location()).isEmpty()) {
					return false;
				}
			}
			return true;
		}

		private ImmutableSet<Piece> computeWinner(ImmutableSet<Move> computedMoves) {

			// 1. 侦探抓到 MrX
			for (Player detective : detectives) {
				if (detective.location() == mrX.location()) {
					return allDetectivePieces();
				}
			}

			// 2. 轮到 MrX，但 MrX 无路可走 -> 侦探赢
			if (remaining.contains(Piece.MrX.MRX) && computedMoves.isEmpty()
					&& log.size() < setup.moves.size()) {
				return allDetectivePieces();
			}

			// 3. MrX 日志已满，并且侦探最后一轮也已经结束 -> MrX 赢
			if (log.size() == setup.moves.size() && remaining.contains(Piece.MrX.MRX)) {
				return ImmutableSet.of(Piece.MrX.MRX);
			}

			// 4. 全体侦探彻底再也不能动 -> MrX 赢
			if (allDetectivesStuckForever()) {
				return ImmutableSet.of(Piece.MrX.MRX);
			}

			// 5. 当前是侦探回合，但当前侦探阵营一个都动不了 -> MrX 赢
			if (!remaining.contains(Piece.MrX.MRX) && computedMoves.isEmpty()) {
				return ImmutableSet.of(Piece.MrX.MRX);
			}

			return ImmutableSet.of();
		}
		@Override
		public @NonNull GameSetup getSetup() {
			return this.setup;
		}

		@Override
		public @NonNull ImmutableList<LogEntry> getMrXTravelLog() {
			return this.log;
		}

		@Override
		public @NonNull ImmutableSet<Move> getAvailableMoves() {
			return this.moves;
		}

		@Override
		public ImmutableSet<Piece> getPlayers()
		{

			ImmutableSet.Builder<Piece> players = ImmutableSet.builder();

			players.add(mrX.piece());

			for (Player detective : detectives) {
				players.add(detective.piece());
			}

			return players.build();
		}

		@Override
		public @NonNull ImmutableSet<Piece> getWinner() {
			return this.winner;
		}

		@Override
		public @NonNull Optional<Integer> getDetectiveLocation(Piece.Detective detective)
		{
			for (Player i : detectives)
			{
				if (i.piece() == detective)
					return Optional.of(i.location());
			}
			return Optional.empty();
		}

		@Override
		public Optional<TicketBoard> getPlayerTickets(Piece piece)
		{

			if (piece == mrX.piece()) {
				return Optional.of(ticket -> mrX.tickets().get(ticket));
			}


			for (Player detective : detectives) {
				if (detective.piece() == piece) {
					return Optional.of(ticket -> detective.tickets().get(ticket));
				}
			}

			return Optional.empty();
		}
	}

	private static boolean occupiedByDetectives(ImmutableList<Player> detectives, int location)
	{
		for (Player detective : detectives)
		{
			if (detective.location() == location)
			{
				return true;
			}
		}
		return false;
	}

	private static Set<Move.SingleMove> makeSingleMoves(
			GameSetup setup,
			List<Player> detectives,
			Player player,
			int source) {

		Set<Move.SingleMove> moves = new HashSet<>();

		for (int destination : setup.graph.adjacentNodes(source)) {

			// 如果目标位置被侦探占据，就不能走进去
			if (occupiedByDetectives((ImmutableList<Player>) detectives, destination)) {
				continue;
			}

			for (ScotlandYard.Transport transport : setup.graph.edgeValueOrDefault(source, destination, ImmutableSet.of())) {

				ScotlandYard.Ticket ticket = transport.requiredTicket();

				// 如果玩家有这张票，就可以加入对应的单步
				if (player.has(ticket)) {
					moves.add(new Move.SingleMove(player.piece(), source, ticket, destination));
				}

				// 如果是 MrX，并且这条边不是 FERRY，
				// 那么他还可以额外用 SECRET 票走这条边
				if (player.isMrX() && transport != ScotlandYard.Transport.FERRY && player.has(ScotlandYard.Ticket.SECRET)) {
					moves.add(new Move.SingleMove(player.piece(), source, ScotlandYard.Ticket.SECRET, destination));
				}
			}
		}

		return moves;
	}

	private static ImmutableSet<Move.DoubleMove> makeDoubleMoves(
			GameSetup setup,
			List<Player> detectives,
			Player mrX,
			int source,
			ImmutableList<LogEntry> log) {

		Set<Move.DoubleMove> doubleMoves = new HashSet<>();

		if (!mrX.has(ScotlandYard.Ticket.DOUBLE)) return ImmutableSet.of();
		if (log.size() + 2 > setup.moves.size()) return ImmutableSet.of();

		ImmutableSet<Move.SingleMove> firstMoves =
				ImmutableSet.copyOf(makeSingleMoves(setup, detectives, mrX, source));

		for (Move.SingleMove firstMove : firstMoves) {
			Map<ScotlandYard.Ticket, Integer> second_t = new HashMap<>(mrX.tickets());

			second_t.put(firstMove.ticket, second_t.get(firstMove.ticket) - 1);

			Player tempMrX = new Player(
					mrX.piece(),
					ImmutableMap.copyOf(second_t),
					firstMove.destination
			);

			ImmutableSet<Move.SingleMove> secondMoves =
					ImmutableSet.copyOf(makeSingleMoves(setup, detectives, tempMrX, firstMove.destination));

			for (Move.SingleMove secondMove : secondMoves) {
				doubleMoves.add(new Move.DoubleMove(
						mrX.piece(),
						source,
						firstMove.ticket,
						firstMove.destination,
						secondMove.ticket,
						secondMove.destination
				));
			}
		}

		return ImmutableSet.copyOf(doubleMoves);
	}
	@Nonnull @Override public GameState build(
			GameSetup setup,
			Player mrX,
			ImmutableList<Player> detectives) {
		// TODO
		// throw new RuntimeException("Implement me!");


		return new MyGameState(setup, ImmutableSet.of(Piece.MrX.MRX), ImmutableList.of(), mrX, detectives);
	}

}
