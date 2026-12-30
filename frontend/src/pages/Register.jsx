import { Link } from "react-router-dom";
import Icon from "../components/Icon";
import AuthShell from "./AuthShell";

const CHOICES = [
  {
    to: "/register/organization",
    icon: "building",
    title: "Organization owner",
    text: "You run a college, school, company or coaching institute. Registration is reviewed by the platform administrator.",
  },
  {
    to: "/register/tutor",
    icon: "award",
    title: "Private tutor",
    text: "You teach on your own. Start a learning group at once and share its code with your students. No approval needed.",
  },
  {
    to: "/register/teacher",
    icon: "book",
    title: "Teacher",
    text: "You want to teach at an organization. Add your qualifications, then join one or apply for open positions.",
  },
  {
    to: "/register/student",
    icon: "users",
    title: "Student",
    text: "You want to take quizzes. Join an organization or a tutor's group with its code.",
  },
];

function Register() {
  return (
    <AuthShell
      title="Create an account"
      subtitle="Choose the option that describes you."
      footer={<>Already have an account? <Link to="/login">Log in</Link></>}
    >
      <div className="choice-list">
        {CHOICES.map((c) => (
          <Link key={c.to} to={c.to} className="role-choice">
            <span className="stat-icon tone-primary"><Icon name={c.icon} size={22} /></span>
            <span>
              <strong>{c.title}</strong>
              <small>{c.text}</small>
            </span>
            <Icon name="arrow" size={18} />
          </Link>
        ))}
      </div>
    </AuthShell>
  );
}

export default Register;
