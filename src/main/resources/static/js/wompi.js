// ============================================
// ProyectaSaber - Wompi Payment Helper
// Integracion con Widget Checkout Wompi (sandbox/pruebas)
// ============================================

const WompiHelper = {

    // Obtener firma de integridad desde el servidor (misma referencia y monto del widget)
    async obtenerFirma(referencia, amountInCents, descripcion) {
        const url = `${API_BASE}/pagos?accion=firma`
            + `&ref=${encodeURIComponent(referencia)}`
            + `&amount=${amountInCents}`
            + `&descripcion=${encodeURIComponent(descripcion || '')}`;
        const res = await fetch(url);
        return res.json();
    },

    // Generar referencia unica de pago
    generarReferencia(usuarioId, planId) {
        const ts = Date.now();
        return `SUB-${usuarioId}-${planId}-${ts}`;
    },

    // Abrir Widget Wompi para pagar
    abrirCheckout(params) {
        const { amountInCents, referencia, firma, publicKey, currency, usuario, onSuccess, onError, redirectUrl } = params;

        if (typeof WidgetCheckout === 'undefined') {
            throw new Error('No se pudo cargar el widget de Wompi. Revisa tu conexion e intenta de nuevo.');
        }

        // customerData: solo se envian campos con valor (el widget valida longitudes y formatos,
        // por lo que enviar phone/legal vacios provoca un error de validacion).
        var customerData = {};
        if (usuario && usuario.email) customerData.email = usuario.email;
        if (usuario && usuario.nombre) customerData.fullName = usuario.nombre;

        var opciones = {
            currency: currency || 'COP',
            amountInCents: amountInCents,
            reference: referencia,
            publicKey: publicKey,
            signature: { integrity: firma }
        };
        // Wompi rechaza (403) un redirectUrl http/localhost; solo se envia en HTTPS.
        // En http el flujo se cierra con el callback onSuccess.
        if (window.location.protocol === 'https:') {
            opciones.redirectUrl = redirectUrl || (window.location.origin + '/MiCurosSof/pago-exitoso.html');
        }
        if (Object.keys(customerData).length > 0) opciones.customerData = customerData;

        var checkout;
        try {
            checkout = new WidgetCheckout(opciones);
        } catch (e) {
            console.error('Wompi: error al crear el widget', e);
            throw new Error(mensajeErrorWompi(e));
        }

        try {
            checkout.open(function (result) {
                if (result && result.transaction && result.transaction.status === 'APPROVED') {
                    if (onSuccess) onSuccess(result.transaction);
                } else {
                    if (onError) onError(result);
                }
            });
        } catch (e) {
            console.error('Wompi: error al abrir el widget', e);
            throw new Error(mensajeErrorWompi(e));
        }
    },

    // Flujo completo: obtener firma -> abrir widget -> (redirect) confirmar en pago-exitoso.html
    async iniciarPago(usuario, planId, planNombre, montoCOP) {
        const referencia = this.generarReferencia(usuario.id, planId);
        const amountInCents = Math.round(Number(montoCOP) * 100);

        // 1. Obtener firma del servidor
        const firmaData = await this.obtenerFirma(referencia, amountInCents, planNombre);
        if (firmaData.error) throw new Error(firmaData.error);

        // 2. Guardar pago pendiente para confirmar tras el redirect de Wompi
        try {
            localStorage.setItem('wompi_pendiente', JSON.stringify({
                usuarioId: usuario.id,
                planId: planId,
                planNombre: planNombre,
                monto: montoCOP,
                referencia: referencia,
                ts: Date.now()
            }));
        } catch (e) {}

        // 3. Abrir Widget
        this.abrirCheckout({
            amountInCents: amountInCents,
            referencia: referencia,
            firma: firmaData.firma,
            publicKey: firmaData.publicKey,
            currency: 'COP',
            usuario: usuario,
            onSuccess: function (transaction) {
                const env = (firmaData.entorno === 'PRODUCCION') ? 'prod' : 'test';
                window.location.href = 'pago-exitoso.html?id=' + encodeURIComponent(transaction.id) + '&env=' + env;
            },
            onError: function (result) {
                const msg = (result && result.transaction) ? result.transaction.status_message : 'Pago cancelado o fallido';
                alert('Pago no completado: ' + msg);
            }
        });
    }
};

// Extrae un mensaje legible de un error de Wompi (puede lanzar objetos/strings sin .message).
function mensajeErrorWompi(e) {
    if (e == null) return 'Error desconocido al iniciar el pago con Wompi.';
    if (typeof e === 'string') return e;
    if (e.message) return e.message;
    try {
        const s = JSON.stringify(e);
        if (s && s !== '{}' && s !== 'null') return s;
    } catch (x) {}
    return 'Error al iniciar el pago con Wompi.';
}
