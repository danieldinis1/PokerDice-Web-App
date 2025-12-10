import React, { useReducer } from "react";
import { useNavigate, Link } from "react-router-dom";
import { userService } from "../../services/userService";
import { ApiError } from "../../services/api";
import "../../styles/Auth.css";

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
    <div className="auth-wrapper">
      {/* Animated background blobs */}
      <div className="auth-bg-blob auth-blob-amber"></div>
      <div className="auth-bg-blob auth-blob-purple"></div>
      <div className="auth-bg-blob auth-blob-cyan"></div>

      <div className="auth-card">
        <h2>Create Account</h2>
        <p>Sign up to start playing</p>
        
        {state.error && <div className="auth-error">{state.error}</div>}
        
        <form onSubmit={handleSubmit} className="auth-form">
          <div className="auth-form-group">
            <label>Username</label>
            <input
              type="text"
              placeholder="Choose a username"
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
            />
          </div>
          
          <div className="auth-form-group">
            <label>Password</label>
            <input
              type="password"
              placeholder="Create a strong password"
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
            />
          </div>
          
          <div className="auth-form-group">
            <label>Invite Code</label>
            <input
              type="text"
              placeholder="Enter invite code "
              value={state.inviteCode}
              onChange={(e) =>
                dispatch({
                  type: "input-change",
                  name: state.name,
                  password: state.password,
                  inviteCode: e.target.value,
                })
              }
            />
          </div>
          
          <button
            type="submit"
            disabled={state.stage === "posting"}
            className="auth-submit-btn"
          >
            {state.stage === "posting" ? "Creating account..." : "Sign Up"}
          </button>
        </form>
        
        <div className="auth-footer">
          Already have an account? <Link to="/login">Sign in</Link>
        </div>
      </div>
    </div>
  );
}