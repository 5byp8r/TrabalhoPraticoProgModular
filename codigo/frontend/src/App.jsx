import { lazy, Suspense } from 'react'
import './App.css'

import {
  BrowserRouter,
  Routes,
  Route,
  NavLink
} from "react-router-dom";

const Home = lazy(() => import("./pages/home"));
const Pacientes = lazy(() => import("./pages/pacientes"));
const ProSaude = lazy(() => import("./pages/proSaude"));
const Internacoes = lazy(() => import("./pages/internacoes"));
const Consultas = lazy(() => import("./pages/consultas"));
const Quartos = lazy(() => import("./pages/quartos"));
const Login = lazy(() => import("./pages/login"));
const Emergencias = lazy(() => import("./pages/emergencias"));
const Procedimentos = lazy(() => import("./pages/procedimentos"));
const Indicadores = lazy(() => import("./pages/indicadores"));

function App() {
  return (
    <BrowserRouter>
      <nav aria-label="Navegação principal">
        <NavLink end to="/">Início</NavLink>
        <NavLink to="/pacientes">Pacientes</NavLink>
        <NavLink to="/proSaude">Profissionais</NavLink>
        <NavLink to="/internacoes">Internações</NavLink>
        <NavLink to="/consultas">Consultas</NavLink>
        <NavLink to="/quartos">Quartos</NavLink>
        <NavLink to="/emergencias">Emergências</NavLink>
        <NavLink to="/procedimentos">Procedimentos</NavLink>
        <NavLink to="/indicadores">Indicadores</NavLink>
      </nav>

      <Suspense fallback={<p>Carregando página...</p>}>
        <Routes>
          <Route path="/" element={<Home />} />
          <Route path="/pacientes" element={<Pacientes />} />
          <Route path="/proSaude" element={<ProSaude />} />
          <Route path="/internacoes" element={<Internacoes />} />
          <Route path="/consultas" element={<Consultas />} />
          <Route path="/quartos" element={<Quartos />} />
          <Route path="/emergencias" element={<Emergencias />} />
          <Route path="/procedimentos" element={<Procedimentos />} />
          <Route path="/indicadores" element={<Indicadores />} />
          <Route path="/login" element={<Login />} />
        </Routes>
      </Suspense>
    </BrowserRouter>
  )
}

export default App

