import { Link, Route, Routes } from 'react-router'
import AnalyzePage from './pages/AnalyzePage.jsx'
import MealPage from './pages/MealPage.jsx'

export default function App() {
  return (
    <>
      <header className="header">
        <Link to="/" className="logo">
          Itadaki <span lang="ja">いただき</span>
        </Link>
      </header>
      <main className="page">
        <Routes>
          <Route path="/" element={<AnalyzePage />} />
          <Route path="/meals/:id" element={<MealPage />} />
          <Route path="*" element={<p>Page introuvable.</p>} />
        </Routes>
      </main>
    </>
  )
}
