let carrito = [];

let rolUsuarioActual = 'ROLE_CAJERO';

let timerEscaneo = null;

document.addEventListener('DOMContentLoaded', cargarSesionUsuario);


function inicializarFechasCorte() {
    const ahora = new Date();
    const offset = ahora.getTimezoneOffset() * 60000;
    const hoyLocal = new Date(ahora - offset).toISOString().slice(0, 10);

    if (!document.getElementById('corteInicio').value) {
        document.getElementById('corteInicio').value = `${hoyLocal}T00:00`;
    }
    if (!document.getElementById('corteFin').value) {
        document.getElementById('corteFin').value = `${hoyLocal}T23:59`;
    }
}


// 1. Búsqueda automática al dejar de escribir (350ms) sin dar clic en "Agregar"
document.getElementById('inputBarcode').addEventListener('input', function() {
    clearTimeout(timerEscaneo);
    const codigo = this.value.trim();
    if (codigo.length >= 3) {
        timerEscaneo = setTimeout(() => {
            escanearProducto();
        }, 350);
    }
});

// 2. Si presiona Enter: si hay texto busca; si está vacío y hay carrito, cobra o pide efectivo
document.getElementById('inputBarcode').addEventListener('keydown', function(e) {
    if (e.key === 'Enter') {
        e.preventDefault();
        clearTimeout(timerEscaneo);
        const codigo = this.value.trim();

        if (codigo) {
            escanearProducto();
        } else if (carrito.length > 0) {
            const metodo = document.getElementById('metodoPago').value;
            const pagoConInput = document.getElementById('pagoCon');
            if (metodo === 'EFECTIVO' && !pagoConInput.value) {
                pagoConInput.focus();
            } else {
                procesarVenta();
            }
        }
    }
});

// 3. Presionar Enter en "Pago con ($)" cobra inmediatamente
document.getElementById('pagoCon').addEventListener('keydown', function(e) {
    if (e.key === 'Enter') {
        e.preventDefault();
        procesarVenta();
    }
});


let permisosUsuarioActual = [];

async function cargarSesionUsuario() {
    try {
        const resp = await fetch('/api/usuarios/me');
        if (!resp.ok) return;

        const user = await resp.json();
        rolUsuarioActual = user.rol;
        permisosUsuarioActual = user.permisos || [];

        const nombreRol = user.rol.replace('ROLE_', '');
        document.getElementById('lblUsuarioInfo').textContent = `${user.username} (${nombreRol})`;

        // Mostrar botones y tarjetas según los permisos exactos del perfil
        if (permisosUsuarioActual.includes('PERM_CAJA')) {
            document.getElementById('btnTabCaja').classList.remove('d-none');
        }
        if (permisosUsuarioActual.includes('PERM_INVENTARIO')) {
            document.getElementById('btnTabInventario').classList.remove('d-none');
        }
        if (permisosUsuarioActual.includes('PERM_CORTE')) {
            document.getElementById('btnTabCorte').classList.remove('d-none');
        }
        if (permisosUsuarioActual.includes('PERM_GANANCIA')) {
			document.getElementById('cardGananciaNeta').classList.remove('d-none');
			document.getElementById('seccionAuditoria').classList.remove('d-none');
        }
        if (permisosUsuarioActual.includes('PERM_USUARIOS')) {
            document.getElementById('btnTabUsuarios').classList.remove('d-none');
        }

        // Abrir automáticamente la primera pestaña permitida (si no tiene permiso de Caja)
        if (!permisosUsuarioActual.includes('PERM_CAJA')) {
            if (permisosUsuarioActual.includes('PERM_INVENTARIO')) mostrarTab('inventario');
            else if (permisosUsuarioActual.includes('PERM_CORTE')) mostrarTab('corte');
            else if (permisosUsuarioActual.includes('PERM_USUARIOS')) mostrarTab('usuarios');
        }
    } catch (e) {
        console.error('Error cargando sesión:', e);
    }
}



// Detectar tecla Enter en el lector de código de barras
/*
document.getElementById('inputBarcode').addEventListener('keypress', function(e) {
    if (e.key === 'Enter') {
        e.preventDefault();
        escanearProducto();
    }
});
*/



function mostrarTab(tab) {
    document.getElementById('tabCaja').classList.toggle('d-none', tab !== 'caja');
    document.getElementById('tabInventario').classList.toggle('d-none', tab !== 'inventario');
    document.getElementById('tabCorte').classList.toggle('d-none', tab !== 'corte');
    document.getElementById('tabUsuarios').classList.toggle('d-none', tab !== 'usuarios');

    document.getElementById('btnTabCaja').classList.toggle('active', tab === 'caja');
    document.getElementById('btnTabInventario').classList.toggle('active', tab === 'inventario');
    document.getElementById('btnTabCorte').classList.toggle('active', tab === 'corte');
    document.getElementById('btnTabUsuarios').classList.toggle('active', tab === 'usuarios');

    if (tab === 'inventario') cargarInventario();
    if (tab === 'corte') cargarCorteCaja();
    if (tab === 'caja') document.getElementById('inputBarcode').focus();

    if (tab === 'usuarios') {
        cargarPerfiles();
        cargarUsuarios();
    }

}



async function escanearProducto() {
    const input = document.getElementById('inputBarcode');
    const codigo = input.value.trim();
    const alerta = document.getElementById('alertaCaja');
    alerta.classList.add('d-none');

    if (!codigo) return;

    try {
        const resp = await fetch(`/api/productos/barcode/${encodeURIComponent(codigo)}`);
        const data = await resp.json();

        if (!resp.ok) {
            throw new Error(data.mensaje || 'Producto no encontrado');
        }

        const existente = carrito.find(item => item.codigoBarras === data.codigoBarras);
        if (existente) {
            if (existente.cantidad + 1 > data.stockActual) {
                throw new Error(`Stock máximo alcanzado (${data.stockActual} disponibles)`);
            }
            existente.cantidad++;
        } else {
            if (data.stockActual <= 0) {
                throw new Error('Producto sin existencias en inventario');
            }
            carrito.push({
                codigoBarras: data.codigoBarras,
                nombre: data.nombre,
                precioVenta: data.precioVenta,
                stockActual: data.stockActual,
                cantidad: 1
            });
        }
        renderizarCarrito();
    } catch (err) {
        alerta.textContent = err.message;
        alerta.classList.remove('d-none');
    } finally {
        input.value = '';
        input.focus();
    }
}




function renderizarCarrito() {
    const tbody = document.getElementById('tablaCarrito');
    if (carrito.length === 0) {
        tbody.innerHTML = '<tr><td colspan="6" class="text-center text-muted py-4">Escanea un producto para iniciar la venta</td></tr>';
        document.getElementById('lblTotal').textContent = '$0.00';
        calcularCambio();
        return;
    }

    let total = 0;
    tbody.innerHTML = carrito.map((item, index) => {
        const subtotal = item.precioVenta * item.cantidad;
        total += subtotal;
        return `
            <tr>
                <td><span class="badge bg-secondary">${item.codigoBarras}</span></td>
                <td class="fw-bold">${item.nombre}</td>
                <td>$${item.precioVenta.toFixed(2)}</td>
                <td>
                    <div class="input-group input-group-sm" style="width: 135px;">
                        <button class="btn btn-outline-secondary" type="button" onclick="cambiarCantidad(${index}, -1)">-</button>
                        <input type="number" class="form-control text-center fw-bold" 
                               value="${item.cantidad}" min="1" max="${item.stockActual}"
                               onchange="establecerCantidadManual(${index}, this.value)">
                        <button class="btn btn-outline-secondary" type="button" onclick="cambiarCantidad(${index}, 1)">+</button>
                    </div>
                </td>
                <td class="fw-bold">$${subtotal.toFixed(2)}</td>
                <td><button class="btn btn-sm btn-outline-danger" onclick="eliminarItem(${index})">X</button></td>
            </tr>
        `;
    }).join('');

    document.getElementById('lblTotal').textContent = `$${total.toFixed(2)}`;
    calcularCambio();
}

function establecerCantidadManual(index, valor) {
    const item = carrito[index];
    const alerta = document.getElementById('alertaCaja');
    alerta.classList.add('d-none');

    const nuevaCantidad = parseInt(valor);

    if (isNaN(nuevaCantidad) || nuevaCantidad <= 0) {
        carrito.splice(index, 1);
    } else if (nuevaCantidad > item.stockActual) {
        item.cantidad = item.stockActual;
        alerta.textContent = `Stock máximo para "${item.nombre}": ${item.stockActual} unidades`;
        alerta.classList.remove('d-none');
    } else {
        item.cantidad = nuevaCantidad;
    }

    renderizarCarrito();
    document.getElementById('inputBarcode').focus();
}





function cambiarCantidad(index, delta) {
    const item = carrito[index];
    const nueva = item.cantidad + delta;
    if (nueva <= 0) {
        carrito.splice(index, 1);
    } else if (nueva <= item.stockActual) {
        item.cantidad = nueva;
    }
    renderizarCarrito();
}





function eliminarItem(index) {
    carrito.splice(index, 1);
    renderizarCarrito();
}

function limpiarCarrito() {
    carrito = [];
    document.getElementById('pagoCon').value = '';
    renderizarCarrito();
    document.getElementById('inputBarcode').focus();
	document.getElementById('referenciaPago').value = '';
}

document.getElementById('referenciaPago').addEventListener('keydown', function (e) {
    if (e.key === 'Enter') {
        e.preventDefault();
        procesarVenta();
    }
});

function toggleEfectivo() {
    const metodo = document.getElementById('metodoPago').value;
	const esEfectivo = metodo === 'EFECTIVO';
    document.getElementById('divEfectivo').classList.toggle('d-none', metodo !== 'EFECTIVO');
	document.getElementById('divReferencia').classList.toggle('d-none', esEfectivo);
	if (!esEfectivo) {
	    document.getElementById('referenciaPago').focus();
	}
}

function calcularCambio() {
    const total = carrito.reduce((acc, i) => acc + (i.precioVenta * i.cantidad), 0);
    const pago = parseFloat(document.getElementById('pagoCon').value) || 0;
    const cambio = pago - total;
    document.getElementById('lblCambio').textContent = cambio >= 0 ? `$${cambio.toFixed(2)}` : '$0.00';
}

let ultimoCorte = null;

async function procesarVenta() {
    if (carrito.length === 0) return alert('Agrega al menos un producto');

    const metodoPago = document.getElementById('metodoPago').value;
    const pagoCon = parseFloat(document.getElementById('pagoCon').value) || 0;

	const payload = {
	    metodoPago: metodoPago,
	    referenciaPago: document.getElementById('referenciaPago').value.trim(),
	    items: carrito.map(i => ({ codigoBarras: i.codigoBarras, cantidad: i.cantidad }))
	};


    const resp = await fetch('/api/ventas', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify(payload)
    });
    const data = await resp.json();

    if (resp.ok) {
        mostrarTicketVenta(data, pagoCon);
        limpiarCarrito();
    } else {
        alert(`Error: ${data.mensaje}`);
    }
}

function mostrarTicketVenta(venta, pagoCon) {
    const fecha = new Date(venta.fechaHora).toLocaleString();
    const cajero = document.getElementById('lblUsuarioInfo').textContent;
    const cambio = venta.metodoPago === 'EFECTIVO' && pagoCon >= venta.total
        ? (pagoCon - venta.total)
        : 0;

    const filas = venta.detalles.map(d => `
        <div class="d-flex justify-content-between">
            <span>${d.cantidad}x ${d.producto.nombre}</span>
            <span>$${d.subtotal.toFixed(2)}</span>
        </div>
    `).join('');

    const bloqueReferencia = venta.referenciaPago
        ? `<div class="d-flex justify-content-between"><span>REF/VOUCHER:</span><span>${venta.referenciaPago}</span></div>`
        : '';

    const bloqueEfectivo = venta.metodoPago === 'EFECTIVO' && pagoCon > 0 ? `
        <div class="d-flex justify-content-between"><span>PAGO CON:</span><span>$${pagoCon.toFixed(2)}</span></div>
        <div class="d-flex justify-content-between"><span>CAMBIO:</span><span>$${cambio.toFixed(2)}</span></div>
    ` : '';

    document.getElementById('areaImpresionTicket').innerHTML = `
        <div class="text-center fw-bold">PUNTO DE VENTA POS</div>
        <div class="text-center small">Ticket de Venta</div>
        <div class="ticket-linea"></div>
        <div><strong>Folio:</strong> ${venta.folio}</div>
        <div><strong>Fecha:</strong> ${fecha}</div>
        <div><strong>Atendió:</strong> ${cajero}</div>
        <div class="ticket-linea"></div>
        ${filas}
        <div class="ticket-linea"></div>
        <div class="d-flex justify-content-between fw-bold fs-6">
            <span>TOTAL:</span>
            <span>$${venta.total.toFixed(2)}</span>
        </div>
        <div class="d-flex justify-content-between"><span>MÉTODO:</span><span>${venta.metodoPago}</span></div>
        ${bloqueReferencia}
        ${bloqueEfectivo}
        <div class="ticket-linea"></div>
        <div class="text-center small mt-2">¡Gracias por su compra!</div>
    `;

    new bootstrap.Modal(document.getElementById('modalTicket')).show();
}


function imprimirTicketCorte() {
    if (!ultimoCorte) return alert('Primero actualiza el corte de caja');

    const inicio = document.getElementById('corteInicio').value.replace('T', ' ');
    const fin = document.getElementById('corteFin').value.replace('T', ' ');
    const usuario = document.getElementById('lblUsuarioInfo').textContent;

    const bloqueGanancia = permisosUsuarioActual.includes('PERM_GANANCIA') ? `
	    <div class="d-flex justify-content-between fw-bold">
	        <span>GANANCIA NETA:</span>
	        <span>$${ultimoCorte.gananciaNeta.toFixed(2)}</span>
	    </div>
	` : '';


    document.getElementById('areaImpresionTicket').innerHTML = `
        <div class="text-center fw-bold">PUNTO DE VENTA POS</div>
        <div class="text-center small">CORTE DE CAJA DIARIO</div>
        <div class="ticket-linea"></div>
		<div><strong>Desde:</strong> ${inicio}</div>
		<div><strong>Hasta:</strong> ${fin}</div>
        <div><strong>Generó:</strong> ${usuario}</div>
        <div><strong>Tickets Emitidos:</strong> ${ultimoCorte.totalVentas}</div>
        <div class="ticket-linea"></div>
        <div class="d-flex justify-content-between"><span>Efectivo:</span><span>$${ultimoCorte.totalEfectivo.toFixed(2)}</span></div>
        <div class="d-flex justify-content-between"><span>Tarjeta:</span><span>$${ultimoCorte.totalTarjeta.toFixed(2)}</span></div>
        <div class="d-flex justify-content-between"><span>Transferencia:</span><span>$${ultimoCorte.totalTransferencia.toFixed(2)}</span></div>
        <div class="ticket-linea"></div>
        <div class="d-flex justify-content-between fw-bold fs-6">
            <span>INGRESO TOTAL:</span>
            <span>$${ultimoCorte.ingresoTotal.toFixed(2)}</span>
        </div>
        ${bloqueGanancia}
        <div class="ticket-linea"></div>
        <div class="text-center small mt-2">Fin del reporte</div>
    `;

    new bootstrap.Modal(document.getElementById('modalTicket')).show();
}


async function guardarProducto(e) {
    e.preventDefault();
    const payload = {
        codigoBarras: document.getElementById('prodCodigo').value.trim(),
        nombre: document.getElementById('prodNombre').value.trim(),
        descripcion: document.getElementById('prodDesc').value.trim(),
        precioCompra: parseFloat(document.getElementById('prodCompra').value),
        precioVenta: parseFloat(document.getElementById('prodVenta').value),
        stockActual: parseInt(document.getElementById('prodStock').value),
        stockMinimo: parseInt(document.getElementById('prodMinimo').value)
    };

    const resp = await fetch('/api/productos', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify(payload)
    });
    const data = await resp.json();

    if (resp.ok) {
        document.getElementById('formProducto').reset();
        cargarInventario();
    } else {
        alert(`Error: ${data.mensaje}`);
    }
}

function verBarcode(codigo, nombre) {
    document.getElementById('modalBarcodeTitulo').textContent = nombre;
    document.getElementById('imgBarcode').src = `/api/productos/barcode-image/${encodeURIComponent(codigo)}`;
    new bootstrap.Modal(document.getElementById('modalBarcode')).show();
}

let historialVentasActual = [];

async function cargarCorteCaja() {
    inicializarFechasCorte();
    const inicio = document.getElementById('corteInicio').value;
    const fin = document.getElementById('corteFin').value;

    const query = `?inicio=${encodeURIComponent(inicio)}&fin=${encodeURIComponent(fin)}`;

    const [respCorte, respVentas] = await Promise.all([
        fetch(`/api/ventas/corte-dia${query}`),
        fetch(`/api/ventas/hoy${query}`)
    ]);

    const corte = await respCorte.json();
    historialVentasActual = await respVentas.json();
    ultimoCorte = corte;

    document.getElementById('corteIngreso').textContent = `$${corte.ingresoTotal.toFixed(2)}`;
    document.getElementById('corteTickets').textContent = corte.totalVentas;
    document.getElementById('corteGanancia').textContent = `$${corte.gananciaNeta.toFixed(2)}`;
    document.getElementById('corteEfectivo').textContent = `$${corte.totalEfectivo.toFixed(2)}`;
    document.getElementById('corteTarjeta').textContent = `$${corte.totalTarjeta.toFixed(2)}`;
    document.getElementById('corteTransferencia').textContent = `$${corte.totalTransferencia.toFixed(2)}`;

    const tbody = document.getElementById('tablaHistorialVentas');
    if (historialVentasActual.length === 0) {
        tbody.innerHTML = '<tr><td colspan="7" class="text-center text-muted py-3">No hay ventas en este intervalo de tiempo</td></tr>';
        return;
    }

    const puedeCancelar = permisosUsuarioActual.includes('PERM_CANCELAR');

	tbody.innerHTML = historialVentasActual.map(v => {
	    const hora = new Date(v.fechaHora).toLocaleTimeString([], { hour: '2-digit', minute: '2-digit', second: '2-digit' });
	    const resumenItems = v.detalles.map(d => `${d.cantidad}x ${d.producto.nombre}`).join(', ');
	    const esCancelada = v.estado === 'CANCELADA';
	    const infoRef = v.referenciaPago ? `<div class="small text-muted mt-1">Ref: ${v.referenciaPago}</div>` : '';

	    const badgeEstado = esCancelada
	        ? '<span class="badge bg-danger">CANCELADA</span>'
	        : '<span class="badge bg-success">COMPLETADA</span>';

	    const claseTotal = esCancelada ? 'text-decoration-line-through text-muted' : 'fw-bold';

	    const btnReimprimir = `<button class="btn btn-sm btn-outline-dark me-1" onclick="reimprimirTicket(${v.id})">Reimprimir</button>`;
	    const btnDevolver = (!esCancelada && puedeCancelar)
	        ? `<button class="btn btn-sm btn-outline-warning text-dark me-1" onclick="abrirModalDevolucion(${v.id})">Devolver</button>`
	        : '';
	    const btnCancelar = (!esCancelada && puedeCancelar)
	        ? `<button class="btn btn-sm btn-outline-danger" onclick="cancelarTicket(${v.id}, '${v.folio}')">Cancelar</button>`
	        : '';

	    return `
	        <tr class="${esCancelada ? 'table-light' : ''}">
	            <td><span class="badge bg-dark">${v.folio}</span></td>
	            <td>${hora}</td>
	            <td><span class="badge bg-info text-dark">${v.metodoPago}</span>${infoRef}</td>
	            <td><small>${resumenItems}</small></td>
	            <td class="${claseTotal}">$${v.total.toFixed(2)}</td>
	            <td>${badgeEstado}</td>
	            <td class="text-nowrap">${btnReimprimir}${btnDevolver}${btnCancelar}</td>
	        </tr>
	    `;
	}).join('');

	
	if (permisosUsuarioActual.includes('PERM_GANANCIA')) {
	    cargarAuditoria(query);
	}

}

async function cargarAuditoria(query) {
    const resp = await fetch(`/api/ventas/auditoria${query}`);
    if (!resp.ok) return;

    const registros = await resp.json();
    const tbody = document.getElementById('tablaAuditoria');

    if (registros.length === 0) {
        tbody.innerHTML = '<tr><td colspan="7" class="text-center text-muted py-3">Sin cancelaciones ni devoluciones en este turno</td></tr>';
        return;
    }

    tbody.innerHTML = registros.map(r => {
        const hora = new Date(r.fechaHora).toLocaleTimeString([], { hour: '2-digit', minute: '2-digit', second: '2-digit' });
        const badgeTipo = r.tipoMovimiento === 'CANCELACION_TOTAL'
            ? '<span class="badge bg-danger">CANCELACIÓN TOTAL</span>'
            : '<span class="badge bg-warning text-dark">DEVOLUCIÓN PARCIAL</span>';

        return `
            <tr>
                <td>${hora}</td>
                <td><span class="badge bg-dark">${r.folioVenta}</span></td>
                <td>${badgeTipo}</td>
                <td>${r.detalleAfectado}</td>
                <td class="fw-bold text-danger">-$${r.montoDevuelto.toFixed(2)}</td>
                <td><em>"${r.motivo}"</em></td>
                <td><span class="badge bg-secondary">${r.usuarioEjecuto}</span></td>
            </tr>
        `;
    }).join('');
}



async function cargarPerfiles() {
    const resp = await fetch('/api/perfiles');
    if (!resp.ok) return;
    const perfiles = await resp.json();

    const select = document.getElementById('usrRol');
    select.innerHTML = perfiles.map(p => {
        const nombreLimpio = p.nombre.replace('ROLE_', '');
        const texto = p.descripcion ? `${nombreLimpio} (${p.descripcion})` : nombreLimpio;
        return `<option value="${p.nombre}">${texto}</option>`;
    }).join('');
}

async function guardarPerfil(e) {
    e.preventDefault();

    const permisosSeleccionados = Array.from(document.querySelectorAll('.chk-permiso:checked'))
        .map(chk => chk.value);

    if (permisosSeleccionados.length === 0) {
        return alert('Selecciona al menos un permiso para el perfil');
    }

    const payload = {
        nombre: document.getElementById('perfilNombre').value.trim(),
        descripcion: document.getElementById('perfilDesc').value.trim(),
        permisos: permisosSeleccionados
    };

    const resp = await fetch('/api/perfiles', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify(payload)
    });
    const data = await resp.json();

    if (resp.ok) {
        document.getElementById('formPerfil').reset();
        cargarPerfiles();
        alert(`Perfil ${data.nombre.replace('ROLE_', '')} creado con éxito`);
    } else {
        alert(`Error: ${data.mensaje}`);
    }
}


async function cargarUsuarios() {
    const resp = await fetch('/api/usuarios');
    const usuarios = await resp.json();
    const tbody = document.getElementById('tablaUsuarios');

    tbody.innerHTML = usuarios.map(u => {
        const badgeRol = u.rol === 'ROLE_ADMIN' ? 'bg-primary' : 'bg-secondary';
        const nombreRol = u.rol.replace('ROLE_', '');
        const badgeEstado = u.activo ? 'bg-success' : 'bg-danger';
        const textoEstado = u.activo ? 'Activo' : 'Inactivo';
        const btnTexto = u.activo ? 'Desactivar' : 'Activar';
        const btnClase = u.activo ? 'btn-outline-danger' : 'btn-outline-success';

        const botonAccion = u.username === 'admin'
            ? '<span class="text-muted small">Principal</span>'
            : `<button class="btn btn-sm ${btnClase}" onclick="cambiarEstadoUsuario(${u.id})">${btnTexto}</button>`;

        return `
            <tr>
                <td class="fw-bold">${u.username}</td>
                <td>${u.nombreCompleto}</td>
                <td><span class="badge ${badgeRol}">${nombreRol}</span></td>
                <td><span class="badge ${badgeEstado}">${textoEstado}</span></td>
                <td>${botonAccion}</td>
            </tr>
        `;
    }).join('');
}



async function guardarUsuario(e) {
    e.preventDefault();
    const payload = {
        username: document.getElementById('usrUsername').value.trim(),
        nombreCompleto: document.getElementById('usrNombre').value.trim(),
        password: document.getElementById('usrPassword').value,
        rol: document.getElementById('usrRol').value
    };

    const resp = await fetch('/api/usuarios', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify(payload)
    });
    const data = await resp.json();

    if (resp.ok) {
        document.getElementById('formUsuario').reset();
        cargarUsuarios();
    } else {
        alert(`Error: ${data.mensaje}`);
    }
}

async function cambiarEstadoUsuario(id) {
    const resp = await fetch(`/api/usuarios/${id}/estado`, { method: 'PATCH' });
    if (resp.ok) {
        cargarUsuarios();
    } else {
        const data = await resp.json();
        alert(`Error: ${data.mensaje}`);
    }
}

function abrirModalEditar(id) {
    const prod = listaProductos.find(p => p.id === id);
    if (!prod) return;

    document.getElementById('editProdId').value = prod.id;
    document.getElementById('editProdCodigo').value = prod.codigoBarras;
    document.getElementById('editProdNombre').value = prod.nombre;
    document.getElementById('editProdDesc').value = prod.descripcion || '';
    document.getElementById('editProdCompra').value = prod.precioCompra;
    document.getElementById('editProdVenta').value = prod.precioVenta;
    document.getElementById('editProdStock').value = prod.stockActual;
    document.getElementById('editProdMinimo').value = prod.stockMinimo;

    new bootstrap.Modal(document.getElementById('modalEditarProducto')).show();
}

async function actualizarProducto(e) {
    e.preventDefault();
    const id = document.getElementById('editProdId').value;

    const payload = {
        codigoBarras: document.getElementById('editProdCodigo').value.trim(),
        nombre: document.getElementById('editProdNombre').value.trim(),
        descripcion: document.getElementById('editProdDesc').value.trim(),
        precioCompra: parseFloat(document.getElementById('editProdCompra').value),
        precioVenta: parseFloat(document.getElementById('editProdVenta').value),
        stockActual: parseInt(document.getElementById('editProdStock').value),
        stockMinimo: parseInt(document.getElementById('editProdMinimo').value)
    };

    const resp = await fetch(`/api/productos/${id}`, {
        method: 'PUT',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify(payload)
    });

    if (resp.ok) {
        const modalEl = document.getElementById('modalEditarProducto');
        bootstrap.Modal.getInstance(modalEl).hide();
        cargarInventario();
    } else {
        const data = await resp.json();
        alert(`Error: ${data.mensaje || 'No se pudo actualizar el producto'}`);
    }
}

let listaProductos = [];

async function cargarInventario() {
    const verInactivos = document.getElementById('chkVerInactivos').checked;
    const url = verInactivos ? '/api/productos/inactivos' : '/api/productos';

    const resp = await fetch(url);
    listaProductos = await resp.json();
    const tbody = document.getElementById('tablaInventario');

    if (listaProductos.length === 0) {
        tbody.innerHTML = `<tr><td colspan="5" class="text-center text-muted py-3">
            No hay productos ${verInactivos ? 'eliminados' : 'activos'}
        </td></tr>`;
        return;
    }

    tbody.innerHTML = listaProductos.map(p => {
        const bajoStock = p.stockActual <= p.stockMinimo;
        const badgeColor = verInactivos ? 'bg-secondary' : (bajoStock ? 'bg-danger' : 'bg-success');

        const acciones = verInactivos
            ? `<button class="btn btn-sm btn-success fw-bold" onclick="reactivarProducto(${p.id})">Reactivar</button>`
            : `<button class="btn btn-sm btn-outline-warning text-dark me-1" onclick="abrirModalEditar(${p.id})">Editar</button>
               <button class="btn btn-sm btn-outline-primary me-1" onclick="verBarcode('${p.codigoBarras}', '${p.nombre}')">Código</button>
               <button class="btn btn-sm btn-outline-danger" onclick="eliminarProducto(${p.id}, '${p.nombre}')">Eliminar</button>`;

        return `
            <tr>
                <td><span class="badge bg-dark">${p.codigoBarras}</span></td>
                <td>${p.nombre}</td>
                <td>$${p.precioVenta.toFixed(2)}</td>
                <td><span class="badge ${badgeColor}">${p.stockActual} uds</span></td>
                <td>${acciones}</td>
            </tr>
        `;
    }).join('');
}

async function eliminarProducto(id, nombre) {
    if (!confirm(`¿Seguro que deseas eliminar "${nombre}" del inventario?`)) return;

    const resp = await fetch(`/api/productos/${id}`, { method: 'DELETE' });
    if (resp.ok) {
        cargarInventario();
    } else {
        const data = await resp.json();
        alert(`Error: ${data.mensaje || 'No se pudo eliminar el producto'}`);
    }
}

async function reactivarProducto(id) {
    const resp = await fetch(`/api/productos/${id}/reactivar`, { method: 'PATCH' });
    if (resp.ok) {
        cargarInventario();
    } else {
        alert('No se pudo reactivar el producto');
    }
}

let productoVerificadoActual = null;
let timerVerifCaja = null;

// Atajo de teclado F2 para abrir el verificador rápido desde cualquier parte de la caja
document.addEventListener('keydown', function(e) {
    if (e.key === 'F2' && !document.getElementById('tabCaja').classList.contains('d-none')) {
        e.preventDefault();
        abrirVerificadorCaja();
    }
});

function abrirVerificadorCaja() {
    productoVerificadoActual = null;
    const input = document.getElementById('inputVerifCaja');
    input.value = '';
    mostrarEstadoVerifCaja('espera');

    const modalEl = document.getElementById('modalVerificadorCaja');
    const modal = bootstrap.Modal.getOrCreateInstance(modalEl);
    modal.show();

    modalEl.addEventListener('shown.bs.modal', () => input.focus(), { once: true });
    modalEl.addEventListener('hidden.bs.modal', () => document.getElementById('inputBarcode').focus(), { once: true });
}

document.getElementById('inputVerifCaja').addEventListener('input', function() {
    clearTimeout(timerVerifCaja);
    const codigo = this.value.trim();
    if (codigo.length >= 3) {
        timerVerifCaja = setTimeout(() => consultarPrecioEnCaja(codigo), 350);
    }
});

document.getElementById('inputVerifCaja').addEventListener('keydown', function(e) {
    if (e.key === 'Enter') {
        e.preventDefault();
        clearTimeout(timerVerifCaja);
        const codigo = this.value.trim();
        if (codigo) consultarPrecioEnCaja(codigo);
    }
});

async function consultarPrecioEnCaja(codigo) {
    const input = document.getElementById('inputVerifCaja');
    input.value = '';

    try {
        const resp = await fetch(`/api/productos/barcode/${encodeURIComponent(codigo)}`);
        if (!resp.ok) throw new Error('No encontrado');

        const prod = await resp.json();
        productoVerificadoActual = prod;

        document.getElementById('vcCodigo').textContent = prod.codigoBarras;
        document.getElementById('vcNombre').textContent = prod.nombre;
        document.getElementById('vcDesc').textContent = prod.descripcion || '';
        document.getElementById('vcPrecio').textContent = `$${prod.precioVenta.toFixed(2)}`;
        document.getElementById('vcStock').innerHTML = prod.stockActual > 0
            ? `<span class="text-success">Disponible: ${prod.stockActual} unidades</span>`
            : `<span class="text-danger">Sin existencias</span>`;

        mostrarEstadoVerifCaja('resultado');
    } catch (err) {
        productoVerificadoActual = null;
        mostrarEstadoVerifCaja('error');
    } finally {
        input.focus();
    }
}

function mostrarEstadoVerifCaja(estado) {
    document.getElementById('verifCajaEspera').classList.toggle('d-none', estado !== 'espera');
    document.getElementById('verifCajaResultado').classList.toggle('d-none', estado !== 'resultado');
    document.getElementById('verifCajaError').classList.toggle('d-none', estado !== 'error');
}

function agregarDesdeVerificador() {
    if (!productoVerificadoActual) return;
    const codigo = productoVerificadoActual.codigoBarras;

    bootstrap.Modal.getInstance(document.getElementById('modalVerificadorCaja')).hide();
    document.getElementById('inputBarcode').value = codigo;
    escanearProducto();
}

async function cancelarTicket(id, folio) {
    const motivo = prompt(`Estás a punto de CANCELAR el ticket ${folio}.\nEscribe el motivo obligatorio de la cancelación:`);
    if (motivo === null) return; // Presionó Cancelar en el cuadro
    if (motivo.trim().length < 5) {
        return alert('Debes ingresar un motivo válido (mínimo 5 caracteres).');
    }

    const resp = await fetch(`/api/ventas/${id}/cancelar`, {
        method: 'PATCH',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ motivo: motivo.trim() })
    });
    const data = await resp.json();

    if (resp.ok) {
        cargarCorteCaja();
        mostrarTicketCancelacion(data);
    } else {
        alert(`Error: ${data.mensaje || 'No se pudo cancelar el ticket'}`);
    }
}

function mostrarTicketCancelacion(venta) {
    const fecha = new Date().toLocaleString();
    const usuario = document.getElementById('lblUsuarioInfo').textContent;

    const filas = venta.detalles.map(d => `
        <div class="d-flex justify-content-between">
            <span>+${d.cantidad}x ${d.producto.nombre}</span>
            <span>-$${d.subtotal.toFixed(2)}</span>
        </div>
    `).join('');

    document.getElementById('areaImpresionTicket').innerHTML = `
        <div class="text-center fw-bold">PUNTO DE VENTA POS</div>
        <div class="text-center fw-bold">*** COMPROBANTE CANCELACIÓN ***</div>
        <div class="ticket-linea"></div>
        <div><strong>Folio Cancelado:</strong> ${venta.folio}</div>
        <div><strong>Fecha Cancelación:</strong> ${fecha}</div>
        <div><strong>Autorizó:</strong> ${usuario}</div>
        <div class="ticket-linea"></div>
        <div class="small fw-bold mb-1">Artículos reintegrados a stock:</div>
        ${filas}
        <div class="ticket-linea"></div>
        <div class="d-flex justify-content-between fw-bold fs-6">
            <span>TOTAL DEVUELTO:</span>
            <span>$${venta.total.toFixed(2)}</span>
        </div>
        <div class="d-flex justify-content-between"><span>MÉTODO ORIGINAL:</span><span>${venta.metodoPago}</span></div>
        <div class="ticket-linea"></div>
        <div class="text-center small mt-2">Inventario restaurado</div>
    `;

    new bootstrap.Modal(document.getElementById('modalTicket')).show();
}


function reimprimirTicket(ventaId) {
    const venta = historialVentasActual.find(v => v.id === ventaId);
    if (!venta) return;

    if (venta.estado === 'CANCELADA') {
        mostrarTicketCancelacion(venta);
    } else {
        mostrarTicketVenta(venta, 0);
    }
}

let ventaDevolucionId = null;

function abrirModalDevolucion(ventaId) {
    const venta = historialVentasActual.find(v => v.id === ventaId);
    if (!venta) return;

    ventaDevolucionId = ventaId;
    document.getElementById('devFolio').textContent = venta.folio;
    document.getElementById('motivoDevolucionParcial').value = '';

    const tbody = document.getElementById('tablaArticulosDevolucion');
    tbody.innerHTML = venta.detalles.map(d => `
        <tr>
            <td class="fw-bold">${d.producto.nombre}</td>
            <td>${d.cantidad} uds</td>
            <td>
                <input type="number" id="cantDev_${d.id}" class="form-control form-control-sm text-center"
                       value="1" min="1" max="${d.cantidad}">
            </td>
            <td class="text-end">
                <button class="btn btn-sm btn-warning fw-bold" onclick="procesarDevolucionParcial(${d.id})">
                    Devolver
                </button>
            </td>
        </tr>
    `).join('');

    bootstrap.Modal.getOrCreateInstance(document.getElementById('modalDevolucionParcial')).show();
}

async function procesarDevolucionParcial(detalleId) {
    const motivo = document.getElementById('motivoDevolucionParcial').value.trim();
    if (motivo.length < 5) {
        document.getElementById('motivoDevolucionParcial').focus();
        return alert('Por favor escribe un motivo válido (mínimo 5 caracteres) antes de devolver.');
    }

    const cantidad = parseInt(document.getElementById(`cantDev_${detalleId}`).value);
    if (isNaN(cantidad) || cantidad <= 0) return alert('Ingresa una cantidad válida');

    const resp = await fetch(`/api/ventas/${ventaDevolucionId}/devolucion-parcial`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({
            detalleId: detalleId,
            cantidadDevolver: cantidad,
            motivo: motivo
        })
    });
    const data = await resp.json();

    if (resp.ok) {
        bootstrap.Modal.getInstance(document.getElementById('modalDevolucionParcial')).hide();
        await cargarCorteCaja();
        alert(`Devolución aplicada. Nuevo total del ticket ${data.folio}: $${data.total.toFixed(2)}`);
    } else {
        alert(`Error: ${data.mensaje || 'No se pudo procesar la devolución'}`);
    }
}


