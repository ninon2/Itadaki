import { Link, NavLink, Route, Routes } from 'react-router'
import AnalyzePage from './pages/AnalyzePage.jsx'
import MealPage from './pages/MealPage.jsx'
import HistoryPage from './pages/HistoryPage.jsx'
import DashboardPage from './pages/DashboardPage.jsx'
import CoachPage from './pages/CoachPage.jsx'
import WellbeingPage from './pages/WellbeingPage.jsx'

export default function App() {
  return (
    <>
      <header className="header">
        <Link to="/" className="logo">
          Itadaki
        </Link>
        <nav className="nav" aria-label="Navigation principale">
          <NavLink to="/">Analyser</NavLink>
          <NavLink to="/history">Historique</NavLink>
          <NavLink to="/dashboard">Évolution</NavLink>
          <NavLink to="/wellbeing">Bien-être</NavLink>
          <NavLink to="/coach">Coach</NavLink>
        </nav>
      </header>
      <main className="page">
        <Routes>
          <Route path="/" element={<AnalyzePage />} />
          <Route path="/meals/:id" element={<MealPage />} />
          <Route path="/history" element={<HistoryPage />} />
          <Route path="/dashboard" element={<DashboardPage />} />
          <Route path="/wellbeing" element={<WellbeingPage />} />
          <Route path="/coach" element={<CoachPage />} />
          <Route path="*" element={<p>Page introuvable.</p>} />
        </Routes>
      </main>
    </>
  )
}
