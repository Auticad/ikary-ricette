import { createBrowserRouter } from "react-router";
import { RouterProvider } from "react-router/dom";
import { AuthProvider } from "./auth/AuthProvider";
import { RequireAdmin, RequireAuth } from "./auth/guards";
import { Layout } from "./components/Layout";
import { RouteError } from "./components/RouteError";
import { ChatPage } from "./pages/ChatPage";
import { LoginPage } from "./pages/LoginPage";
import { NotFoundPage } from "./pages/NotFoundPage";
import { PantryPage } from "./pages/PantryPage";
import { RecipeDetailPage } from "./pages/RecipeDetailPage";
import { RecipesPage } from "./pages/RecipesPage";
import { UsersPage } from "./pages/UsersPage";

// Rotte lato client: Nginx risponde con index.html a ogni URL (try_files), poi decide React Router.
//   /login                     pubblica
//   /, /catalogo, /recipes/:id USER e ADMIN (/ = chatbot)
//   /dispensa, /admin/utenti   solo ADMIN
// Le rotte "senza path" (RequireAuth, Layout, RequireAdmin) avvolgono le figlie senza cambiare l'URL.
const router = createBrowserRouter([
  { path: "/login", Component: LoginPage, ErrorBoundary: RouteError },
  {
    path: "/",
    Component: RequireAuth,
    ErrorBoundary: RouteError,
    children: [
      {
        Component: Layout,
        children: [
          { index: true, Component: ChatPage }, // chatbot "Cosa cucino oggi?" (USER e ADMIN)
          { path: "catalogo", Component: RecipesPage },
          { path: "recipes/:id", Component: RecipeDetailPage },
          {
            Component: RequireAdmin,
            children: [
              { path: "dispensa", Component: PantryPage }, // ex "Cosa cucino oggi?" (ex fetch-ikary)
              { path: "admin/utenti", Component: UsersPage },
            ],
          },
          { path: "*", Component: NotFoundPage },
        ],
      },
    ],
  },
]);

export function App() {
  return (
    <AuthProvider>
      <RouterProvider router={router} />
    </AuthProvider>
  );
}
