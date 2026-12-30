import { useCallback, useEffect, useMemo, useState } from "react";
import { getMe, loginUser, logoutUser, switchWorkspace as switchWorkspaceRequest } from "../api/services";
import {
  readStoredAuth,
  setAuthUpdatedHandler,
  setUnauthorizedHandler,
  storeAuth,
  toStoredAuth,
} from "../api/client";

import { AuthContext } from "./auth";

function loadUser() {
  const saved = readStoredAuth();
  // An expired access token is fine: the first request renews it with the refresh token
  if (saved?.token && saved?.role) return saved;
  storeAuth(null);
  return null;
}

export function AuthProvider({ children }) {
  const [user, setUser] = useState(loadUser);
  const [sessionExpired, setSessionExpired] = useState(false);

  const logout = useCallback(() => {
    const saved = readStoredAuth();
    if (saved?.refreshToken) {
      // Tell the server to cancel the refresh token. Failing here must not stop the logout.
      logoutUser(saved.refreshToken).catch(() => {});
    }
    storeAuth(null);
    setUser(null);
  }, []);

  useEffect(() => {
    setUnauthorizedHandler(() => {
      storeAuth(null);
      setUser(null);
      setSessionExpired(true);
    });
    setAuthUpdatedHandler((auth) => setUser(auth));
    return () => {
      setUnauthorizedHandler(null);
      setAuthUpdatedHandler(null);
    };
  }, []);

  // On start, ask the server who we are, so a changed role, permission or deactivation shows up at once
  useEffect(() => {
    if (!readStoredAuth()?.token) return;
    getMe()
      .then((data) => {
        const current = readStoredAuth();
        if (!current) return;
        const auth = { ...current, ...toStoredAuth({ ...data, token: current.token, refreshToken: current.refreshToken }) };
        storeAuth(auth);
        setUser(auth);
        // Joined an organization since the last visit (or was removed from the active one): pick a workspace
        if (!auth.organizationId && auth.workspaces.length > 0) {
          return switchWorkspaceRequest(auth.workspaces[0].organizationId, current.refreshToken).then((data2) => {
            const switched = toStoredAuth(data2);
            storeAuth(switched);
            setUser(switched);
          });
        }
      })
      .catch(() => {
        /* 401 is handled globally; network errors are shown by the pages themselves */
      });
  }, []);

  const login = useCallback(async (username, password) => {
    const data = await loginUser(username, password);
    const auth = toStoredAuth(data);
    storeAuth(auth);
    setSessionExpired(false);
    setUser(auth);
    return auth;
  }, []);

  /** Makes another organization or group the active one. */
  const switchWorkspace = useCallback(async (organizationId) => {
    const saved = readStoredAuth();
    const data = await switchWorkspaceRequest(organizationId, saved?.refreshToken);
    const auth = toStoredAuth(data);
    storeAuth(auth);
    setUser(auth);
    return auth;
  }, []);

  /** Reads the newest role, permissions and workspaces from the server (for example after a request was accepted). */
  const refreshUser = useCallback(async () => {
    const current = readStoredAuth();
    if (!current) return null;
    const data = await getMe();
    let auth = toStoredAuth({ ...data, token: current.token, refreshToken: current.refreshToken });
    if (!auth.organizationId && auth.workspaces.length > 0) {
      auth = toStoredAuth(await switchWorkspaceRequest(auth.workspaces[0].organizationId, current.refreshToken));
    }
    storeAuth(auth);
    setUser(auth);
    return auth;
  }, []);

  const value = useMemo(
    () => ({
      user,
      login,
      switchWorkspace,
      refreshUser,
      logout,
      sessionExpired,
      clearSessionExpired: () => setSessionExpired(false),
    }),
    [user, login, switchWorkspace, refreshUser, logout, sessionExpired]
  );

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}
