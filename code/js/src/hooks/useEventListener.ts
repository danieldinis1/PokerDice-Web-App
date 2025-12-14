import { useEffect, useRef } from "react";
import {
  PlayerJoinedEvent,
  PlayerLeftEvent,
  LobbyCreatedEvent,
  LobbyStartedEvent,
  LobbyUpdatedEvent,
  KeepAliveEvent,
  MatchEndedEvent
} from "../domain/events";

// Union type of all possible events
export type SSEEvent =
    | { type: "player-joined"; data: PlayerJoinedEvent }
    | { type: "player-left"; data: PlayerLeftEvent }
    | { type: "lobby-created"; data: LobbyCreatedEvent }
    | { type: "lobby-started"; data: LobbyStartedEvent }
    | { type: "lobby-updated"; data: LobbyUpdatedEvent }
    | { type: "match-ended"; data: MatchEndedEvent }
    | { type: "keep-alive"; data: KeepAliveEvent };

export function useEventListener(
    userId: string | null | undefined,
    onMessage: (event: SSEEvent) => void
) {
  const savedHandler = useRef(onMessage);

  useEffect(() => {
    savedHandler.current = onMessage;
  }, [onMessage]);

  useEffect(() => {
    if (!userId) return;

    console.log("OPENING SSE CONNECTION");

    const eventSource = new EventSource("/api/lobbies/listen", {
      withCredentials: true,
    });

    // Helper to safely call the current handler from the ref
    const safeOnMessage = (event: SSEEvent) => {
      if (savedHandler.current) {
        savedHandler.current(event);
      }
    };

    // Handle player-joined events
    eventSource.addEventListener("player-joined", (event) => {
      try {
        const data: PlayerJoinedEvent = JSON.parse(event.data);
        safeOnMessage({ type: "player-joined", data });
      } catch (error) {
        console.error("Error parsing player-joined event:", error);
      }
    });

    // Handle player-left events
    eventSource.addEventListener("player-left", (event) => {
      try {
        const data: PlayerLeftEvent = JSON.parse(event.data);
        safeOnMessage({ type: "player-left", data });
      } catch (error) {
        console.error("Error parsing player-left event:", error);
      }
    });

    // Handle lobby-created events
    eventSource.addEventListener("lobby-created", (event) => {
      try {
        const data: LobbyCreatedEvent = JSON.parse(event.data);
        safeOnMessage({ type: "lobby-created", data });
      } catch (error) {
        console.error("Error parsing lobby-created event:", error);
      }
    });

    // Handle lobby-started events
    eventSource.addEventListener("lobby-started", (event) => {
      try {
        const data: LobbyStartedEvent = JSON.parse(event.data);
        safeOnMessage({ type: "lobby-started", data });
      } catch (error) {
        console.error("Error parsing lobby-started event:", error);
      }
    });

    // Handle lobby-updated events
    eventSource.addEventListener("lobby-updated", (event) => {
      try {
        const data: LobbyUpdatedEvent = JSON.parse(event.data);
        safeOnMessage({ type: "lobby-updated", data });
      } catch (error) {
        console.error("Error parsing lobby-updated event:", error);
      }
    });

    eventSource.addEventListener("match-ended", (event) => {
      try {
        const data: MatchEndedEvent = JSON.parse(event.data);
        safeOnMessage({ type: "match-ended", data });
      } catch (error) {
        console.error("Error parsing match-ended event:", error);
      }
    });

    // Handle errors
    eventSource.onerror = (error) => {
      console.error("SSE Error:", error);
      eventSource.close();
    };

    // Return cleanup function
    return () => {
      console.log("CLOSING SSE CONNECTION");
      eventSource.close();
    };

  }, [userId]);
}