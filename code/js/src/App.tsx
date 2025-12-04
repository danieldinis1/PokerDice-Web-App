import React from "react";
import { createRoot } from "react-dom/client";
import { createBrowserRouter, RouterProvider, Navigate } from "react-router-dom";
import { Login } from "./components/auth/Login";
import { Register } from "./components/auth/Register";
import HomePage from "./components/home/HomePage";
import  AboutPage  from "./components/home/AboutPage";
import { AuthProvider } from "./context/AuthContext";
import { NotFoundPage } from "./components/layout/NotFoundPage";
import { ProtectedRoute } from "./components/ProtectedRoute";
import { UserProfile } from "./components/profile/UserProfile";
import { PlayPage } from "./components/play/PlayPage";
import {CreateLobbyPage} from "./components/play/CreateLobbyPage.tsx";


const router = createBrowserRouter([
  {
    path: "/",
    element: <Navigate to="/home" replace />,
  },
  {
    path: "/home",
    element: <HomePage />,
  },
  {
    path: "/login",
    element: <Login />,
  },
  {
    path: "/register",
    element: <Register />,
  },
  {
    path: "/about",

    element: (
      <ProtectedRoute>
        <AboutPage />
      </ProtectedRoute>
    ),
  },
  {
    path: "/play",
    element: (
      <ProtectedRoute>
        <PlayPage />
      </ProtectedRoute>
    ),
  },
  {
    path: "/profile",
    element: (
      <ProtectedRoute>
        <UserProfile />
      </ProtectedRoute>
    ),
  },
  {
    path: "/create-lobby",
    element: (
      <ProtectedRoute>
        <CreateLobbyPage />
      </ProtectedRoute>
    ),
  },
  {
    path: "*",
    element: <NotFoundPage />,
  },
]);

createRoot(document.getElementById("container")!).render(
  <AuthProvider>
    <RouterProvider router={router} />
  </AuthProvider>
);