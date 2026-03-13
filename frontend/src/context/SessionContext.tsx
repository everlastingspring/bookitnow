import {
  createContext,
  useContext,
  useEffect,
  useState,
  type PropsWithChildren
} from "react";
import type { UserResponse } from "../types";

type SessionContextValue = {
  user: UserResponse | null;
  token: string | null;
  setSession: (session: { user: UserResponse; token: string } | null) => void;
};

const storageKey = "bookitnow.current-session";

const SessionContext = createContext<SessionContextValue | undefined>(undefined);

export function SessionProvider({ children }: PropsWithChildren) {
  const [user, setUserState] = useState<UserResponse | null>(null);
  const [token, setToken] = useState<string | null>(null);

  useEffect(() => {
    const savedSession = window.localStorage.getItem(storageKey);
    if (savedSession) {
      const parsedSession = JSON.parse(savedSession) as {
        user: UserResponse;
        token: string;
      };
      setUserState(parsedSession.user);
      setToken(parsedSession.token);
    }
  }, []);

  function setSession(nextSession: { user: UserResponse; token: string } | null) {
    setUserState(nextSession?.user ?? null);
    setToken(nextSession?.token ?? null);
    if (nextSession) {
      window.localStorage.setItem(storageKey, JSON.stringify(nextSession));
      return;
    }
    window.localStorage.removeItem(storageKey);
  }

  return (
    <SessionContext.Provider value={{ user, token, setSession }}>
      {children}
    </SessionContext.Provider>
  );
}

export function useSession() {
  const context = useContext(SessionContext);
  if (!context) {
    throw new Error("useSession must be used within SessionProvider");
  }
  return context;
}
