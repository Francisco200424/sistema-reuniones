import { useEffect, useState } from 'react';
import api from './api';
import AdminPanel from './AdminPanel';

export default function App() {
  const [usuario, setUsuario] = useState(null);
  const [cargando, setCargando] = useState(true);
  const [vista, setVista] = useState('reuniones');

  const [correo, setCorreo] = useState('');
  const [password, setPassword] = useState('');
  const [errorLogin, setErrorLogin] = useState('');

  const [reuniones, setReuniones] = useState([]);
  const [solicitudes, setSolicitudes] = useState([]);
  const [catalogos, setCatalogos] = useState({ maestros: [], asignaturas: [], disponibilidades: [] });
  const [alerta, setAlerta] = useState({ texto: '', tipo: '' });

  const [formAgendar, setFormAgendar] = useState({ maestroId: '', asignaturaId: '', fecha: '', motivo: '' });
  const [formDisp, setFormDisp] = useState({ diaSemana: 'Lunes', horaInicio: '08:00', horaFin: '12:00' });
  const [aulas, setAulas] = useState({});
  const [evaluaciones, setEvaluaciones] = useState({});

  const cargarDatos = async () => {
    try {
      const [resReu, resCat] = await Promise.all([
        api.get('/api/reuniones'),
        api.get('/api/catalogos')
      ]);
      setReuniones(Array.isArray(resReu.data?.reuniones) ? resReu.data.reuniones : []);
      setSolicitudes(Array.isArray(resReu.data?.solicitudes) ? resReu.data.solicitudes : []);
      setCatalogos({
        maestros: Array.isArray(resCat.data?.maestros) ? resCat.data.maestros : [],
        asignaturas: Array.isArray(resCat.data?.asignaturas) ? resCat.data.asignaturas : [],
        disponibilidades: Array.isArray(resCat.data?.disponibilidades) ? resCat.data.disponibilidades : []
      });
    } catch (err) {
      setAlerta({ texto: 'Error al cargar datos del servidor: ' + (err.response?.status || err.message), tipo: 'danger' });
    }
  };

  const verificarSesion = async () => {
    try {
      const res = await api.get('/api/me');
      if (res.data && res.data.rol) {
        setUsuario(res.data);
        if (res.data.rol !== 'ADMIN') {
          await cargarDatos();
        }
      } else {
        setUsuario(null);
      }
    } catch {
      setUsuario(null);
    } finally {
      setCargando(false);
    }
  };

  useEffect(() => { verificarSesion(); }, []);

  const handleLogin = async (e) => {
    e.preventDefault();
    setErrorLogin('');
    try {
      const params = new URLSearchParams();
      params.append('username', correo);
      params.append('password', password);
      await api.post('/login', params);
      await verificarSesion();
    } catch {
      setPassword('');
      setErrorLogin('Correo o contraseña incorrectos.');
    }
  };

  const handleLogout = async () => {
    try {
      await api.post('/logout');
    } catch {
      // Ignoramos si la sesión ya expiró
    }
    setCorreo('');
    setPassword('');
    setErrorLogin('');
    setAlerta({ texto: '', tipo: '' });
    setVista('reuniones');
    setUsuario(null);
  };

  const obtenerFechaMinima = () => {
    const ahora = new Date();
    ahora.setMinutes(ahora.getMinutes() - ahora.getTimezoneOffset() + 15);
    return ahora.toISOString().slice(0, 16);
  };

  const agendarReunion = async (e) => {
    e.preventDefault();
    setAlerta({ texto: '', tipo: '' });

    if (formAgendar.motivo.trim().length < 10) {
      setAlerta({ texto: 'El motivo debe tener al menos 10 caracteres.', tipo: 'danger' });
      return;
    }

    const fechaSel = new Date(formAgendar.fecha);
    if (fechaSel <= new Date()) {
      setAlerta({ texto: 'No puedes agendar una reunión en una fecha u hora pasada.', tipo: 'danger' });
      return;
    }

    const diasSemana = ['Domingo', 'Lunes', 'Martes', 'Miércoles', 'Jueves', 'Viernes', 'Sábado'];
    const diaNombre = diasSemana[fechaSel.getDay()];
    const minutosPropuestos = fechaSel.getHours() * 60 + fechaSel.getMinutes();

    const normalizar = (txt) => txt.normalize('NFD').replace(/[\u0300-\u036f]/g, '').toLowerCase();

    const bloquesMaestro = (catalogos?.disponibilidades || []).filter(
      d => String(d.maestroId) === String(formAgendar.maestroId) && normalizar(d.diaSemana) === normalizar(diaNombre)
    );

    const cumpleMargen30Min = bloquesMaestro.some(b => {
      const [hIni, mIni] = b.horaInicio.split(':').map(Number);
      const [hFin, mFin] = b.horaFin.split(':').map(Number);
      const minInicio = hIni * 60 + mIni;
      const minFin = hFin * 60 + mFin;
      return minutosPropuestos >= minInicio && minutosPropuestos <= (minFin - 30);
    });

    if (!cumpleMargen30Min) {
      setAlerta({
        texto: `La reunión debe agendarse dentro del horario del maestro (${diaNombre}) y al menos 30 minutos antes de que finalice su disponibilidad.`,
        tipo: 'danger'
      });
      return;
    }

    try {
      await api.post('/api/reuniones/agendar', formAgendar);
      setFormAgendar({ maestroId: '', asignaturaId: '', fecha: '', motivo: '' });
      setAlerta({ texto: 'Solicitud enviada correctamente.', tipo: 'success' });
      await cargarDatos();
      setVista('reuniones');
    } catch (err) {
      setAlerta({ texto: err.response?.data?.error || 'Error al agendar', tipo: 'danger' });
    }
  };

  const guardarDisponibilidad = async (e) => {
    e.preventDefault();
    setAlerta({ texto: '', tipo: '' });

    if (formDisp.horaInicio >= formDisp.horaFin) {
      setAlerta({ texto: 'La hora de inicio debe ser anterior a la hora de fin.', tipo: 'danger' });
      return;
    }

    try {
      await api.post('/api/disponibilidad', formDisp);
      setAlerta({ texto: 'Horario de disponibilidad agregado.', tipo: 'success' });
      await cargarDatos();
    } catch (err) {
      setAlerta({ texto: err.response?.data?.error || 'Error al guardar horario', tipo: 'danger' });
    }
  };

  const eliminarDisponibilidad = async (id) => {
    try {
      await api.delete(`/api/disponibilidad/${id}`);
      setAlerta({ texto: 'Horario eliminado.', tipo: 'info' });
      await cargarDatos();
    } catch (err) {
      setAlerta({ texto: err.response?.data?.error || 'No se pudo eliminar', tipo: 'danger' });
    }
  };

  const procesarSolicitud = async (id, estado) => {
    const aulaTexto = (aulas[id] || '').trim();
    if (estado === 'ACEPTADA' && !aulaTexto) {
      setAlerta({ texto: 'Debes escribir un aula o enlace antes de aceptar la solicitud.', tipo: 'danger' });
      return;
    }
    try {
      await api.post(`/api/solicitudes/${id}/procesar`, {
        estado,
        aula: aulaTexto
      });
      setAlerta({ texto: `Solicitud ${estado.toLowerCase()}.`, tipo: 'info' });
      await cargarDatos();
    } catch (err) {
      setAlerta({ texto: err.response?.data?.error || 'Error al procesar solicitud.', tipo: 'danger' });
    }
  };

  const evaluarReunion = async (e, id) => {
    e.preventDefault();
    const actual = evaluaciones[id] || {};
    const payload = {
      puntuacion: actual.puntuacion || 5,
      comentario: actual.comentario || ''
    };
    try {
      await api.post(`/api/reuniones/${id}/evaluar`, payload);
      setAlerta({ texto: 'Reunión evaluada y concluida.', tipo: 'success' });
      await cargarDatos();
    } catch (err) {
      setAlerta({ texto: err.response?.data?.error || 'No se pudo enviar la evaluación.', tipo: 'danger' });
    }
  };

  const cancelarReunion = async (id) => {
    try {
      await api.post(`/api/reuniones/${id}/cancelar`);
      setAlerta({ texto: 'Reunión cancelada.', tipo: 'warning' });
      await cargarDatos();
    } catch (err) {
      setAlerta({ texto: err.response?.data?.error || 'Error al cancelar reunión.', tipo: 'danger' });
    }
  };

  const obtenerColorEstado = (estado) => {
    const est = (estado || '').toString().trim().toUpperCase();
    if (['APROBADA', 'ACEPTADA'].includes(est)) {
      return 'bg-success'; // Verde
    }
    if (['PROGRAMADA', 'CONFIRMADA'].includes(est)) {
      return 'bg-primary'; // Azul
    }
    if (est === 'PENDIENTE') {
      return 'bg-warning text-dark'; // Amarillo
    }
    if (['RECHAZADA', 'CANCELADA'].includes(est)) {
      return 'bg-danger'; // Rojo
    }
    return 'bg-secondary'; // Gris (ej. CONCLUIDA)
  };

  if (cargando) return <div className="container mt-5 text-center">Cargando...</div>;

  if (!usuario) {
    return (
      <div className="bg-light min-vh-100 d-flex align-items-center justify-content-center">
        <div className="card shadow p-4" style={{ width: '100%', maxWidth: '400px' }}>
          <h3 className="text-center mb-4">Sistema de Reuniones</h3>
          {errorLogin && <div className="alert alert-danger">{errorLogin}</div>}
          <form onSubmit={handleLogin} autoComplete="off">
            <div className="mb-3">
              <label className="form-label">Correo Institucional</label>
              <input type="email" className="form-control" required autoComplete="off" value={correo} onChange={e => setCorreo(e.target.value)} />
            </div>
            <div className="mb-3">
              <label className="form-label">Contraseña</label>
              <input type="password" className="form-control" required autoComplete="off" value={password} onChange={e => setPassword(e.target.value)} />
            </div>
            <button type="submit" className="btn btn-primary w-100">Iniciar Sesión</button>
          </form>
        </div>
      </div>
    );
  }

  const listaReuniones = reuniones || [];
  const listaSolicitudes = solicitudes || [];
  const listaMaestros = catalogos?.maestros || [];
  const listaAsignaturas = catalogos?.asignaturas || [];
  const listaDisponibilidades = catalogos?.disponibilidades || [];

  return (
    <div className="bg-light min-vh-100 pb-5">
      <nav className="navbar navbar-dark bg-dark px-4 mb-4">
        <span className="navbar-brand">
          Sistema de Reuniones | <small className="text-info">{usuario.nombre} ({usuario.rol})</small>
        </span>
        <div className="d-flex gap-2">
          {usuario.rol !== 'ADMIN' && (
            <>
              <button className={`btn btn-sm ${vista === 'reuniones' ? 'btn-primary' : 'btn-outline-light'}`}
                onClick={() => setVista('reuniones')}>Mis Reuniones y Solicitudes</button>
              {usuario.rol === 'ALUMNO' && (
                <button className={`btn btn-sm ${vista === 'agendar' ? 'btn-primary' : 'btn-outline-light'}`}
                  onClick={() => setVista('agendar')}>+ Solicitar Reunión</button>
              )}
              {usuario.rol === 'MAESTRO' && (
                <button className={`btn btn-sm ${vista === 'disponibilidad' ? 'btn-primary' : 'btn-outline-light'}`}
                  onClick={() => setVista('disponibilidad')}>+ Mi Disponibilidad</button>
              )}
            </>
          )}
          <button className="btn btn-outline-danger btn-sm" onClick={handleLogout}>Cerrar Sesión</button>
        </div>
      </nav>

      <div className="container">
        {alerta.texto && <div className={`alert alert-${alerta.tipo}`}>{alerta.texto}</div>}

        {usuario.rol === 'ADMIN' ? (
          <AdminPanel usuarioActual={usuario} />
        ) : vista === 'agendar' ? (
          <div className="row g-4">
            <div className="col-md-6">
              <div className="card shadow-sm p-4">
                <h4 className="mb-3">Solicitar Nueva Reunión</h4>
                <form onSubmit={agendarReunion}>
                  <div className="mb-3">
                    <label className="form-label">Maestro</label>
                    <select className="form-select" required value={formAgendar.maestroId}
                      onChange={e => setFormAgendar({ ...formAgendar, maestroId: e.target.value })}>
                      <option value="">Selecciona un maestro...</option>
                      {listaMaestros.map(m => <option key={m.id} value={m.id}>{m.nombre}</option>)}
                    </select>
                  </div>
                  <div className="mb-3">
                    <label className="form-label">Asignatura</label>
                    <select className="form-select" required value={formAgendar.asignaturaId}
                      onChange={e => setFormAgendar({ ...formAgendar, asignaturaId: e.target.value })}>
                      <option value="">Selecciona una asignatura...</option>
                      {listaAsignaturas.map(a => <option key={a.id} value={a.id}>{a.nombre}</option>)}
                    </select>
                  </div>
                  <div className="mb-3">
                    <label className="form-label">Fecha y Hora</label>
                    <input type="datetime-local" className="form-control" required
                      min={obtenerFechaMinima()}
                      value={formAgendar.fecha}
                      onChange={e => setFormAgendar({ ...formAgendar, fecha: e.target.value })} />
                  </div>
                  <div className="mb-3">
                    <label className="form-label">Motivo (mín. 10 caracteres)</label>
                    <textarea className="form-control" rows="3" required minLength={10}
                      value={formAgendar.motivo}
                      onChange={e => setFormAgendar({ ...formAgendar, motivo: e.target.value })} />
                  </div>
                  <button type="submit" className="btn btn-primary w-100">Enviar Solicitud</button>
                </form>
              </div>
            </div>

            <div className="col-md-6">
              <div className="card shadow-sm p-4">
                <h4 className="mb-3">Horarios Disponibles de Maestros</h4>
                <table className="table table-sm">
                  <thead><tr><th>Maestro</th><th>Día</th><th>Horario</th></tr></thead>
                  <tbody>
                    {listaDisponibilidades.map(d => (
                      <tr key={d.id}>
                        <td>{d.maestroNombre}</td>
                        <td>{d.diaSemana}</td>
                        <td>{d.horaInicio} - {d.horaFin}</td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            </div>
          </div>
        ) : vista === 'disponibilidad' ? (
          <div className="row g-4">
            <div className="col-md-5">
              <div className="card shadow-sm p-4">
                <h4 className="mb-3">Registrar Horario de Atención</h4>
                <form onSubmit={guardarDisponibilidad}>
                  <div className="mb-3">
                    <label className="form-label">Día de la semana</label>
                    <select className="form-select" value={formDisp.diaSemana}
                      onChange={e => setFormDisp({ ...formDisp, diaSemana: e.target.value })}>
                      {['Lunes', 'Martes', 'Miércoles', 'Jueves', 'Viernes'].map(d => <option key={d} value={d}>{d}</option>)}
                    </select>
                  </div>
                  <div className="mb-3">
                    <label className="form-label">Hora Inicio</label>
                    <input type="time" className="form-control" required value={formDisp.horaInicio}
                      onChange={e => setFormDisp({ ...formDisp, horaInicio: e.target.value })} />
                  </div>
                  <div className="mb-3">
                    <label className="form-label">Hora Fin</label>
                    <input type="time" className="form-control" required value={formDisp.horaFin}
                      onChange={e => setFormDisp({ ...formDisp, horaFin: e.target.value })} />
                  </div>
                  <button type="submit" className="btn btn-primary w-100">Guardar Horario</button>
                </form>
              </div>
            </div>

            <div className="col-md-7">
              <div className="card shadow-sm p-4">
                <h4 className="mb-3">Mis Horarios Registrados</h4>
                <table className="table table-sm align-middle">
                  <thead><tr><th>Día</th><th>Horario</th><th>Acción</th></tr></thead>
                  <tbody>
                    {listaDisponibilidades
                      .filter(d => d.maestroNombre === usuario.nombre)
                      .map(d => (
                        <tr key={d.id}>
                          <td>{d.diaSemana}</td>
                          <td>{d.horaInicio} - {d.horaFin}</td>
                          <td>
                            <button onClick={() => eliminarDisponibilidad(d.id)} className="btn btn-sm btn-outline-danger">Eliminar</button>
                          </td>
                        </tr>
                      ))}
                  </tbody>
                </table>
              </div>
            </div>
          </div>
        ) : (
          <>
            <div className="card shadow-sm p-4 mb-4">
              <h4 className="mb-3">Reuniones Programadas</h4>
              <table className="table table-hover align-middle">
                <thead className="table-light">
                  <tr>
                    <th>{usuario.rol === 'MAESTRO' ? 'Alumno' : 'Maestro'}</th>
                    <th>Asignatura</th>
                    <th>Fecha</th>
                    <th>Lugar/Enlace</th>
                    <th>Estado</th>
                    <th>Acciones / Evaluación</th>
                  </tr>
                </thead>
                <tbody>
                  {listaReuniones.length === 0 && <tr><td colSpan="6" className="text-center text-muted">No hay reuniones programadas.</td></tr>}
                  {listaReuniones.map(r => (
                    <tr key={r.id}>
                      <td>{usuario.rol === 'MAESTRO' ? r.alumno : r.maestro}</td>
                      <td>{r.asignatura}</td>
                      <td>{r.fecha ? r.fecha.replace('T', ' ') : ''}</td>
                      <td>{r.aulaEnlace}</td>
                      <td>
                        <span className={`badge ${obtenerColorEstado(r.estado)}`}>
                          {r.estado}
                        </span>
                      </td>
                      <td>
                        {r.estado === 'PROGRAMADA' && (
                          <div className="d-flex flex-column gap-2">
                            {usuario.rol === 'ALUMNO' && (
                              <form onSubmit={(e) => evaluarReunion(e, r.id)} className="d-flex gap-1">
                                <select className="form-select form-select-sm" style={{ width: '70px' }}
                                  onChange={e => setEvaluaciones({ ...evaluaciones, [r.id]: { ...evaluaciones[r.id], puntuacion: e.target.value } })}>
                                  {[5, 4, 3, 2, 1].map(n => <option key={n} value={n}>{n}★</option>)}
                                </select>
                                <input type="text" className="form-control form-control-sm" placeholder="Comentario" required
                                  onChange={e => setEvaluaciones({ ...evaluaciones, [r.id]: { ...evaluaciones[r.id], comentario: e.target.value } })} />
                                <button type="submit" className="btn btn-sm btn-success">Evaluar</button>
                              </form>
                            )}
                            <button onClick={() => cancelarReunion(r.id)} className="btn btn-sm btn-outline-danger">Cancelar</button>
                          </div>
                        )}
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>

            <div className="card shadow-sm p-4">
              <h4 className="mb-3">Buzón de Solicitudes</h4>
              <table className="table table-hover align-middle">
                <thead className="table-light">
                  <tr>
                    <th>Asignatura</th>
                    <th>{usuario.rol === 'MAESTRO' ? 'Alumno' : 'Maestro'}</th>
                    <th>Fecha Propuesta</th>
                    <th>Motivo</th>
                    <th>Estado</th>
                    <th>Acciones</th>
                  </tr>
                </thead>
                <tbody>
                  {listaSolicitudes.length === 0 && <tr><td colSpan="6" className="text-center text-muted">No hay solicitudes.</td></tr>}
                  {listaSolicitudes.map(s => (
                    <tr key={s.id}>
                      <td>{s.asignatura}</td>
                      <td>{usuario.rol === 'MAESTRO' ? s.alumno : s.maestro}</td>
                      <td>{s.fechaPropuesta ? s.fechaPropuesta.replace('T', ' ') : ''}</td>
                      <td>{s.motivo}</td>
                      <td>
                        <span className={`badge ${obtenerColorEstado(s.estado)}`}>
                          {s.estado}
                        </span>
                      </td>
                      <td>
                        {usuario.rol === 'MAESTRO' && s.estado === 'PENDIENTE' && (
                          <div className="d-flex gap-1">
                            <input type="text" className="form-control form-control-sm" placeholder="Aula o enlace"
                              value={aulas[s.id] || ''} onChange={e => setAulas({ ...aulas, [s.id]: e.target.value })} />
                            <button onClick={() => procesarSolicitud(s.id, 'ACEPTADA')} className="btn btn-sm btn-success">Aceptar</button>
                            <button onClick={() => procesarSolicitud(s.id, 'RECHAZADA')} className="btn btn-sm btn-danger">Rechazar</button>
                          </div>
                        )}
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          </>
        )}
      </div>
    </div>
  );
}