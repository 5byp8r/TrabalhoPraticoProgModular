import { Link } from 'react-router-dom'
import { Pagina } from '../components/Hospital'

export default function Login() {
  return (
    <Pagina titulo="Acesso ao sistema">
      <p>A autenticação está indisponível na versão atual da API.</p>
      <Link to="/">Voltar ao início</Link>
    </Pagina>
  )
}
