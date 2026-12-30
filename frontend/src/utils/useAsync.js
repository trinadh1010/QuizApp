import { useCallback, useEffect, useRef, useState } from "react";

/**
 * Runs an async loader on mount (and again when a value in `deps` changes)
 * and gives { data, loading, error, reload }. The loader must return a promise.
 */
export function useAsync(loader, deps = []) {
  const [state, setState] = useState({ data: null, loading: true, error: "" });
  const loaderRef = useRef(loader);

  useEffect(() => {
    loaderRef.current = loader;
  });

  const run = useCallback(async () => {
    try {
      const data = await loaderRef.current();
      setState({ data, loading: false, error: "" });
    } catch (err) {
      setState({ data: null, loading: false, error: err.message });
    }
  }, []);

  const key = JSON.stringify(deps);
  useEffect(() => {
    run();
  }, [run, key]);

  const reload = useCallback(() => {
    setState((s) => ({ ...s, loading: true, error: "" }));
    return run();
  }, [run]);

  return { ...state, reload };
}
