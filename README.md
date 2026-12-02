# App de cuidadores (Android)

Primera versión de la app móvil para cuidadores de la Bitácora. Alcance:

- **Alta de cuidador**: crea un usuario en `users` con `role = 'cuidador'` (contraseña con bcrypt, id UUID).
- **Inicio de sesión** del cuidador (solo usuarios con role `cuidador`).
- **Elegir paciente**: los pacientes los asigna el médico o el administrador desde la web (Asignar cuidadores).
- **Dejar de cuidar**: baja lógica (`activo = 0`, `fecha_fin = hoy`), conserva el historial.
- **Bitácora del día** (v0.2), todo capturado a mano:
  - Medicamentos vigentes de las recetas (`recetas` 'activa' y `fecha_emision + duracion_dias >= día`),
    con horarios sugeridos a partir de la frecuencia ("cada 8 horas", "2 veces al día"…) y registro de cada toma
    en `tomas_medicamento` (se le dio, no se le dio, la rechazó, la vomitó, no hay medicamento).
  - Signos vitales manuales en `lecturas_salud` con `origen = 'manual'`. Se comparan con `umbrales_salud`
    y, si alguno se sale, se marca `es_anomalia` y se crea la alerta en `alertas` (`origen = 'bitacora'`).
  - Registros en `bitacora_registros`: comida, líquidos (con meta diaria del plan), baño, sueño, ánimo, dolor,
    higiene, actividad, piel y notas.
  - Incidentes (caída, casi caída, lesión…) con seguimiento; cada uno crea una alerta ligada (`alertas.id_incidente`).
  - Alertas pendientes del paciente (de sensor o de la bitácora) para marcarlas como revisadas o resueltas.
  - Turnos opcionales (iniciar/terminar). Si hay turno en curso, lo capturado se liga a él.
  - Relevo SBAR: quien entrega lo llena viendo el resumen de lo capturado desde el último relevo,
    y quien recibe lo confirma.
  - Contactos del paciente y plan de cuidados, consultables y editables.

La API vive en `appRegistroMedico/backend` (rutas `/api`, código en `src/cuidadores`, puerto 3001) y necesita
`JWT_SECRET` en `backend/.env.local`. Para levantarla: `npm run start:backend` en `appRegistroMedico`.

Esta carpeta contiene solo `android/`, la app en Kotlin + Jetpack Compose.

## Abrir la app Android

1. Abre la carpeta `android/` en Android Studio (Ladybug o más reciente) y deja que sincronice Gradle.
2. Revisa `API_URL` en `android/gradle.properties`:
   - Emulador: `http://10.0.2.2:3001/api/` (ya viene así).
   - Teléfono físico en la misma red: `http://IP-DE-TU-COMPUTADORA:3001/api/`.
3. Ejecuta la configuración `app`.

La versión *debug* permite HTTP sin cifrar para probar en local. Para producción la API debe ir por HTTPS.

Stack: Kotlin 2.1, Jetpack Compose (Material 3), Navigation Compose, Retrofit + kotlinx.serialization,
DataStore para guardar la sesión. minSdk 26 (Android 8.0).

### Pantallas

1. **Entrar** (correo y contraseña) → enlace a **Nuevo cuidador**.
2. **¿A quién vas a cuidar?**: lista de pacientes asignados; tocar uno lo selecciona. Botón para quitarlo.
3. **Inicio (bitácora del día)**: cambiar de día, turno opcional, relevo por recibir, alertas, botones para registrar,
   medicamentos con sus horarios (tocar un horario registra la toma), líquidos contra la meta, signos, registros e incidentes.
   El menú ⋮ lleva a Plan de cuidados, Contactos, Relevos, Cambiar de paciente y Cerrar sesión.
4. **Formularios**: signos vitales, cada tipo de registro, incidente y relevo SBAR.

## Notas y pendientes

- Los usuarios de ejemplo del script base (`admin1`, `doc1`) guardan la contraseña en texto plano;
  esta API solo acepta hashes bcrypt, y de todos modos solo deja entrar a cuidadores.
- `users.email` no tiene índice único en el esquema; la API evita duplicados al registrar.
- Marcar "soy el cuidador principal" quita esa marca a los demás cuidadores del paciente.
- Horarios sugeridos: se calculan con reglas fijas a partir del texto de `detalle_receta.frecuencia`
  (empiezan a las 08:00). Si el texto no se reconoce, o es "por razón necesaria", el medicamento queda sin horario
  y cada toma se registra cuando se da.
- Si `umbrales_salud.glucosa_minima/maxima` están vacíos, la API usa 70 y 250 mg/dL.
- Las caídas no cambian `sindromes_geriatria.hist_caidas` automáticamente; eso queda para el médico.
