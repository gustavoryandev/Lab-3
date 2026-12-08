import React, { useEffect, useState } from 'react';
import { createRoot } from 'react-dom/client';
import { api } from './api';
import './styles.css';

const roles = { ALUNO: 'Aluno', PROFESSOR: 'Professor', SECRETARIA: 'Secretaria' };
const date = value => new Date(value).toLocaleString('pt-BR', { dateStyle: 'short', timeStyle: 'short' });
const labelStatus = { ABERTO: 'Inscrições abertas', ENCERRADO: 'Encerrado', PREVISTA: 'Em formação', ATIVA: 'Confirmada', CANCELADA: 'Cancelada' };
const emptyData = { courses: [], disciplines: [], semesters: [], users: [], billing: [] };
function Icon({ name, ...props }) {
  const paths = {
    grid: <><rect x="3" y="3" width="7" height="7" rx="2"/><rect x="14" y="3" width="7" height="7" rx="2"/><rect x="3" y="14" width="7" height="7" rx="2"/><rect x="14" y="14" width="7" height="7" rx="2"/></>,
    book: <><path d="M12 6c-4-3-7-3-10-2v15c4-1 7 0 10 2 3-2 6-3 10-2V4c-3-1-6-1-10 2Z"/><path d="M12 6v15"/></>,
    people: <><circle cx="9" cy="7" r="4"/><path d="M2 21v-3a7 7 0 0 1 14 0v3M17 4a4 4 0 0 1 0 8m3 9v-3a7 7 0 0 0-2-5"/></>,
    calendar: <><rect x="3" y="5" width="18" height="16" rx="3"/><path d="M7 2v6m10-6v6M3 11h18m-13 4h3m3 0h3"/></>,
    arrow: <path d="m9 5 7 7-7 7"/>,
    check: <path d="m5 12 4 4L20 5"/>,
    logout: <><path d="M9 3H4v18h5m6-14 5 5-5 5M8 12h12"/></>,
    money: <><rect x="2" y="5" width="20" height="14" rx="3"/><circle cx="12" cy="12" r="3"/><path d="M5 12h1m12 0h1"/></>,
    lock: <><rect x="4" y="10" width="16" height="11" rx="3"/><path d="M8 10V6a4 4 0 0 1 8 0v4"/></>,
  };
  return <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.6" strokeLinecap="round" strokeLinejoin="round" aria-hidden="true" {...props}>{paths[name] || paths.book}</svg>;
}
function Field({ label, children, ...props }) {
  return <label className="field"><span>{label}</span>{children || <input {...props}/>}</label>;
}
function Select({ label, options, ...props }) {
  return <Field label={label}><select {...props}><option value="">Selecione</option>{options.map(o => <option key={o.id} value={o.id}>{o.name}</option>)}</select></Field>;
}
function Badge({ value }) { return <span className={'badge ' + value.toLowerCase()}>{labelStatus[value] || value}</span>; }
function Empty({ title = 'Tudo começa por aqui', children }) {
  return <div className="empty"><span className="empty-icon"><Icon name="book" width="30" height="30"/></span><h3>{title}</h3><p>{children || 'Ainda não há informações para exibir.'}</p></div>;
}
function App() {
  const [user, setUser] = useState(null), [initial, setInitial] = useState(true);
  const [data, setData] = useState(emptyData), [page, setPage] = useState('overview');
  const [message, setMessage] = useState(null), [busy, setBusy] = useState(false), [loading, setLoading] = useState(false);
  const [selected, setSelected] = useState(''), [roster, setRoster] = useState(null);
  const [edit, setEdit] = useState(null);
  useEffect(() => {
    api('/auth/me').then(setUser).catch(() => {}).finally(() => setInitial(false));
    const expire = () => { setUser(null); setData(emptyData); };
    window.addEventListener('session-expired', expire);
    return () => window.removeEventListener('session-expired', expire);
  }, []);
  async function load() {
    if (!user) return;
    setLoading(true);
    try {
      const [courses, disciplines, semesters, users, billing] = await Promise.all([
        api('/courses'), api('/disciplines'), api('/semesters'),
        user.role === 'SECRETARIA' ? api('/admin/users') : [], user.role === 'SECRETARIA' ? api('/admin/billing') : [],
      ]);
      setData({ courses, disciplines, semesters, users, billing });
    } catch (e) { setMessage({ error: true, text: e.message }); }
    finally { setLoading(false); }
  }
  useEffect(() => { load(); }, [user]);
  async function act(fn, text = 'Alterações salvas.') {
    setBusy(true); setMessage(null);
    try { await fn(); await load(); setMessage({ text }); return true; }
    catch (e) { setMessage({ error: true, text: e.message }); return false; }
    finally { setBusy(false); }
  }
  function navigate(next) { setPage(next); setEdit(null); setRoster(null); setMessage(null); }
  const courseName = id => data.courses.find(c => c.id === id)?.name || 'Curso não localizado';
  const semesters = data.semesters;
  const semester = semesters.find(s => s.id === selected) || semesters[0];
  const open = semester && semester.status === 'ABERTO' && Date.now() >= Date.parse(semester.opensAt) && Date.now() < Date.parse(semester.closesAt);
  const myChoices = semester?.selections || [];
  const required = myChoices.filter(x => x.choice === 'OBRIGATORIA').length;
  const optional = myChoices.filter(x => x.choice === 'OPTATIVA').length;
  const [choice, setChoice] = useState('OBRIGATORIA');
  if (initial) return <div className="boot">Carregando Campus…</div>;
  if (!user) return <Login onLogin={setUser}/>;
  const admin = user.role === 'SECRETARIA';
  const nav = [
    ['overview', 'grid', 'Visão geral'],
    ['enrollments', 'book', user.role === 'ALUNO' ? 'Minha matrícula' : 'Turmas e currículos'],
    ...(admin ? [['catalog', 'book', 'Catálogo acadêmico'], ['users', 'people', 'Pessoas'], ['curriculum', 'calendar', 'Novo currículo'], ['billing', 'money', 'Cobranças']] : []),
    ['password', 'lock', 'Minha senha'],
  ];
  return <div className="app">
    <aside className="sidebar">
      <a className="brand" href="#" onClick={e => { e.preventDefault(); navigate('overview'); }}><img src="/logo.svg" alt=""/><span>campus<small>GESTÃO ACADÊMICA</small></span></a>
      <div className="workspace-label">ESPAÇO {user.role === 'ALUNO' ? 'DO ALUNO' : user.role === 'PROFESSOR' ? 'DO PROFESSOR' : 'DA SECRETARIA'}</div>
      <nav aria-label="Menu principal">{nav.map(([id, icon, title]) => <button className={page === id ? 'nav active' : 'nav'} key={id} onClick={() => navigate(id)}><Icon name={icon}/>{title}{page === id && <span className="nav-dot"/>}</button>)}<button className="nav mobile-logout" onClick={() => act(async () => { await api('/auth/logout', { method: 'POST' }); setUser(null); setData(emptyData); }, 'Sessão encerrada.')}><Icon name="logout"/>Sair</button></nav>
      <div className="sidebar-note"><span className="spark">✳</span><strong>Seu próximo semestre<br/>começa aqui.</strong><p>Conhecimento que abre<br/>novos caminhos.</p></div>
      <div className="account"><div className="avatar">{user.name.slice(0, 1).toUpperCase()}</div><div><strong>{user.name}</strong><small>{roles[user.role]}</small></div><button className="icon-button" aria-label="Sair" onClick={() => act(async () => { await api('/auth/logout', { method: 'POST' }); setUser(null); setData(emptyData); }, 'Sessão encerrada.')}><Icon name="logout"/></button></div>
    </aside>
    <main>
      <header className="topbar"><span>Universidade <span className="divider">/</span> Portal acadêmico</span><span className="today">{new Date().toLocaleDateString('pt-BR', { day: '2-digit', month: 'long', year: 'numeric' })}<span className="online-dot"/>Sessão ativa</span></header>
      <div className="content">
        <div className="page-heading"><div><div className="eyebrow">CAMPUS · {roles[user.role].toUpperCase()}</div><h1>{page === 'overview' ? 'Olá, ' + user.name.split(' ')[0] + '.' : nav.find(n => n[0] === page)?.[2]}</h1><p>{page === 'overview' ? 'Organize seu semestre. Construa seu próximo passo.' : 'Tudo o que você precisa, em um só lugar.'}</p></div><button className="secondary refresh" disabled={busy || loading} onClick={load}>{loading ? 'Atualizando…' : 'Atualizar dados'}</button></div>
        {message && <div className={'notice ' + (message.error ? 'error' : 'success')} role={message.error ? 'alert' : 'status'}>{message.text}<button aria-label="Fechar aviso" onClick={() => setMessage(null)}>×</button></div>}
        {page === 'overview' && <>
          <section className="hero"><div><span className="hero-label"><span/> UM NOVO CICLO DE POSSIBILIDADES</span><h2>O futuro se constrói<br/>uma disciplina por vez.</h2><p>{admin ? 'Prepare os currículos, acompanhe as turmas e conecte pessoas ao conhecimento.' : user.role === 'PROFESSOR' ? 'Acompanhe suas turmas e conheça os alunos que vão aprender com você.' : 'Explore as disciplinas do seu curso e escolha o que vem a seguir.'}</p><button onClick={() => navigate('enrollments')}> {user.role === 'ALUNO' ? 'Planejar minha matrícula' : 'Explorar turmas'} <Icon name="arrow"/></button></div><div className="hero-art" aria-hidden="true"><div className="orbit one"/><div className="orbit two"/><span className="art-star">✳</span><div className="art-book"><div/><div/></div><span className="art-caption">APRENDER. EVOLUIR. TRANSFORMAR.</span></div></section>
          <section className="stats">
            {(admin ? [['Cursos', data.courses.length, 'Percursos de formação', 'book'], ['Pessoas', data.users.length, 'Nossa comunidade acadêmica', 'people'], ['Currículos', semesters.length, 'Semestres organizados', 'calendar']] :
              user.role === 'ALUNO' ? [['Obrigatórias', required + ' / 4', 'Primeiras opções no semestre', 'book'], ['Optativas', optional + ' / 2', 'Espaço para novas descobertas', 'grid'], ['Disciplinas', semester?.offerings.length || 0, 'Ofertas no currículo selecionado', 'calendar']] :
                [['Semestres', semesters.length, 'Currículos disponíveis', 'calendar'], ['Minhas turmas', semesters.reduce((n, s) => n + s.offerings.length, 0), 'Disciplinas sob sua orientação', 'book'], ['Inscrições', semesters.reduce((n, s) => n + s.offerings.reduce((a, o) => a + o.count, 0), 0), 'Alunos nas suas turmas', 'people']])
              .map(([title, value, hint, icon]) => <div className="stat" key={title}><div><span>{title}</span><strong>{value}</strong><small>{hint}</small></div><span className="stat-icon"><Icon name={icon}/></span></div>)}
          </section>
          <div className="section-title"><h2>Seus semestres</h2><span>DA ORGANIZAÇÃO À CONQUISTA</span></div>
          {!semesters.length ? <Empty title="Um semestre cheio de possibilidades">{admin ? 'Comece cadastrando cursos, pessoas e disciplinas. Depois, publique um currículo.' : 'A secretaria ainda não disponibilizou um currículo para você.'}</Empty> :
            <div className="semester-grid">{semesters.map(s => <button className="semester-card" key={s.id} onClick={() => { setSelected(s.id); navigate('enrollments'); }}><div><span className="semester-icon"><Icon name="calendar"/></span><Badge value={s.status}/></div><h3>{s.name}</h3><p>{courseName(s.courseId)}</p><footer><span>{s.offerings.length} disciplinas · até {date(s.closesAt)}</span><Icon name="arrow"/></footer></button>)}</div>}
          <div className="info-strip"><Icon name="lock"/><p><strong>Seu acesso, seu espaço.</strong> As informações são exibidas de acordo com seu perfil acadêmico.</p></div>
        </>}
        {page === 'enrollments' && <>
          <div className="toolbar"><Field label="Currículo"><select value={semester?.id || ''} onChange={e => { setSelected(e.target.value); setRoster(null); }}>{semesters.map(s => <option key={s.id} value={s.id}>{s.name} · {courseName(s.courseId)}</option>)}</select></Field>{semester && <div><Badge value={semester.status}/><p className="muted">De {date(semester.opensAt)} até {date(semester.closesAt)}</p></div>}</div>
          {user.role === 'ALUNO' && semester && <div className="enrollment-summary"><div><strong>{required}/4</strong> obrigatórias <span>·</span> <strong>{optional}/2</strong> optativas</div><Field label="Tipo da próxima matrícula"><select value={choice} onChange={e => setChoice(e.target.value)}><option value="OBRIGATORIA">1ª opção · Obrigatória</option><option value="OPTATIVA">Alternativa · Optativa</option></select></Field></div>}
          {semester && !open && <div className="notice">As matrículas e os cancelamentos estão fechados para este currículo.</div>}
          {!semester ? <Empty title="Nenhum currículo disponível"/> : !semester.offerings.length ? <Empty title="Nenhuma turma atribuída a você"/> :
            <div className="offering-grid">{semester.offerings.map(o => {
              const mine = myChoices.find(x => x.offeringId === o.id);
              return <article className={'offering-card ' + (mine ? 'chosen' : '')} key={o.id}>
                <div className="card-top"><span className="subject-icon"><Icon name="book"/></span><Badge value={o.status}/></div>
                <span className="credits">{o.credits} CRÉDITOS</span><h3>{o.name}</h3><p className="professor">Prof. {o.professorName}</p>
                <div className="capacity"><div><span>{o.count} de 60 vagas preenchidas</span><strong>{60 - o.count} livres</strong></div><progress value={o.count} max="60"/></div>
                {user.role === 'ALUNO' ? <div className="card-action">{mine ? <><span className="enrolled"><Icon name="check"/>{mine.choice === 'OBRIGATORIA' ? 'Obrigatória' : 'Optativa'}</span><button className="text-button danger" disabled={busy || !open || o.status === 'CANCELADA'} onClick={() => act(() => api('/semesters/' + semester.id + '/enrollments/' + o.id, { method: 'DELETE' }), 'Matrícula cancelada. A cobrança será atualizada.')}>Cancelar</button></> : <button className="primary full" disabled={busy || !open || o.count >= 60 || o.status === 'CANCELADA' || (choice === 'OBRIGATORIA' ? required >= 4 : optional >= 2)} onClick={() => act(() => api('/semesters/' + semester.id + '/enrollments', { method: 'POST', body: { offeringId: o.id, choice } }), 'Matrícula realizada! A notificação de cobrança foi registrada.')}>{o.count >= 60 ? 'Turma lotada' : 'Matricular nesta disciplina'}<Icon name="arrow"/></button>}</div> :
                  <button className="secondary full" disabled={busy} onClick={() => act(async () => { const students = await api('/semesters/' + semester.id + '/offerings/' + o.id + '/students'); setRoster({ name: o.name, students }); }, 'Lista de alunos carregada.')}>Ver alunos <Icon name="people"/></button>}
              </article>;
            })}</div>}
          {admin && semester?.status === 'ABERTO' && <div className="close-panel"><div><h3>Encerrar período de matrículas</h3><p>Turmas com menos de 3 alunos serão canceladas. Esta ação encerra as inscrições imediatamente.</p></div><button className="danger-button" disabled={busy} onClick={() => { if (window.confirm('Encerrar definitivamente este período? Turmas com menos de 3 inscritos serão canceladas.')) act(() => api('/admin/semesters/' + semester.id + '/close', { method: 'POST' }), 'Período encerrado. Situação das turmas e cobranças atualizada.'); }}>Encerrar período</button></div>}
          {roster && <section className="panel roster"><div className="section-title"><h2>Alunos · {roster.name}</h2><button className="text-button" onClick={() => setRoster(null)}>Fechar</button></div>{!roster.students.length ? <p className="muted">Nenhum aluno matriculado nesta turma.</p> : <div className="table-wrap"><table><thead><tr><th>Aluno</th><th>Usuário</th><th>Opção</th></tr></thead><tbody>{roster.students.map(s => <tr key={s.id}><td>{s.name}</td><td>{s.username}</td><td>{s.choice === 'OBRIGATORIA' ? 'Obrigatória' : 'Optativa'}</td></tr>)}</tbody></table></div>}</section>}
        </>}
        {page === 'catalog' && <Catalog data={data} edit={edit} setEdit={setEdit} busy={busy} act={act} courseName={courseName}/>}
        {page === 'users' && <People data={data} edit={edit} setEdit={setEdit} busy={busy} act={act} courseName={courseName}/>}
        {page === 'curriculum' && <Curriculum data={data} busy={busy} act={act} onCreated={() => navigate('enrollments')}/>}
        {page === 'billing' && <section className="panel"><h2>Notificações de cobrança</h2><p className="muted">Cada evento contém a seleção atualizada do aluno. Sem BILLING_URL configurada, os eventos permanecem pendentes.</p>{!data.billing.length ? <Empty title="Nenhuma notificação por enquanto"/> : <div className="table-wrap"><table><thead><tr><th>Aluno</th><th>Evento</th><th>Disciplinas</th><th>Entrega</th><th>Tentativas</th><th>Data</th></tr></thead><tbody>{data.billing.map(e => <tr key={e.id}><td>{data.users.find(u => u.id === e.studentId)?.name || e.studentId}<small className="event-id" title={e.id}>{e.id.slice(0, 8)}</small></td><td>{e.reason}</td><td>{e.items.length}</td><td><Badge value={e.status}/>{e.lastError && <small className="delivery-error">{e.lastError}</small>}</td><td>{e.attempts}</td><td>{date(e.createdAt)}</td></tr>)}</tbody></table></div>}</section>}
        {page === 'password' && <section className="panel narrow"><h2>Atualizar senha</h2><p className="muted">Use pelo menos 10 caracteres.</p><form onSubmit={async e => { e.preventDefault(); const f = e.currentTarget; const b = Object.fromEntries(new FormData(f)); if (await act(() => api('/auth/password', { method: 'PUT', body: b }), 'Senha atualizada.')) f.reset(); }}><Field label="Senha atual" type="password" name="currentPassword" required autoComplete="current-password"/><Field label="Nova senha" type="password" name="newPassword" minLength="10" maxLength="72" required autoComplete="new-password"/><button className="primary" disabled={busy}>Salvar nova senha</button></form></section>}
        <footer className="footer"><span>campus <span>·</span> Sistema de Matrículas</span><span>Laboratório 03 · DIAW</span></footer>
      </div>
    </main>
  </div>;
}
function Login({ onLogin }) {
  const [error, setError] = useState(''), [busy, setBusy] = useState(false);
  return <div className="login-page"><section className="login-story"><a className="brand" href="#"><img src="/logo.svg" alt=""/><span>campus<small>GESTÃO ACADÊMICA</small></span></a><div><span className="hero-label">SEU CONHECIMENTO. SEU CAMINHO.</span><h1>Grandes jornadas<br/>começam com<br/><em>novas escolhas.</em></h1><p>Um espaço para planejar, aprender e transformar o seu futuro.</p><div className="login-lines" aria-hidden="true">✳</div></div><small>LABORATÓRIO 03 · SISTEMA DE MATRÍCULAS</small></section><section className="login-form"><div className="login-box"><span className="eyebrow">BEM-VINDO AO CAMPUS</span><h2>Seu próximo passo<br/>começa aqui.</h2><p>Entre com seu usuário e senha para acessar o portal.</p>{error && <div role="alert" className="notice error">{error}</div>}<form onSubmit={async e => { e.preventDefault(); setBusy(true); setError(''); const f = new FormData(e.currentTarget); try { await api('/auth/login', { method: 'POST', body: new URLSearchParams(f) }); onLogin(await api('/auth/me')); } catch (err) { setError(err.message); } finally { setBusy(false); } }}><Field label="Usuário" name="username" autoComplete="username" placeholder="Seu usuário acadêmico" required autoFocus/><Field label="Senha" type="password" name="password" autoComplete="current-password" placeholder="Sua senha de acesso" required/><button className="primary full" disabled={busy}>{busy ? 'Entrando…' : 'Acessar meu espaço'}<Icon name="arrow"/></button></form><div className="login-help"><Icon name="lock"/><span>Precisa de acesso ou esqueceu sua senha?<br/>Entre em contato com a secretaria acadêmica.</span></div></div><small className="login-foot">Feito para conectar pessoas ao conhecimento.</small></section></div>;
}
function Catalog({ data, edit, setEdit, busy, act, courseName }) {
  return <div className="catalog-columns">{['course', 'discipline'].map(kind => {
    const isCourse = kind === 'course', current = edit?.kind === kind ? edit.item : null;
    const items = isCourse ? data.courses : data.disciplines;
    return <section className="panel" key={kind}><h2>{isCourse ? 'Cursos' : 'Disciplinas'}</h2><p className="muted">{isCourse ? 'Os percursos da sua universidade.' : 'Conhecimento que compõe cada curso.'}</p><form key={current?.id || kind} onSubmit={async e => { e.preventDefault(); const f = e.currentTarget; const b = Object.fromEntries(new FormData(f)); b.credits = Number(b.credits); if (await act(() => api('/admin/' + (isCourse ? 'courses' : 'disciplines') + (current ? '/' + current.id : ''), { method: current ? 'PUT' : 'POST', body: b }))) { f.reset(); setEdit(null); } }}><Field label="Nome" name="name" defaultValue={current?.name} maxLength="120" required/><Field label="Créditos" name="credits" type="number" min="1" max={isCourse ? '1000' : '100'} defaultValue={current?.credits} required/>{!isCourse && <Select label="Curso" name="courseId" options={data.courses} defaultValue={current?.courseId} required/>}<div className="button-row"><button disabled={busy} className="primary">{current ? 'Salvar edição' : 'Cadastrar'}</button>{current && <button type="button" className="secondary" onClick={() => setEdit(null)}>Cancelar</button>}</div></form><div className="record-list">{items.map(item => <div className="record" key={item.id}><div><strong>{item.name}</strong><small>{item.credits} créditos{!isCourse && ' · ' + courseName(item.courseId)}</small></div><div className="record-actions"><button className="text-button" onClick={() => setEdit({ kind, item })}>Editar</button><button className="text-button danger" disabled={busy} onClick={() => { if (window.confirm('Excluir ' + item.name + '? Registros com vínculos serão preservados.')) act(() => api('/admin/' + (isCourse ? 'courses' : 'disciplines') + '/' + item.id, { method: 'DELETE' })); }}>Excluir</button></div></div>)}</div>{!items.length && <p className="muted">Nenhum registro cadastrado.</p>}</section>;
  })}</div>;
}
function People({ data, edit, setEdit, busy, act, courseName }) {
  const [role, setRole] = useState('ALUNO');
  const current = edit?.kind === 'user' ? edit.item : null;
  const selectedRole = current?.role || role;
  return <div className="people-layout"><section className="panel"><h2>{current ? 'Editar pessoa' : 'Nova pessoa'}</h2><p className="muted">Os acessos são gerenciados pela secretaria.</p><form key={current?.id || 'new'} onSubmit={async e => { e.preventDefault(); const f = e.currentTarget; const b = Object.fromEntries(new FormData(f)); if (!current) b.role = role; if (await act(() => api('/admin/users' + (current ? '/' + current.id : ''), { method: current ? 'PUT' : 'POST', body: b }))) { setEdit(null); f.reset(); setRole('ALUNO'); } }}><Field label="Nome completo" name="name" maxLength="120" defaultValue={current?.name} required/>{!current && <><Field label="Usuário" name="username" required pattern="[a-zA-Z0-9._@-]{3,80}" minLength="3" maxLength="80" autoComplete="off"/><Field label="Perfil"><select value={role} onChange={e => setRole(e.target.value)}>{Object.entries(roles).map(([key, name]) => <option key={key} value={key}>{name}</option>)}</select></Field></>}{selectedRole === 'ALUNO' && <Select label="Curso" name="courseId" options={data.courses} defaultValue={current?.courseId} required/>}<Field label={current ? 'Nova senha (opcional)' : 'Senha inicial'} name="password" type="password" minLength="10" maxLength="72" required={!current} autoComplete="new-password"/><div className="button-row"><button className="primary" disabled={busy}>{current ? 'Salvar alterações' : 'Criar acesso'}</button>{current && <button type="button" className="secondary" onClick={() => setEdit(null)}>Cancelar</button>}</div></form></section><section className="panel"><h2>Comunidade acadêmica</h2><div className="record-list">{data.users.map(u => <div className="record" key={u.id}><div><strong>{u.name}</strong><small>{roles[u.role]} · {u.username}</small>{u.courseId && <small>{courseName(u.courseId)}</small>}</div><button className="text-button" onClick={() => setEdit({ kind: 'user', item: u })}>Editar</button></div>)}</div></section></div>;
}
function Curriculum({ data, busy, act, onCreated }) {
  const [course, setCourse] = useState(''), [offers, setOffers] = useState({});
  const professors = data.users.filter(u => u.role === 'PROFESSOR');
  const disciplines = data.disciplines.filter(d => d.courseId === course);
  const chosen = Object.entries(offers).filter(([, value]) => value);
  return <section className="panel"><h2>Desenhe o próximo semestre</h2><p className="muted">Escolha o curso, defina o período e atribua um professor a cada disciplina que será ofertada.</p><form onSubmit={async e => { e.preventDefault(); const b = Object.fromEntries(new FormData(e.currentTarget)); b.opensAt = new Date(b.opensAt).toISOString(); b.closesAt = new Date(b.closesAt).toISOString(); b.offerings = chosen.map(([disciplineId, professorId]) => ({ disciplineId, professorId })); if (await act(() => api('/admin/semesters', { method: 'POST', body: b }), 'Currículo publicado.')) onCreated(); }}><div className="form-grid"><Field label="Nome do semestre" name="name" placeholder="Ex.: 2027 / 1" maxLength="80" required/><Select label="Curso" name="courseId" options={data.courses} value={course} onChange={e => { setCourse(e.target.value); setOffers({}); }} required/><Field label="Início das matrículas" type="datetime-local" name="opensAt" required/><Field label="Fim das matrículas" type="datetime-local" name="closesAt" required/></div><div className="section-title"><h3>Disciplinas do currículo</h3><span>{chosen.length} SELECIONADAS</span></div><p className="muted">Selecione um professor para incluir a disciplina. “Não ofertar” a mantém fora do currículo.</p>{!disciplines.length ? <Empty title="Selecione um curso com disciplinas"/> : disciplines.map(d => <div className="curriculum-row" key={d.id}><div><strong>{d.name}</strong><small>{d.credits} créditos</small></div><Field label="Professor responsável"><select value={offers[d.id] || ''} onChange={e => setOffers({ ...offers, [d.id]: e.target.value })}><option value="">Não ofertar</option>{professors.map(p => <option key={p.id} value={p.id}>{p.name}</option>)}</select></Field></div>)}{!professors.length && <p className="notice">Cadastre ao menos um professor em Pessoas.</p>}<button className="primary" disabled={busy || !chosen.length}>Publicar currículo<Icon name="arrow"/></button></form></section>;
}
createRoot(document.getElementById('root')).render(<App/>);