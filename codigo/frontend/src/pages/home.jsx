import { Link } from 'react-router-dom';
import homeStylesheet from "./css/home.css?url";
import imageHome from "../assets/hospital.jpg";
import usePageStyles from "../hooks/usePageStyles";

const atalhos = [
  { rota: "/pacientes", titulo: "Pacientes", texto: "Cadastre e gerencie os pacientes." },
  { rota: "/quartos", titulo: "Quartos", texto: "Veja os quartos disponíveis e ocupados." },
  { rota: "/internacoes", titulo: "Internações", texto: "Acompanhe as internações em andamento." },
  { rota: "/consultas", titulo: "Consultas", texto: "Agende e acompanhe consultas." },
];

export default function Home() {
  usePageStyles(homeStylesheet);

  return (
    <main className="container">
      <section className="home-hero">
        <div className="home-texto">
          <h1>Bem-vindo ao sistema hospitalar</h1>
          <p>
            Gerencie pacientes, internações, quartos e agendamentos em um só lugar.
          </p>
          <Link to="/pacientes" className="btn-novo">Ver pacientes</Link>
        </div>

        <div className="home-imagem">
          {<img src={imageHome} alt="" />}
        </div>
      </section>

      <h2 className="home-subtitulo">Acesso rápido</h2>
      <div className="home-atalhos">
        {atalhos.map((a) => (
          <div className="home-atalho" key={a.titulo}>
            <h3><Link to={a.rota}>{a.titulo}</Link></h3>
            <p>{a.texto}</p>
          </div>
        ))}
      </div>
    </main>
  );
}
