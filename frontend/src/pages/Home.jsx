import { Link } from "react-router-dom";
import Icon from "../components/Icon";
import { useAuth } from "../context/auth";

const FEATURES = [
  { icon: "quiz", title: "Take quizzes anytime", text: "Pick a quiz, answer one question at a time and get your score instantly." },
  { icon: "chart", title: "Track your progress", text: "Every attempt is saved, so you can see how your scores improve over time." },
  { icon: "building", title: "One space per organization", text: "Colleges, schools and companies each get private data. Nobody can see another organization." },
  { icon: "shield", title: "Secure by design", text: "Passwords are encrypted and every request is protected with a signed login token." },
];

const STEPS = [
  { title: "Register your organization", text: "The platform administrator reviews your documents and approves the request." },
  { title: "Add teachers and students", text: "Your administrator creates the accounts and assigns teachers to courses." },
  { title: "Take quizzes", text: "Students take assigned quizzes and see their score and history." },
];

function Home() {
  const { user } = useAuth();
  const startTo = user ? "/dashboard" : "/register";

  return (
    <main>
      <section className="hero">
        <div className="container hero-inner">
          <div className="hero-copy">
            <span className="eyebrow">Learn. Practise. Improve.</span>
            <h1>Quizzes that make learning stick.</h1>
            <p>
              QuizMaster gives every college, school or company its own quiz space, with
              administrators, teachers and students working under clear permissions.
            </p>
            <div className="hero-actions">
              <Link to={startTo} className="btn btn-primary btn-lg">
                {user ? "Go to dashboard" : "Create an account"} <Icon name="arrow" size={18} />
              </Link>
              {!user && (
                <Link to="/login" className="btn btn-secondary btn-lg">Log in</Link>
              )}
            </div>
          </div>

          <div className="hero-card" aria-hidden="true">
            <div className="hero-card-head">
              <span>Question 3 of 10</span>
              <span className="badge badge-primary">Java</span>
            </div>
            <div className="hero-progress"><span style={{ width: "30%" }} /></div>
            <p className="hero-question">Which collection does not allow duplicate elements?</p>
            <div className="hero-option">List</div>
            <div className="hero-option hero-option-selected"><Icon name="check" size={16} /> Set</div>
            <div className="hero-option">ArrayList</div>
            <div className="hero-option">LinkedList</div>
          </div>
        </div>
      </section>

      <section className="section">
        <div className="container">
          <div className="section-head">
            <h2>Everything you need for quizzes</h2>
            <p>Simple for students, powerful enough for teachers.</p>
          </div>
          <div className="feature-grid">
            {FEATURES.map((f) => (
              <div className="feature-card" key={f.title}>
                <div className="feature-icon"><Icon name={f.icon} size={22} /></div>
                <h3>{f.title}</h3>
                <p>{f.text}</p>
              </div>
            ))}
          </div>
        </div>
      </section>

      <section className="section section-alt">
        <div className="container">
          <div className="section-head">
            <h2>How it works</h2>
            <p>From sign up to your first score in three steps.</p>
          </div>
          <ol className="steps">
            {STEPS.map((s, i) => (
              <li className="step" key={s.title}>
                <span className="step-number">{i + 1}</span>
                <h3>{s.title}</h3>
                <p>{s.text}</p>
              </li>
            ))}
          </ol>
        </div>
      </section>

      <section className="section">
        <div className="container">
          <div className="cta">
            <h2>Ready to test your knowledge?</h2>
            <p>Join QuizMaster and take your first quiz today.</p>
            <Link to={startTo} className="btn btn-light btn-lg">
              {user ? "Go to dashboard" : "Create your account"}
            </Link>
          </div>
        </div>
      </section>
    </main>
  );
}

export default Home;
