import React, { useReducer } from "react";
import { useNavigate } from "react-router";
import { userService } from "../../services/userService";
import { ApiError } from "../../services/api";
import "../../styles/App.css";

// State type
type State = {
  name: string;
  password: string;
  inviteCode: string;
  error: string | undefined;
  stage: "editing" | "posting" | "succeed" | "failed";
};

// Action types
type Action =
  | { type: "input-change"; name: string; password: string; inviteCode: string }
  | { type: "post" }
  | { type: "success" }
  | { type: "error"; message: string };

// Reducer function
function reducer(state: State, action: Action): State {
  switch (action.type) {
    case "input-change":
      return {
        ...state,
        name: action.name,
        password: action.password,
        inviteCode: action.inviteCode,
      };
    case "post":
      return {
        ...state,
        stage: "posting",
        error: undefined,
      };
    case "success":
      return {
        name: "",
        password: "",
        inviteCode: "",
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

// Initial state
const initialState: State = {
  name: "",
  password: "",
  inviteCode: "",
  error: undefined,
  stage: "editing",
};

export function Register() {
  const [state, dispatch] = useReducer(reducer, initialState);
  const navigate = useNavigate();

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    dispatch({ type: "post" });

    try {
      await userService.register({
        name: state.name,
        password: state.password,
        inviteCode: state.inviteCode || undefined,
      });
      dispatch({ type: "success" });
      navigate("/login");
    } catch (err) {
      if (err instanceof ApiError) {
        dispatch({ type: "error", message: err.message });
      } else {
        dispatch({
          type: "error",
          message: "An error occurred during registration",
        });
      }
    }
  };

  return (
    <div className="register-container">
      <div className="register-card">
        <h2>Register</h2>
        <form onSubmit={handleSubmit}>
          <div className="register-form-group">
            <label className="register-form-label">
              Name:
              <input
                type="text"
                value={state.name}
                onChange={(e) =>
                  dispatch({
                    type: "input-change",
                    name: e.target.value,
                    password: state.password,
                    inviteCode: state.inviteCode,
                  })
                }
                required
                className="register-form-input"
              />
            </label>
          </div>
          <div className="register-form-group">
            <label className="register-form-label">
              Password:
              <input
                type="password"
                value={state.password}
                onChange={(e) =>
                  dispatch({
                    type: "input-change",
                    name: state.name,
                    password: e.target.value,
                    inviteCode: state.inviteCode,
                  })
                }
                required
                className="register-form-input"
              />
            </label>
          </div>
          <div className="register-form-group">
            <label className="register-form-label">
              Invite Code :
              <input
                type="text"
                value={state.inviteCode}
                onChange={(e) =>
                  dispatch({
                    type: "input-change",
                    name: state.name,
                    password: state.password,
                    inviteCode: e.target.value,
                  })
                }
                className="register-form-input"
              />
            </label>
          </div>
          {state.error && <div className="register-error">{state.error}</div>}
          <button
            type="submit"
            disabled={state.stage === "posting"}
            className="register-submit-btn"
          >
            {state.stage === "posting" ? "Registering..." : "Register"}
          </button>
        </form>
      </div>
    </div>
  );
}