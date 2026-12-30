import { Link } from "react-router-dom";

function Logo({ to = "/" }) {
  return (
    <Link to={to} className="logo" aria-label="QuizMaster home">
      <span className="logo-mark">Q</span>
      <span className="logo-text">QuizMaster</span>
    </Link>
  );
}

export default Logo;
