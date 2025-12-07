import React from "react";
import {lobbiesService} from "../../../services/lobbiesService.ts";
import {useNavigate} from "react-router";
import {ProtectedLayout} from "../../layout/ProtectedLayout.tsx";
import '../../../styles/LobbyPage.css';

type State = {
    description: string;
    numberRounds: string;
    maxPlayers: string;
    error: string | undefined;
    stage: "editing" | "posting" | "succeed" | "failed";
};

type Action =
    | { type: "input-change"; field: keyof Pick<State, 'description' | 'numberRounds' | 'maxPlayers'>; value: string }
    | { type: "post" }
    | { type: "success" }
    | { type: "error"; message: string };

function reducer(state: State, action: Action): State {
    switch (action.type) {
        case "input-change":
            return {
                ...state,
                [action.field]: action.value,
            };
        case "post":
            return {
                ...state,
                stage: "posting",
                error: undefined,
            };
        case "success":
            return {
                ...state,
                description: "",
                numberRounds: "",
                maxPlayers: "",
                error: undefined,
                stage: "succeed",
            };
        case "error":
            return {
                ...state,
                stage: "failed",
                error: action.message,
            };
        default:
            return state;
    }
}

const initialState: State = {
    description: "",
    numberRounds: "",
    maxPlayers: "",
    error: undefined,
    stage: "editing",
};

export function CreateLobbyPage() {
    const [state, dispatch] = React.useReducer(reducer, initialState);
    const navigate = useNavigate();

    const handleSubmit = async (e: React.FormEvent) => {
        e.preventDefault();

        if (!state.description.trim() || !state.numberRounds || !state.maxPlayers) {
            dispatch({ type: "error", message: "All fields are required" });
            return;
        }

        const numberRounds = parseInt(state.numberRounds);
        const maxPlayers = parseInt(state.maxPlayers);

        if (isNaN(numberRounds) || numberRounds < 1) {
            dispatch({ type: "error", message: "Number of rounds must be a valid number greater than 0" });
            return;
        }

        if (isNaN(maxPlayers) || maxPlayers < 2 || maxPlayers > 6) {
            dispatch({ type: "error", message: "Maximum number of players must be between 2 and 6" });
            return;
        }

        dispatch({ type: "post" });

        try {
            const lobbyId = await lobbiesService.createLobby({
                description: state.description,
                numberRounds: numberRounds,
                maxPlayers: maxPlayers,
            });
            dispatch({ type: "success" });
            navigate(`/lobby/${lobbyId}`);
        } catch (err) {
            if (err instanceof Error) {
                dispatch({ type: "error", message: err.message });
            } else {
                dispatch({ type: "error", message: "Failed to create lobby. Please try again." });
            }
        }
    };

    return (
        <ProtectedLayout>
            <div className="create-lobby-page">
                <h1>Create a New Lobby</h1>
                <form className="create-lobby-form" onSubmit={handleSubmit}>
                <div className="form-group">
                    <label htmlFor="description">Description:</label>
                    <input
                        type="text"
                        id="description"
                        name="description"
                        value={state.description}
                        onChange={(e) => dispatch({ type: "input-change", field: "description", value: e.target.value })}
                        disabled={state.stage === "posting"}
                        required
                    />
                </div>
                <div className="form-group">
                    <label htmlFor="numberRounds">Number of Rounds:</label>
                    <input
                        type="number"
                        id="numberRounds"
                        name="numberRounds"
                        min="1"
                        value={state.numberRounds}
                        onChange={(e) => dispatch({ type: "input-change", field: "numberRounds", value: e.target.value })}
                        disabled={state.stage === "posting"}
                        required
                    />
                </div>
                <div className="form-group">
                    <label htmlFor="maxPlayers">Max Players:</label>
                    <input
                        type="number"
                        id="maxPlayers"
                        name="maxPlayers"
                        min="2"
                        max="6"
                        value={state.maxPlayers}
                        onChange={(e) => dispatch({ type: "input-change", field: "maxPlayers", value: e.target.value })}
                        disabled={state.stage === "posting"}
                        required
                    />
                </div>
                {state.error && (
                    <div className="error-message">
                        {state.error}
                    </div>
                )}
                <button
                    type="submit"
                    className="create-lobby-btn"
                    disabled={state.stage === "posting"}
                >
                    {state.stage === "posting" ? "Creating..." : "Create Lobby"}
                </button>
            </form>
            </div>
        </ProtectedLayout>
    );
}