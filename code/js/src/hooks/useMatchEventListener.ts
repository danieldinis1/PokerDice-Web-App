import { useEffect, useRef } from "react";
import {
  MatchStartedEvent,
  MatchEndedEvent,
  RoundStartedEvent,
  ChangeTurnPlayerEvent,
  RoundEndedEvent,
  PlayerLeaveEvent,
  PlaceBetEvent,
  UpdatePlayerBalanceEvent,
  DiceRolledEvent,
  TurnSkippedEvent,
  KeepAliveEvent,
} from "../domain/events";

// Union type of all possible match events
export type MatchSSEEvent =
    | { type: "match-started"; data: MatchStartedEvent }
    | { type: "match-ended"; data: MatchEndedEvent }
    | { type: "round-started"; data: RoundStartedEvent }
    | { type: "change-turn-player"; data: ChangeTurnPlayerEvent }
    | { type: "round-ended"; data: RoundEndedEvent }
    | { type: "player-leave"; data: PlayerLeaveEvent }
    | { type: "place-bet"; data: PlaceBetEvent }
    | { type: "update-player-balance"; data: UpdatePlayerBalanceEvent }
    | { type: "dice-rolled"; data: DiceRolledEvent }
    | { type: "turn-skipped"; data: TurnSkippedEvent }
    | { type: "keep-alive"; data: KeepAliveEvent };

export function useMatchEventListener(
    matchId: string | undefined,
    onMessage: (event: MatchSSEEvent) => void
) {
  const savedHandler = useRef(onMessage);

  useEffect(() => {
    savedHandler.current = onMessage;
  }, [onMessage]);

  useEffect(() => {
    if (!matchId) return;

    console.log(`OPENING SSE CONNECTION FOR MATCH ${matchId}`);

    const eventSource = new EventSource(`/api/matches/${matchId}/listen`, {
      withCredentials: true,
    });

    // Helper to safely call the current handler from the ref
    const safeOnMessage = (event: MatchSSEEvent) => {
      if (savedHandler.current) {
        savedHandler.current(event);
      }
    };

    // Handle match-started events
    eventSource.addEventListener("match-started", (event) => {
      try {
        const data: MatchStartedEvent = JSON.parse(event.data);
        safeOnMessage({ type: "match-started", data });
      } catch (error) {
        console.error("Error parsing match-started event:", error);
      }
    });

    // Handle match-ended events
    eventSource.addEventListener("match-ended", (event) => {
      try {
        const data: MatchEndedEvent = JSON.parse(event.data);
        safeOnMessage({ type: "match-ended", data });
      } catch (error) {
        console.error("Error parsing match-ended event:", error);
      }
    });

    // Handle round-started events
    eventSource.addEventListener("round-started", (event) => {
      try {
        const data: RoundStartedEvent = JSON.parse(event.data);
        safeOnMessage({ type: "round-started", data });
      } catch (error) {
        console.error("Error parsing round-started event:", error);
      }
    });

    // Handle change-turn-player events
    eventSource.addEventListener("change-turn-player", (event) => {
      try {
        const data: ChangeTurnPlayerEvent = JSON.parse(event.data);
        safeOnMessage({ type: "change-turn-player", data });
      } catch (error) {
        console.error("Error parsing change-turn-player event:", error);
      }
    });

    // Handle round-ended events
    eventSource.addEventListener("round-ended", (event) => {
      try {
        const data: RoundEndedEvent = JSON.parse(event.data);
        safeOnMessage({ type: "round-ended", data });
      } catch (error) {
        console.error("Error parsing round-ended event:", error);
      }
    });

    // Handle player-leave events
    eventSource.addEventListener("player-leave", (event) => {
      try {
        const data: PlayerLeaveEvent = JSON.parse(event.data);
        safeOnMessage({ type: "player-leave", data });
      } catch (error) {
        console.error("Error parsing player-leave event:", error);
      }
    });

    // Handle place-bet events
    eventSource.addEventListener("place-bet", (event) => {
      try {
        const data: PlaceBetEvent = JSON.parse(event.data);
        safeOnMessage({ type: "place-bet", data });
      } catch (error) {
        console.error("Error parsing place-bet event:", error);
      }
    });

    // Handle update-player-balance events
    eventSource.addEventListener("update-player-balance", (event) => {
      try {
        const data: UpdatePlayerBalanceEvent = JSON.parse(event.data);
        safeOnMessage({ type: "update-player-balance", data });
      } catch (error) {
        console.error("Error parsing update-player-balance event:", error);
      }
    });

    // Handle dice-rolled events
    eventSource.addEventListener("dice-rolled", (event) => {
      try {
        const data: DiceRolledEvent = JSON.parse(event.data);
        safeOnMessage({ type: "dice-rolled", data });
      } catch (error) {
        console.error("Error parsing dice-rolled event:", error);
      }
    });

    // Handle turn-skipped events
    eventSource.addEventListener("turn-skipped", (event) => {
      try {
        const data: TurnSkippedEvent = JSON.parse(event.data);
        safeOnMessage({ type: "turn-skipped", data });
      } catch (error) {
        console.error("Error parsing turn-skipped event:", error);
      }
    });

    // Handle errors
    eventSource.onerror = (error) => {
      console.error("SSE Error:", error);
      eventSource.close();
    };

    // Return cleanup function
    return () => {
      console.log(`CLOSING SSE CONNECTION FOR MATCH ${matchId}`);
      eventSource.close();
    };

  }, [matchId]);
}
