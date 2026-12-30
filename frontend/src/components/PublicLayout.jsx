import { Link, Outlet, useNavigate } from "react-router-dom";
import { useAuth } from "../context/auth";
import Logo from "./Logo";

function PublicLayout() {
  const { user, logout } = useAuth();
  const navigate = useNavigate();

  return (
    <div className="public-shell">
      <header className="public-nav">
        <div className="container public-nav-inner">
          <Logo />
          <nav className="public-nav-actions">
            {user ? (
              <>
                <Link className="btn btn-primary btn-sm" to="/dashboard">Open dashboard</Link>
                <button className="btn btn-ghost btn-sm" onClick={() => { logout(); navigate("/"); }}>Log out</button>
              </>
            ) : (
              <>
                <Link className="btn btn-ghost btn-sm" to="/login">Log in</Link>
                <Link className="btn btn-primary btn-sm" to="/register">Sign up</Link>
              </>
            )}
          </nav>
        </div>
      </header>
      <Outlet />
      <footer className="public-footer">
        <div className="container public-footer-inner">
          <Logo />
          <span>&copy; {new Date().getFullYear()} QuizMaster. Learn, practise and track your progress.</span>
        </div>
      </footer>
    </div>
  );
}

export default PublicLayout;
