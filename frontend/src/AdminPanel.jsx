import { useEffect, useState } from 'react';
import api from './api';

export default function AdminPanel({ usuarioActual }) {
    const [usuarios, setUsuarios] = useState([]);
    const [nuevo, setNuevo] = useState({ nombre: '', correo: '', password: '', rol: 'ALUMNO' });
    const [editandoId, setEditandoId] = useState(null);
    const [formEdit, setFormEdit] = useState({ nombre: '', correo: '', rol: '' });
    const [claves, setClaves] = useState({});
    const [alerta, setAlerta] = useState({ texto: '', tipo: '' });

    const cargarUsuarios = async () => {
        try {
            const res = await api.get('/api/admin/usuarios');
            setUsuarios(Array.isArray(res.data) ? res.data : []);
        } catch {
            setAlerta({ texto: 'Error al cargar la lista de usuarios.', tipo: 'danger' });
        }
    };

    useEffect(() => {
        cargarUsuarios();
    }, []);

    const crearUsuario = async (e) => {
        e.preventDefault();
        setAlerta({ texto: '', tipo: '' });

        if (nuevo.nombre.trim().length < 3) {
            setAlerta({ texto: 'El nombre debe tener al menos 3 caracteres.', tipo: 'danger' });
            return;
        }
        if (nuevo.password.length < 6) {
            setAlerta({ texto: 'La contraseña debe tener al menos 6 caracteres.', tipo: 'danger' });
            return;
        }

        try {
            await api.post('/api/admin/usuarios', nuevo);
            setNuevo({ nombre: '', correo: '', password: '', rol: 'ALUMNO' });
            setAlerta({ texto: 'Usuario creado correctamente.', tipo: 'success' });
            await cargarUsuarios();
        } catch (err) {
            setAlerta({ texto: err.response?.data?.error || 'Error al crear usuario.', tipo: 'danger' });
        }
    };

    const iniciarEdicion = (u) => {
        setEditandoId(u.id);
        setFormEdit({ nombre: u.nombre, correo: u.correo, rol: u.rol });
        setAlerta({ texto: '', tipo: '' });
    };

    const cancelarEdicion = () => {
        setEditandoId(null);
        setFormEdit({ nombre: '', correo: '', rol: '' });
    };

    const guardarEdicion = async (id) => {
        if (formEdit.nombre.trim().length < 3) {
            setAlerta({ texto: 'El nombre debe tener al menos 3 caracteres.', tipo: 'danger' });
            return;
        }
        if (!formEdit.correo.includes('@')) {
            setAlerta({ texto: 'Ingresa un correo válido.', tipo: 'danger' });
            return;
        }

        try {
            await api.put(`/api/admin/usuarios/${id}`, formEdit);
            setEditandoId(null);
            setAlerta({ texto: 'Datos del usuario actualizados.', tipo: 'success' });
            await cargarUsuarios();
        } catch (err) {
            setAlerta({ texto: err.response?.data?.error || 'Error al actualizar usuario.', tipo: 'danger' });
        }
    };

    const cambiarPassword = async (id) => {
        const nuevaPassword = (claves[id] || '').trim();
        if (nuevaPassword.length < 6) {
            setAlerta({ texto: 'La nueva contraseña debe tener al menos 6 caracteres.', tipo: 'danger' });
            return;
        }
        try {
            await api.put(`/api/admin/usuarios/${id}/password`, { nuevaPassword });
            setClaves({ ...claves, [id]: '' });
            setAlerta({ texto: 'Contraseña actualizada correctamente.', tipo: 'success' });
        } catch (err) {
            setAlerta({ texto: err.response?.data?.error || 'Error al cambiar contraseña.', tipo: 'danger' });
        }
    };

    const eliminarUsuario = async (id) => {
        if (!window.confirm('¿Seguro que deseas eliminar este usuario?')) return;
        try {
            await api.delete(`/api/admin/usuarios/${id}`);
            setAlerta({ texto: 'Usuario eliminado.', tipo: 'warning' });
            await cargarUsuarios();
        } catch (err) {
            setAlerta({ texto: err.response?.data?.error || 'No se pudo eliminar el usuario.', tipo: 'danger' });
        }
    };

    return (
        <div className="row g-4">
            {alerta.texto && (
                <div className="col-12">
                    <div className={`alert alert-${alerta.tipo} mb-0`}>{alerta.texto}</div>
                </div>
            )}

            <div className="col-md-4">
                <div className="card shadow-sm p-4">
                    <h4 className="mb-3">Registrar Nuevo Usuario</h4>
                    <form onSubmit={crearUsuario} autoComplete="off">
                        <div className="mb-3">
                            <label className="form-label">Nombre Completo</label>
                            <input
                                type="text"
                                className="form-control"
                                required
                                minLength={3}
                                value={nuevo.nombre}
                                onChange={(e) => setNuevo({ ...nuevo, nombre: e.target.value })}
                            />
                        </div>
                        <div className="mb-3">
                            <label className="form-label">Correo Institucional</label>
                            <input
                                type="email"
                                className="form-control"
                                required
                                value={nuevo.correo}
                                onChange={(e) => setNuevo({ ...nuevo, correo: e.target.value })}
                            />
                        </div>
                        <div className="mb-3">
                            <label className="form-label">Contraseña (mín. 6 caracteres)</label>
                            <input
                                type="password"
                                className="form-control"
                                required
                                minLength={6}
                                value={nuevo.password}
                                onChange={(e) => setNuevo({ ...nuevo, password: e.target.value })}
                            />
                        </div>
                        <div className="mb-3">
                            <label className="form-label">Rol</label>
                            <select
                                className="form-select"
                                value={nuevo.rol}
                                onChange={(e) => setNuevo({ ...nuevo, rol: e.target.value })}
                            >
                                <option value="ALUMNO">ALUMNO</option>
                                <option value="MAESTRO">MAESTRO</option>
                                <option value="ADMIN">ADMIN</option>
                            </select>
                        </div>
                        <button type="submit" className="btn btn-primary w-100">Crear Usuario</button>
                    </form>
                </div>
            </div>

            <div className="col-md-8">
                <div className="card shadow-sm p-4">
                    <h4 className="mb-3">Gestión de Usuarios</h4>
                    <div className="table-responsive">
                        <table className="table table-hover align-middle">
                            <thead className="table-light">
                                <tr>
                                    <th>Nombre</th>
                                    <th>Correo</th>
                                    <th>Rol</th>
                                    <th>Nueva Clave</th>
                                    <th>Acciones</th>
                                </tr>
                            </thead>
                            <tbody>
                                {usuarios.map((u) => {
                                    const enEdicion = editandoId === u.id;
                                    return (
                                        <tr key={u.id}>
                                            <td>
                                                {enEdicion ? (
                                                    <input
                                                        type="text"
                                                        className="form-control form-control-sm"
                                                        value={formEdit.nombre}
                                                        onChange={(e) => setFormEdit({ ...formEdit, nombre: e.target.value })}
                                                    />
                                                ) : (
                                                    u.nombre
                                                )}
                                            </td>
                                            <td>
                                                {enEdicion ? (
                                                    <input
                                                        type="email"
                                                        className="form-control form-control-sm"
                                                        value={formEdit.correo}
                                                        onChange={(e) => setFormEdit({ ...formEdit, correo: e.target.value })}
                                                    />
                                                ) : (
                                                    u.correo
                                                )}
                                            </td>
                                            <td>
                                                {enEdicion ? (
                                                    <select
                                                        className="form-select form-select-sm"
                                                        value={formEdit.rol}
                                                        onChange={(e) => setFormEdit({ ...formEdit, rol: e.target.value })}
                                                    >
                                                        <option value="ALUMNO">ALUMNO</option>
                                                        <option value="MAESTRO">MAESTRO</option>
                                                        <option value="ADMIN">ADMIN</option>
                                                    </select>
                                                ) : (
                                                    <span className={`badge ${u.rol === 'ADMIN' ? 'bg-dark' : u.rol === 'MAESTRO' ? 'bg-primary' : 'bg-info text-dark'}`}>
                                                        {u.rol}
                                                    </span>
                                                )}
                                            </td>
                                            <td>
                                                <div className="d-flex gap-1">
                                                    <input
                                                        type="password"
                                                        className="form-control form-control-sm"
                                                        placeholder="Mín. 6 car."
                                                        style={{ width: '105px' }}
                                                        value={claves[u.id] || ''}
                                                        onChange={(e) => setClaves({ ...claves, [u.id]: e.target.value })}
                                                    />
                                                    <button
                                                        type="button"
                                                        onClick={() => cambiarPassword(u.id)}
                                                        className="btn btn-sm btn-outline-secondary"
                                                    >
                                                        Clave
                                                    </button>
                                                </div>
                                            </td>
                                            <td>
                                                <div className="d-flex gap-1">
                                                    {enEdicion ? (
                                                        <>
                                                            <button
                                                                type="button"
                                                                onClick={() => guardarEdicion(u.id)}
                                                                className="btn btn-sm btn-success"
                                                            >
                                                                Guardar
                                                            </button>
                                                            <button
                                                                type="button"
                                                                onClick={cancelarEdicion}
                                                                className="btn btn-sm btn-secondary"
                                                            >
                                                                Cancelar
                                                            </button>
                                                        </>
                                                    ) : (
                                                        <>
                                                            <button
                                                                type="button"
                                                                onClick={() => iniciarEdicion(u)}
                                                                className="btn btn-sm btn-outline-primary"
                                                            >
                                                                Editar
                                                            </button>
                                                            {u.correo !== usuarioActual?.correo && (
                                                                <button
                                                                    type="button"
                                                                    onClick={() => eliminarUsuario(u.id)}
                                                                    className="btn btn-sm btn-outline-danger"
                                                                >
                                                                    Eliminar
                                                                </button>
                                                            )}
                                                        </>
                                                    )}
                                                </div>
                                            </td>
                                        </tr>
                                    );
                                })}
                            </tbody>
                        </table>
                    </div>
                </div>
            </div>
        </div>
    );
}