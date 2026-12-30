import { Link } from "react-router-dom";
import Logo from "../components/Logo";
import Icon from "../components/Icon";

const POINTS = ["Every organization has its own private space", "Administrators manage teachers, students and courses", "Teachers run quizzes, students see their results"];

function AuthShell({ title, subtitle, children, footer }) {
  return (
    <div className="auth-layout">
      <aside className="auth-side">
        <Logo />
        <div>
          <h2>Quizzes for your whole organization.</h2>
          <ul>
            {POINTS.map((p) => (
              <li key={p}><Icon name="check" size={18} /> {p}</li>
            ))}
          </ul>
        </div>
        <Link to="/" className="auth-side-link"><Icon name="arrowLeft" size={16} /> Back to home</Link>
      </aside>

      <main className="auth-main">
        <div className="auth-card">
          <div className="auth-mobile-logo"><Logo /></div>
          <h1>{title}</h1>
          <p className="auth-subtitle">{subtitle}</p>
          {children}
          <p className="auth-footer">{footer}</p>
        </div>
      </main>
    </div>
  );
}

export default AuthShell;
