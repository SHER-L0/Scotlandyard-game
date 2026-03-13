package uk.ac.bris.cs.scotlandyard.model;

import com.google.common.collect.ImmutableList;

import com.google.common.collect.ImmutableSet;
import jakarta.annotation.Nonnull;

import uk.ac.bris.cs.scotlandyard.model.ScotlandYard.Factory;
import java.util.*;
/**
 * cw-model
 * Stage 2: Complete this class
 */
public final class MyModelFactory implements Factory<Model> {

	private final class MyModel implements Model {

		private Board.GameState state;
		private final Set<Observer> observers = new HashSet<>();

		private MyModel(Board.GameState initialState) {
			this.state = initialState;
		}

		@Override
		public @Nonnull Board getCurrentBoard() {
			return state;
		}

		@Override
		public void registerObserver(@Nonnull Observer observer) {
			if (observer == null) throw new NullPointerException("observer is null");
			if (observers.contains(observer))
				throw new IllegalArgumentException("observer already registered");
			observers.add(observer);
		}

		@Override
		public void unregisterObserver(@Nonnull Observer observer) {
			if (observer == null) throw new NullPointerException("observer is null");
			if (!observers.contains(observer))
				throw new IllegalArgumentException("observer not registered");
			observers.remove(observer);
		}

		@Override
		public @Nonnull ImmutableSet<Observer> getObservers() {
			return ImmutableSet.copyOf(observers);
		}

		@Override
		public void chooseMove(@Nonnull Move move) {

			if (move == null) throw new NullPointerException("move is null");

			// 1. 推进游戏状态
			state = state.advance(move);

			// 2. 判断事件类型
			Observer.Event event =
					state.getWinner().isEmpty()
							? Observer.Event.MOVE_MADE
							: Observer.Event.GAME_OVER;

			// 3. 通知所有 observer
			for (Observer observer : observers) {
				observer.onModelChanged(state, event);
			}
		}
	}
	@Nonnull @Override public Model build(GameSetup setup,
	                                      Player mrX,
	                                      ImmutableList<Player> detectives) {
		// TODO
		Board.GameState initial =
				new MyGameStateFactory().build(setup, mrX, detectives);

		return new MyModel(initial);
		//throw new RuntimeException("Implement me!");
	}
}
