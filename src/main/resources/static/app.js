let carrito = [];


document.addEventListener('DOMContentLoaded', cargarSesionUsuario);

async function cargarSesionUsuario() {
    try {
        const resp = await fetch('/api/usuarios/me');
        if (!resp.ok) return;

        const user = await resp.json();
        const etiquetaRol = user.rol === 'ROLE_ADMIN' ? 'Administrador' : 'Cajero';
        document.getElementById('lblUsuarioInfo').textContent = `${user.username} (${etiquetaRol})`;

        // Mostrar pestañas exclusivas solo si es ADMIN
        if (user.rol === 'ROLE_ADMIN') {
            document.getElementById('btnTabInventario').classList.remove('d-none');
            document.getElementById('btnTabCorte').classList.remove('d-none');
        }
    } catch (e) {
        console.error('Error cargando sesión:', e);
    }
}


// Detectar tecla Enter en el lector de código de barras
document.getElementById('inputBarcode').addEventListener('keypress', function(e) {
    if (e.key === 'Enter') {
        e.preventDefault();
        escanearProducto();
    }
});

async function cargarSesionUsuario() {
    try {
        const resp = await fetch('/api/usuarios/me');
        if (!resp.ok) return;

        const user = await resp.json();
        const etiquetaRol = user.rol === 'ROLE_ADMIN' ? 'Administrador' : 'Cajero';
        document.getElementById('lblUsuarioInfo').textContent = `${user.username} (${etiquetaRol})`;

        if (user.rol === 'ROLE_ADMIN') {
            document.getElementById('btnTabInventario').classList.remove('d-none');
            document.getElementById('btnTabCorte').classList.remove('d-none');
            document.getElementById('btnTabUsuarios').classList.remove('d-none');
        }
    } catch (e) {
        console.error('Error cargando sesión:', e);
    }
}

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
    if (tab === 'usuarios') cargarUsuarios();
    if (tab === 'caja') document.getElementById('inputBarcode').focus();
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
                <td>${item.nombre}</td>
                <td>$${item.precioVenta.toFixed(2)}</td>
                <td>
                    <div class="input-group input-group-sm">
                        <button class="btn btn-outline-secondary" onclick="cambiarCantidad(${index}, -1)">-</button>
                        <input type="text" class="form-control text-center" value="${item.cantidad}" readonly>
                        <button class="btn btn-outline-secondary" onclick="cambiarCantidad(${index}, 1)">+</button>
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
}

function toggleEfectivo() {
    const metodo = document.getElementById('metodoPago').value;
    document.getElementById('divEfectivo').classList.toggle('d-none', metodo !== 'EFECTIVO');
}

function calcularCambio() {
    const total = carrito.reduce((acc, i) => acc + (i.precioVenta * i.cantidad), 0);
    const pago = parseFloat(document.getElementById('pagoCon').value) || 0;
    const cambio = pago - total;
    document.getElementById('lblCambio').textContent = cambio >= 0 ? `$${cambio.toFixed(2)}` : '$0.00';
}

async function procesarVenta() {
    if (carrito.length === 0) return alert('Agrega al menos un producto');

    const payload = {
        metodoPago: document.getElementById('metodoPago').value,
        items: carrito.map(i => ({ codigoBarras: i.codigoBarras, cantidad: i.cantidad }))
    };

    const resp = await fetch('/api/ventas', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify(payload)
    });
    const data = await resp.json();

    if (resp.ok) {
        alert(`Venta registrada con éxito!\nFolio: ${data.folio}\nTotal: $${data.total}`);
        limpiarCarrito();
    } else {
        alert(`Error: ${data.mensaje}`);
    }
}

async function cargarInventario() {
    const resp = await fetch('/api/productos');
    const productos = await resp.json();
    const tbody = document.getElementById('tablaInventario');

    tbody.innerHTML = productos.map(p => {
        const bajoStock = p.stockActual <= p.stockMinimo;
        const badgeColor = bajoStock ? 'bg-danger' : 'bg-success';
        return `
            <tr>
                <td><span class="badge bg-dark">${p.codigoBarras}</span></td>
                <td>${p.nombre}</td>
                <td>$${p.precioVenta.toFixed(2)}</td>
                <td><span class="badge ${badgeColor}">${p.stockActual} uds</span></td>
                <td>
                    <button class="btn btn-sm btn-outline-primary" onclick="verBarcode('${p.codigoBarras}', '${p.nombre}')">
                        Ver Código
                    </button>
                </td>
            </tr>
        `;
    }).join('');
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

async function cargarCorteCaja() {
    const [respCorte, respVentas] = await Promise.all([
        fetch('/api/ventas/corte-dia'),
        fetch('/api/ventas/hoy')
    ]);

    const corte = await respCorte.json();
    const ventas = await respVentas.json();

    document.getElementById('corteIngreso').textContent = `$${corte.ingresoTotal.toFixed(2)}`;
    document.getElementById('corteTickets').textContent = corte.totalVentas;
    document.getElementById('corteGanancia').textContent = `$${corte.gananciaNeta.toFixed(2)}`;
    document.getElementById('corteEfectivo').textContent = `$${corte.totalEfectivo.toFixed(2)}`;
    document.getElementById('corteTarjeta').textContent = `$${corte.totalTarjeta.toFixed(2)}`;
    document.getElementById('corteTransferencia').textContent = `$${corte.totalTransferencia.toFixed(2)}`;

    const tbody = document.getElementById('tablaHistorialVentas');
    if (ventas.length === 0) {
        tbody.innerHTML = '<tr><td colspan="5" class="text-center text-muted py-3">Aún no hay ventas registradas hoy</td></tr>';
        return;
    }

    tbody.innerHTML = ventas.map(v => {
        const hora = new Date(v.fechaHora).toLocaleTimeString([], { hour: '2-digit', minute: '2-digit', second: '2-digit' });
        const resumenItems = v.detalles.map(d => `${d.cantidad}x ${d.producto.nombre}`).join(', ');
        return `
            <tr>
                <td><span class="badge bg-dark">${v.folio}</span></td>
                <td>${hora}</td>
                <td><span class="badge bg-info text-dark">${v.metodoPago}</span></td>
                <td><small>${resumenItems}</small></td>
                <td class="fw-bold">$${v.total.toFixed(2)}</td>
            </tr>
        `;
    }).join('');
}

async function cargarUsuarios() {
    const resp = await fetch('/api/usuarios');
    const usuarios = await resp.json();
    const tbody = document.getElementById('tablaUsuarios');

    tbody.innerHTML = usuarios.map(u => {
        const badgeRol = u.rol === 'ROLE_ADMIN' ? 'bg-primary' : 'bg-secondary';
        const nombreRol = u.rol === 'ROLE_ADMIN' ? 'Administrador' : 'Cajero';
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


