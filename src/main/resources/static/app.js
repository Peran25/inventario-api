'use strict';

/* =========================================================
   Panel web de Inventario API.
   Consume la API REST con el token JWT del login.
   ========================================================= */

const $ = (sel, raiz = document) => raiz.querySelector(sel);
const $$ = (sel, raiz = document) => [...raiz.querySelectorAll(sel)];

const CLAVE_SESION = 'inventario.sesion';
const euros = new Intl.NumberFormat('es-ES', { style: 'currency', currency: 'EUR' });
const fechaHora = new Intl.DateTimeFormat('es-ES', { dateStyle: 'short', timeStyle: 'short' });
const fecha = new Intl.DateTimeFormat('es-ES', { dateStyle: 'medium' });

const estado = {
    sesion: null,          // { token, username, rol, expira }
    categorias: [],
    productosLigeros: [],  // para los desplegables (id, sku, nombre, stock)
    productos: { pagina: 0, tamano: 10 },
    movimientos: { pagina: 0, tamano: 15 },
    productoEditando: null,
};

const esAdmin = () => estado.sesion?.rol === 'ADMIN';

/* ---------------- Utilidades ---------------- */

/** Escapa texto antes de insertarlo como HTML (evita XSS con datos de la API). */
function esc(valor) {
    return String(valor ?? '').replace(/[&<>"']/g, c =>
        ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' })[c]);
}

function avisar(texto, tipo = 'info') {
    const div = document.createElement('div');
    div.className = `aviso ${tipo}`;
    div.textContent = texto;
    $('#avisos').append(div);
    setTimeout(() => div.remove(), tipo === 'error' ? 6000 : 3500);
}

function debounce(fn, ms = 300) {
    let t;
    return (...args) => { clearTimeout(t); t = setTimeout(() => fn(...args), ms); };
}

class ErrorApi extends Error {
    constructor(status, cuerpo) {
        super(cuerpo?.detail || cuerpo?.title || `Error ${status}`);
        this.status = status;
        this.errores = cuerpo?.errores || {};
    }
}

/** Llamada a la API con el token. Un 401 con sesión iniciada cierra la sesión. */
async function api(metodo, ruta, cuerpo) {
    const cabeceras = { 'Accept': 'application/json' };
    if (cuerpo !== undefined) cabeceras['Content-Type'] = 'application/json';
    if (estado.sesion) cabeceras['Authorization'] = `Bearer ${estado.sesion.token}`;

    let resp;
    try {
        resp = await fetch(ruta, {
            method: metodo,
            headers: cabeceras,
            body: cuerpo !== undefined ? JSON.stringify(cuerpo) : undefined,
        });
    } catch {
        throw new ErrorApi(0, { detail: 'No se puede conectar con la API. ¿Está arrancada?' });
    }

    if (resp.status === 401 && estado.sesion) {
        cerrarSesion('Tu sesión ha caducado. Vuelve a iniciar sesión.');
        throw new ErrorApi(401, { detail: 'Sesión caducada' });
    }
    if (resp.status === 204) return null;

    const texto = await resp.text();
    const datos = texto ? JSON.parse(texto) : null;
    if (!resp.ok) throw new ErrorApi(resp.status, datos);
    return datos;
}

function query(params) {
    const q = new URLSearchParams();
    Object.entries(params).forEach(([k, v]) => {
        if (v !== undefined && v !== null && v !== '' && v !== false) q.append(k, v);
    });
    return q.toString();
}

/** Marca en el formulario los errores de validación devueltos por la API (400). */
function mostrarErroresCampos(form, errores) {
    limpiarErroresCampos(form);
    Object.entries(errores).forEach(([campo, msg]) => {
        const input = form.elements[campo];
        if (!input) return;
        input.classList.add('campo-error');
        const span = document.createElement('span');
        span.className = 'texto-error';
        span.textContent = msg;
        input.closest('label')?.append(span);
    });
}

function limpiarErroresCampos(form) {
    $$('.campo-error', form).forEach(el => el.classList.remove('campo-error'));
    $$('.texto-error', form).forEach(el => el.remove());
}

function confirmar(titulo, texto) {
    const modal = $('#modal-confirmar');
    $('#confirmar-titulo').textContent = titulo;
    $('#confirmar-texto').textContent = texto;
    modal.returnValue = '';
    modal.showModal();
    return new Promise(ok => modal.addEventListener('close', () => ok(modal.returnValue === 'si'), { once: true }));
}

/* ---------------- Sesión ---------------- */

function leerClaims(token) {
    const base64 = token.split('.')[1].replace(/-/g, '+').replace(/_/g, '/');
    return JSON.parse(decodeURIComponent(escape(atob(base64))));
}

function iniciarSesion(respuestaLogin) {
    const claims = leerClaims(respuestaLogin.token);
    estado.sesion = {
        token: respuestaLogin.token,
        username: respuestaLogin.username,
        rol: respuestaLogin.rol,
        expira: claims.exp * 1000,
    };
    sessionStorage.setItem(CLAVE_SESION, JSON.stringify(estado.sesion));
    mostrarApp();
}

function cerrarSesion(mensaje) {
    estado.sesion = null;
    sessionStorage.removeItem(CLAVE_SESION);
    $('#vista-app').hidden = true;
    $('#vista-login').hidden = false;
    $('#form-login').reset();
    $('#filtros-productos').reset();
    $('#filtro-mov-producto').value = '';
    estado.productos.pagina = 0;
    estado.movimientos.pagina = 0;
    $('#form-login [name=username]').focus();
    if (mensaje) avisar(mensaje);
}

function recuperarSesion() {
    try {
        const s = JSON.parse(sessionStorage.getItem(CLAVE_SESION));
        if (s && s.expira > Date.now()) return s;
    } catch { /* sesión corrupta: se ignora */ }
    sessionStorage.removeItem(CLAVE_SESION);
    return null;
}

$('#form-login').addEventListener('submit', async e => {
    e.preventDefault();
    const form = e.target;
    const error = $('#login-error');
    error.hidden = true;
    const boton = $('button[type=submit]', form);
    boton.disabled = true;
    try {
        const datos = await api('POST', '/api/auth/login', {
            username: form.username.value.trim(),
            password: form.password.value,
        });
        iniciarSesion(datos);
    } catch (err) {
        error.textContent = err.message;
        error.hidden = false;
    } finally {
        boton.disabled = false;
    }
});

$('#btn-salir').addEventListener('click', () => cerrarSesion());

/* ---------------- Arranque de la app ---------------- */

async function mostrarApp() {
    $('#vista-login').hidden = true;
    $('#vista-app').hidden = false;
    $('#sesion-usuario').textContent = estado.sesion.username;
    const rol = $('#sesion-rol');
    rol.textContent = estado.sesion.rol;
    rol.classList.toggle('admin', esAdmin());
    $$('[data-solo-admin]').forEach(el => { el.hidden = !esAdmin(); });

    cambiarPestana('productos');
    try {
        await cargarCategorias();
        await Promise.all([cargarProductos(), cargarResumen(), cargarProductosLigeros()]);
    } catch (err) {
        if (err.status !== 401) avisar(err.message, 'error');
    }
}

function cambiarPestana(nombre) {
    $$('.pestanas button').forEach(b => b.classList.toggle('activa', b.dataset.tab === nombre));
    $$('.panel').forEach(p => { p.hidden = p.id !== `tab-${nombre}`; });
    const cargas = {
        movimientos: cargarMovimientos,
        categorias: pintarCategorias,
        usuarios: cargarUsuarios,
    };
    cargas[nombre]?.().catch?.(err => err.status !== 401 && avisar(err.message, 'error'));
}

$$('.pestanas button').forEach(b => b.addEventListener('click', () => cambiarPestana(b.dataset.tab)));

async function cargarResumen() {
    const [todos, bajos, movs] = await Promise.all([
        api('GET', '/api/productos?size=1'),
        api('GET', '/api/productos?size=1&bajoStock=true'),
        api('GET', '/api/movimientos?size=1'),
    ]);
    $('#dato-productos').textContent = todos.totalElementos;
    $('#dato-bajo-stock').textContent = bajos.totalElementos;
    $('#dato-movimientos').textContent = movs.totalElementos;
    $('#dato-categorias').textContent = estado.categorias.length;
}

$('#tarjeta-bajo-stock').addEventListener('click', () => {
    cambiarPestana('productos');
    const f = $('#filtros-productos');
    f.reset();
    f.bajoStock.checked = true;
    estado.productos.pagina = 0;
    cargarProductos();
});

/** Lista corta de todos los productos para los desplegables (la API limita a 100 por página). */
async function cargarProductosLigeros() {
    const datos = await api('GET', '/api/productos?size=100&sort=sku,asc');
    estado.productosLigeros = datos.contenido;
    const opciones = datos.contenido
        .map(p => `<option value="${p.id}">${esc(p.sku)} · ${esc(p.nombre)}</option>`).join('');
    $('#filtro-mov-producto').innerHTML = '<option value="">Todos los productos</option>' + opciones;
    $('#form-movimiento [name=productoId]').innerHTML = opciones;
}

/* ---------------- Productos ---------------- */

function filtrosProductos() {
    const f = $('#filtros-productos');
    return {
        nombre: f.nombre.value.trim(),
        categoriaId: f.categoriaId.value,
        precioMin: f.precioMin.value,
        precioMax: f.precioMax.value,
        bajoStock: f.bajoStock.checked,
        sort: f.sort.value,
    };
}

async function cargarProductos() {
    const tbody = $('#tbody-productos');
    const { pagina, tamano } = estado.productos;
    let datos;
    try {
        datos = await api('GET', `/api/productos?${query({ ...filtrosProductos(), page: pagina, size: tamano })}`);
    } catch (err) {
        tbody.innerHTML = `<tr class="vacio"><td colspan="6">${esc(err.message)}</td></tr>`;
        return;
    }
    if (!datos.contenido.length) {
        tbody.innerHTML = '<tr class="vacio"><td colspan="6">No hay productos que coincidan con los filtros.</td></tr>';
    } else {
        tbody.innerHTML = datos.contenido.map(filaProducto).join('');
    }
    pintarPaginacion($('#pag-productos'), datos, 'productos', cargarProductos);
}

function filaProducto(p) {
    const ref = Math.max(p.stockMinimo * 3, p.stock, 1);
    const pct = Math.min(100, Math.round((p.stock / ref) * 100));
    const accionesAdmin = esAdmin() ? `
        <button class="btn btn-mini" data-accion="editar" data-id="${p.id}">Editar</button>
        <button class="btn btn-mini peligro" data-accion="eliminar" data-id="${p.id}" data-nombre="${esc(p.nombre)}">Eliminar</button>` : '';
    return `<tr>
        <td><span class="sku">${esc(p.sku)}</span></td>
        <td>${esc(p.nombre)}${p.descripcion ? `<span class="desc">${esc(p.descripcion)}</span>` : ''}</td>
        <td>${esc(p.categoria.nombre)}</td>
        <td class="num">${euros.format(p.precio)}</td>
        <td>
            <div class="stock ${p.bajoStock ? 'bajo' : ''}" title="${p.bajoStock ? 'Por debajo del stock mínimo' : 'Stock correcto'}">
                <span class="stock-num">${p.stock}</span>
                <span class="stock-barra"><span style="width:${pct}%"></span></span>
                <span class="stock-min">mín. ${p.stockMinimo}</span>
            </div>
        </td>
        <td><div class="acciones">
            <button class="btn btn-mini" data-accion="movimiento" data-id="${p.id}">Movimiento</button>
            ${accionesAdmin}
        </div></td>
    </tr>`;
}

$('#tbody-productos').addEventListener('click', async e => {
    const btn = e.target.closest('button[data-accion]');
    if (!btn) return;
    const id = Number(btn.dataset.id);
    if (btn.dataset.accion === 'movimiento') abrirModalMovimiento(id);
    if (btn.dataset.accion === 'editar') abrirModalProducto(id);
    if (btn.dataset.accion === 'eliminar') {
        if (!await confirmar('Eliminar producto', `Se eliminará «${btn.dataset.nombre}». Esta acción no se puede deshacer.`)) return;
        try {
            await api('DELETE', `/api/productos/${id}`);
            avisar('Producto eliminado', 'ok');
            await refrescarTodo();
        } catch (err) {
            avisar(err.message, 'error');
        }
    }
});

const recargarProductosDesdeFiltro = () => { estado.productos.pagina = 0; cargarProductos(); };
$('#filtros-productos').addEventListener('input', debounce(recargarProductosDesdeFiltro, 300));
$('#filtros-productos').addEventListener('change', recargarProductosDesdeFiltro);
$('#filtros-productos').addEventListener('reset', () => setTimeout(recargarProductosDesdeFiltro));
$('#filtros-productos').addEventListener('submit', e => e.preventDefault());

function pintarPaginacion(contenedor, datos, clave, recargar) {
    const total = datos.totalPaginas || 1;
    const desde = datos.totalElementos ? datos.pagina * datos.tamano + 1 : 0;
    const hasta = datos.pagina * datos.tamano + datos.contenido.length;
    contenedor.innerHTML = `
        <span>${desde}–${hasta} de ${datos.totalElementos}</span>
        <div class="botones">
            <button class="btn btn-mini" data-dir="-1" ${datos.pagina === 0 ? 'disabled' : ''}>‹ Anterior</button>
            <span>Página ${datos.pagina + 1} de ${total}</span>
            <button class="btn btn-mini" data-dir="1" ${datos.ultima ? 'disabled' : ''}>Siguiente ›</button>
        </div>`;
    $$('button[data-dir]', contenedor).forEach(b => b.addEventListener('click', () => {
        estado[clave].pagina += Number(b.dataset.dir);
        recargar();
    }));
}

/* ----- Modal producto ----- */

function opcionesCategorias(seleccionada) {
    return estado.categorias.map(c =>
        `<option value="${c.id}" ${c.id === seleccionada ? 'selected' : ''}>${esc(c.nombre)}</option>`).join('');
}

async function abrirModalProducto(id) {
    const form = $('#form-producto');
    form.reset();
    limpiarErroresCampos(form);
    estado.productoEditando = id ?? null;
    const editando = id != null;
    $('#modal-producto-titulo').textContent = editando ? 'Editar producto' : 'Nuevo producto';
    $('#campo-stock-inicial').hidden = editando;
    $('#nota-stock').hidden = !editando;
    form.categoriaId.innerHTML = opcionesCategorias();

    if (editando) {
        try {
            const p = await api('GET', `/api/productos/${id}`);
            form.sku.value = p.sku;
            form.nombre.value = p.nombre;
            form.descripcion.value = p.descripcion ?? '';
            form.precio.value = p.precio;
            form.stockMinimo.value = p.stockMinimo;
            form.categoriaId.innerHTML = opcionesCategorias(p.categoria.id);
        } catch (err) {
            avisar(err.message, 'error');
            return;
        }
    }
    $('#modal-producto').showModal();
    form.sku.focus();
}

$('#btn-nuevo-producto').addEventListener('click', () => abrirModalProducto());

$('#form-producto').addEventListener('submit', async e => {
    e.preventDefault();
    const form = e.target;
    const num = v => (v === '' ? null : Number(v));
    const cuerpo = {
        sku: form.sku.value.trim(),
        nombre: form.nombre.value.trim(),
        descripcion: form.descripcion.value.trim() || null,
        precio: num(form.precio.value),
        stockMinimo: num(form.stockMinimo.value),
        categoriaId: num(form.categoriaId.value),
    };
    const editando = estado.productoEditando != null;
    if (!editando) cuerpo.stockInicial = num(form.stockInicial.value);
    try {
        if (editando) await api('PUT', `/api/productos/${estado.productoEditando}`, cuerpo);
        else await api('POST', '/api/productos', cuerpo);
        $('#modal-producto').close();
        avisar(editando ? 'Producto actualizado' : 'Producto creado', 'ok');
        await refrescarTodo();
    } catch (err) {
        mostrarErroresCampos(form, err.errores);
        avisar(err.message, 'error');
    }
});

/* ---------------- Movimientos ---------------- */

async function cargarMovimientos() {
    const tbody = $('#tbody-movimientos');
    const { pagina, tamano } = estado.movimientos;
    const productoId = $('#filtro-mov-producto').value;
    let datos;
    try {
        datos = await api('GET', `/api/movimientos?${query({ productoId, page: pagina, size: tamano })}`);
    } catch (err) {
        tbody.innerHTML = `<tr class="vacio"><td colspan="6">${esc(err.message)}</td></tr>`;
        return;
    }
    tbody.innerHTML = datos.contenido.length
        ? datos.contenido.map(m => `<tr>
            <td>${fechaHora.format(new Date(m.fecha))}</td>
            <td><span class="sku">${esc(m.productoSku)}</span></td>
            <td><span class="insignia ${m.tipo.toLowerCase()}">${esc(m.tipo)}</span></td>
            <td class="num">${m.tipo === 'ENTRADA' ? '+' : m.tipo === 'SALIDA' ? '−' : '='}${m.cantidad}</td>
            <td>${esc(m.usuario)}</td>
            <td class="sutil">${esc(m.motivo ?? '')}</td>
          </tr>`).join('')
        : '<tr class="vacio"><td colspan="6">Todavía no hay movimientos.</td></tr>';
    pintarPaginacion($('#pag-movimientos'), datos, 'movimientos', cargarMovimientos);
}

$('#filtro-mov-producto').addEventListener('change', () => { estado.movimientos.pagina = 0; cargarMovimientos(); });

function abrirModalMovimiento(productoId) {
    const form = $('#form-movimiento');
    form.reset();
    limpiarErroresCampos(form);
    if (productoId) form.productoId.value = productoId;
    else if ($('#filtro-mov-producto').value) form.productoId.value = $('#filtro-mov-producto').value;
    actualizarVistaPrevia();
    $('#modal-movimiento').showModal();
    form.cantidad.focus();
}

$('#btn-nuevo-movimiento').addEventListener('click', () => abrirModalMovimiento());

/** Muestra cómo quedará el stock antes de enviar el movimiento. */
function actualizarVistaPrevia() {
    const form = $('#form-movimiento');
    const caja = $('#vista-previa-stock');
    const p = estado.productosLigeros.find(x => x.id === Number(form.productoId.value));
    const tipo = form.tipo.value;
    $('#etiqueta-cantidad').textContent = tipo === 'AJUSTE' ? 'Nuevo stock (recuento)' : 'Cantidad';
    caja.classList.remove('error');
    if (!p) { caja.textContent = ''; return; }
    const cantidad = form.cantidad.value === '' ? null : Number(form.cantidad.value);
    if (cantidad === null) {
        caja.innerHTML = `Stock actual: <strong>${p.stock}</strong>`;
        return;
    }
    const nuevo = tipo === 'ENTRADA' ? p.stock + cantidad : tipo === 'SALIDA' ? p.stock - cantidad : cantidad;
    if (nuevo < 0) {
        caja.classList.add('error');
        caja.innerHTML = `Stock insuficiente: solo hay <strong>${p.stock}</strong> unidades.`;
    } else {
        caja.innerHTML = `Stock: <strong>${p.stock}</strong> → <strong>${nuevo}</strong>`;
    }
}

$('#form-movimiento').addEventListener('input', actualizarVistaPrevia);

$('#form-movimiento').addEventListener('submit', async e => {
    e.preventDefault();
    const form = e.target;
    try {
        const m = await api('POST', '/api/movimientos', {
            productoId: Number(form.productoId.value),
            tipo: form.tipo.value,
            cantidad: form.cantidad.value === '' ? null : Number(form.cantidad.value),
            motivo: form.motivo.value.trim() || null,
        });
        $('#modal-movimiento').close();
        avisar(`${m.tipo} de ${m.cantidad} registrada para ${m.productoSku}`, 'ok');
        await refrescarTodo();
    } catch (err) {
        mostrarErroresCampos(form, err.errores);
        avisar(err.message, 'error');
    }
});

/* ---------------- Categorías ---------------- */

async function cargarCategorias() {
    estado.categorias = await api('GET', '/api/categorias');
    const select = $('#filtros-productos [name=categoriaId]');
    const actual = select.value;
    select.innerHTML = '<option value="">Todas las categorías</option>' + opcionesCategorias();
    select.value = actual;
    $('#dato-categorias').textContent = estado.categorias.length;
}

async function pintarCategorias() {
    await cargarCategorias();
    const tbody = $('#tbody-categorias');
    tbody.innerHTML = estado.categorias.length
        ? estado.categorias.map(c => `<tr>
            <td>${esc(c.nombre)}</td>
            <td><div class="acciones">
                <button class="btn btn-mini" data-accion="ver" data-id="${c.id}">Ver productos</button>
                ${esAdmin() ? `
                <button class="btn btn-mini" data-accion="renombrar" data-id="${c.id}" data-nombre="${esc(c.nombre)}">Renombrar</button>
                <button class="btn btn-mini peligro" data-accion="eliminar" data-id="${c.id}" data-nombre="${esc(c.nombre)}">Eliminar</button>` : ''}
            </div></td>
          </tr>`).join('')
        : '<tr class="vacio"><td colspan="2">No hay categorías.</td></tr>';
}

$('#tbody-categorias').addEventListener('click', async e => {
    const btn = e.target.closest('button[data-accion]');
    if (!btn) return;
    const id = Number(btn.dataset.id);
    try {
        if (btn.dataset.accion === 'ver') {
            cambiarPestana('productos');
            const f = $('#filtros-productos');
            f.reset();
            f.categoriaId.value = id;
            estado.productos.pagina = 0;
            await cargarProductos();
        }
        if (btn.dataset.accion === 'renombrar') {
            const nombre = prompt('Nuevo nombre de la categoría', btn.dataset.nombre);
            if (!nombre || nombre.trim() === btn.dataset.nombre) return;
            await api('PUT', `/api/categorias/${id}`, { nombre: nombre.trim() });
            avisar('Categoría renombrada', 'ok');
            await pintarCategorias();
            await cargarProductos();
        }
        if (btn.dataset.accion === 'eliminar') {
            if (!await confirmar('Eliminar categoría', `Se eliminará «${btn.dataset.nombre}».`)) return;
            await api('DELETE', `/api/categorias/${id}`);
            avisar('Categoría eliminada', 'ok');
            await pintarCategorias();
        }
    } catch (err) {
        avisar(err.message, 'error');
    }
});

$('#form-nueva-categoria').addEventListener('submit', async e => {
    e.preventDefault();
    const form = e.target;
    try {
        await api('POST', '/api/categorias', { nombre: form.nombre.value.trim() });
        form.reset();
        avisar('Categoría creada', 'ok');
        await pintarCategorias();
    } catch (err) {
        avisar(err.errores?.nombre || err.message, 'error');
    }
});

/* ---------------- Usuarios (ADMIN) ---------------- */

async function cargarUsuarios() {
    if (!esAdmin()) return;
    const usuarios = await api('GET', '/api/usuarios');
    $('#tbody-usuarios').innerHTML = usuarios.map(u => {
        const yo = u.username === estado.sesion.username;
        return `<tr>
            <td><strong>${esc(u.username)}</strong>${yo ? ' <span class="sutil pequeno">(tú)</span>' : ''}</td>
            <td>${esc(u.email)}</td>
            <td><span class="insignia ${u.rol === 'ADMIN' ? 'admin' : ''}">${esc(u.rol)}</span></td>
            <td><span class="insignia ${u.activo ? '' : 'inactivo'}">${u.activo ? 'Activo' : 'Desactivado'}</span></td>
            <td>${fecha.format(new Date(u.creadoEn))}</td>
            <td><div class="acciones">${yo ? '' : `
                <button class="btn btn-mini" data-accion="rol" data-id="${u.id}" data-rol="${u.rol === 'ADMIN' ? 'USER' : 'ADMIN'}">
                    ${u.rol === 'ADMIN' ? 'Quitar admin' : 'Hacer admin'}</button>
                <button class="btn btn-mini ${u.activo ? 'peligro' : ''}" data-accion="activo" data-id="${u.id}" data-activo="${!u.activo}">
                    ${u.activo ? 'Desactivar' : 'Activar'}</button>`}
            </div></td>
        </tr>`;
    }).join('');
}

$('#tbody-usuarios').addEventListener('click', async e => {
    const btn = e.target.closest('button[data-accion]');
    if (!btn) return;
    const id = btn.dataset.id;
    try {
        if (btn.dataset.accion === 'rol') await api('PATCH', `/api/usuarios/${id}/rol?rol=${btn.dataset.rol}`);
        if (btn.dataset.accion === 'activo') await api('PATCH', `/api/usuarios/${id}/activo?activo=${btn.dataset.activo}`);
        avisar('Usuario actualizado', 'ok');
        await cargarUsuarios();
    } catch (err) {
        avisar(err.message, 'error');
    }
});

/* ---------------- Común ---------------- */

async function refrescarTodo() {
    await Promise.all([cargarProductos(), cargarResumen(), cargarProductosLigeros()]);
    if (!$('#tab-movimientos').hidden) await cargarMovimientos();
}

$$('dialog [data-cerrar]').forEach(b => b.addEventListener('click', () => b.closest('dialog').close()));

// Inicio: recupera la sesión de esta pestaña si el token sigue vigente.
estado.sesion = recuperarSesion();
if (estado.sesion) mostrarApp();
else $('#vista-login').hidden = false;
