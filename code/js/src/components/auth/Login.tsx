import React, { useReducer } from "react";
import { useNavigate } from "react-router";
import { userService } from "../../services/userService";
import { ApiError } from "../../services/api";
import { useAuth } from "../../context/AuthContext";
import "../../styles/App.css";

// State type
type State = {
  username: string;
  password: string;
  error: string | undefined;
  stage: "editing" | "posting" | "succeed" | "failed";
};

// Action types
type Action =
  | { type: "input-change"; username: string; password: string }
  | { type: "post" }
  | { type: "success" }
  | { type: "error"; message: string };

// Reducer function
function reducer(state: State, action: Action): State {
  switch (action.type) {
    case "input-change":
      return {
        ...state,
        username: action.username,
        password: action.password,
      };
    case "post":
      return {
        ...state,
        stage: "posting",
        error: undefined,
      };
    case "success":
      return {
        username: "",
        password: "",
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
  username: "",
  password: "",
  error: undefined,
  stage: "editing",
};

export function Login() {
  const [state, dispatch] = useReducer(reducer, initialState);
  const { login } = useAuth();
  const navigate = useNavigate();

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    dispatch({ type: "post" });

    try {
      const response = await userService.login({
        username: state.username,
        password: state.password,
      });
      
      // Salvar token temporariamente para buscar userId
      localStorage.setItem("token", response.token);
      
      // Buscar informações do usuário para pegar o userId
      const userInfo = await userService.getMe();
      
      // Fazer login com token e userId
      login(response.token, userInfo.id.toString());
      
      dispatch({ type: "success" });
      navigate("/");
    } catch (err) {
      if (err instanceof ApiError) {
        dispatch({ type: "error", message: err.message });
      } else {
        dispatch({
          type: "error",
          message: "An error occurred during login",
        });
      }
    }
  };

  return (
    <div className="login-container">
      <div className="login-card">
        <h2>Login</h2>
        <form onSubmit={handleSubmit}>
          <div className="login-form-group">
            <label className="login-form-label">
              Username:
              <input
                type="text"
                name="username"
                value={state.username}
                onChange={(e) =>
                  dispatch({ 
                    type: "input-change", 
                    username: e.target.value,
                    password: state.password
                  })
                }
                required
                autoComplete="username"
                className="login-form-input"
              />
            </label>
          </div>
          <div className="login-form-group">
            <label className="login-form-label">
              Password:
              <input
                type="password"
                name="password"
                value={state.password}
                onChange={(e) =>
                  dispatch({ 
                    type: "input-change",
                    username: state.username,
                    password: e.target.value
                  })
                }
                required
                autoComplete="current-password"
                className="login-form-input"
              />
            </label>
          </div>
          {state.error && <div className="login-error">{state.error}</div>}
          <button
            type="submit"
            disabled={state.stage === "posting"}
            className="login-submit-btn"
          >
            {state.stage === "posting" ? "Logging in..." : "Login"}
          </button>
        </form>
      </div>
    </div>
  );
}