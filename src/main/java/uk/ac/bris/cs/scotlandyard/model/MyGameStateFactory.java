package uk.ac.bris.cs.scotlandyard.model;

import com.google.common.collect.ImmutableList;

import com.google.common.collect.ImmutableSet;
import jakarta.annotation.Nonnull;

import org.checkerframework.checker.nullness.qual.NonNull;
import uk.ac.bris.cs.scotlandyard.model.Board.GameState;
import uk.ac.bris.cs.scotlandyard.model.ScotlandYard.Factory;

import javax.crypto.SecretKey;
import java.util.Optional;

// my import
import java.util.Set;
import java.util.HashSet;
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

		private MyGameState(
				final GameSetup setup,
				final ImmutableSet<Piece> remaining,
				final ImmutableList<LogEntry> log,
				final Player mrX,
				final ImmutableList<Player> detectives) {

			this.setup = setup;
			this.remaining = remaining;
			this.log = log;
			this.mrX = mrX;
			this.detectives = detectives;
			this.moves = ImmutableSet.of();
			this.winner = ImmutableSet.of();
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
			//
		}

		@Override
		public @NonNull GameState advance(Move move) {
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
		public ImmutableSet<Piece> getPlayers() {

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
		public @NonNull Optional<Integer> getDetectiveLocation(Piece.Detective detective) {
			for (Player i : detectives)
			{
				if (i.piece() == detective)
					return Optional.of(i.location());
			}
			return Optional.empty();
		}

		@Override
		public Optional<TicketBoard> getPlayerTickets(Piece piece) {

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
	@Nonnull @Override public GameState build(
			GameSetup setup,
			Player mrX,
			ImmutableList<Player> detectives) {
		// TODO
		// throw new RuntimeException("Implement me!");


		return new MyGameState(setup, ImmutableSet.of(Piece.MrX.MRX), ImmutableList.of(), mrX, detectives);
	}

}
