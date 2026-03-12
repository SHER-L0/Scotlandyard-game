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
		private final ImmutableSet<Move> moves;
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
			this.winner = ImmutableSet.of();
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
			this.moves = ImmutableSet.copyOf(allmoves);




		}


		@Override
		public @NonNull GameState advance(Move move) {
			if (move == null) throw new NullPointerException("move is null");
			if (!moves.contains(move)) throw new IllegalArgumentException("Illegal move");

			return null;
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
