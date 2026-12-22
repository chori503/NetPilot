# Arquitectura de NetPilot

Estado: **Incremento 2** (protección contra auto-bloqueo, identificación de dispositivos,
persistencia, router de demostración y primeras pantallas). Este documento registra las
decisiones vigentes y su justificación; se actualiza en cada incremento.

## Módulos

```
:app            Presentación (Compose, M3, Navigation, Hilt). Composition root.
:core:domain    Kotlin puro (sin Android). Modelos, contratos, casos de uso, identificación.
:core:network   Android. IP/gateway del teléfono en la LAN (LocalNetworkInfo).
:core:data      Android. Room (protegidos, reglas gestionadas, historial) y registro OUI.
:router:demo    Kotlin puro. Router simulado; solo lo incluye el build debug.
:router:huawei  Kotlin puro. Adaptador real HG8245W5-6T sobre un HttpTransport abstracto.
```

Módulos planificados, que se crean **cuando tengan código real**, no antes:

| Módulo | Contenido | Se crea en |
|---|---|---|
| `:core:security` | Cifrado de credenciales con Android Keystore (AES-GCM) | Con la pantalla de login real |
| `:router:<vendor>` | Un módulo por fabricante | Según prioridad |

### Adaptador real Huawei (`:router:huawei`)

- Kotlin puro y testeable: el protocolo (token, login, parsers) no depende de ninguna librería
  de red. `HttpTransport` es la abstracción; `JdkHttpTransport` (en `:core:network`, sobre
  `java.net`) es la implementación Android. Elegido sobre OkHttp para no depender de red en el
  build offline y mantener el módulo 100% unit-testeable.
- `AutoLoginRouterAdapter` (`:core:network`) envuelve al adaptador: inicia sesión la primera vez
  que una operación devuelve `NotAuthenticated` y reintenta una sola vez (sin tormenta de
  reintentos, porque el HG8245 bloquea tras 3 fallos).
- **Capacidades honestas:** reporta `LIST_CONNECTED_DEVICES`, `READ_ACCESS_RULES`, `DENY_WIFI` y
  `READ_ROUTER_INFO`, pero **no** `BLOCK_INTERNET` (el filtro MAC del ONT corta todo el tráfico,
  no solo Internet). La UI oculta el botón sin soporte.
- Selección demo/real: `src/debug/RouterSessionModule` usa el Huawei real cuando
  `NETPILOT_ROUTER_HOST/USER/PASS` están en `local.properties` (gitignored); si no, cae al demo.
  Release no incluye ninguno de los dos módulos de router.
- Permiso `INTERNET` declarado en `:core:network` (sin él, `socket failed: EPERM`). Cleartext
  HTTP permitido solo para las IPs de gateway comunes en `network_security_config`.

### Pendiente de seguridad

Las credenciales del router viven hoy en `local.properties` → `BuildConfig` (solo debug, fuera
de git). Producción necesita `:core:security` (Keystore) + una pantalla de login; aún no existen.

### Router de demostración

`:router:demo` implementa `RouterAdapter` en memoria para ejercitar el flujo completo en un
emulador. Se inyecta solo vía `src/debug` (`debugImplementation`); `src/release` provee un
`ActiveRouterProvider` sin sesión, así release muestra "No hay un router conectado" en vez de
datos falsos (verificado: la cadena del router demo no aparece en el dex de release).
`ActiveRouter.isSimulated` hace que la UI muestre un aviso permanente de datos simulados.

### Identificación de dispositivos

- **Marca/fabricante:** registro IEEE MA-L empaquetado (`core/data/src/main/assets/oui.tsv`,
  ~40k entradas, 1 MB), generado desde el archivo `manuf` de Wireshark con
  `docs/tools/oui_tool.py` (IEEE bloquea descargas automatizadas). Funciona sin conexión.
- **Modelo:** solo desde el nombre de host que anuncia el dispositivo; la MAC no lo codifica.
- **Tipo:** reglas por hostname (prioridad) y por fabricante de una sola categoría (Nintendo →
  consola). MAC aleatoria sin hostname → "celular (probable)". Todo lo que no es certero se
  marca como "probable" en la UI.

### Códigos de error estables

`RouterError.code` es un `when` exhaustivo. No se usa `::class.simpleName` porque R8 ofusca
los nombres en release, lo que habría corrompido los códigos guardados en el historial.

**Por qué `:core:domain` es un módulo JVM puro:** el compilador impide que tipos de Android
entren en las reglas de negocio, y las pruebas corren en la JVM sin Robolectric.

**Por qué un módulo por fabricante:** cada adaptador tiene dependencias, parsers y riesgos
distintos. Aislarlos evita que un cambio en el parser de Huawei recompile o rompa TP-Link, y
permite que `:app` registre adaptadores vía Hilt multibinding sin conocerlos.

## Contratos centrales (`:core:domain`)

- `RouterAdapter` (**Adapter**): `authenticate`, `logout`, `getCapabilities`, `getRouterInfo`,
  `getConnectedDevices`, `getAccessRules`, `addAccessRule`, `removeAccessRule`.
  - Las operaciones del prompt (`blockInternet`, `disconnectWifi`, `addBlacklist`, …) se
    expresan como `AccessRule(mac, type)` + `add/remove`. Así se evita un método por variante
    y la verificación es uniforme. Los nombres de negocio viven en `AccessAction`.
- `RouterAdapterFactory` (**Factory**): crea el adaptador según `RouterModel` + `RouterEndpoint`.
- `RouterCapabilities`: conjunto de capacidades **detectadas en runtime** (modelo, firmware,
  nivel de privilegio de la cuenta). Lo no soportado devuelve `RouterError.Unsupported`.
- `RouterResult` / `RouterError`: errores esperados como valores, no excepciones. Incluye casos
  propios de ONTs de ISP: `SessionInUse`, `LockedOut`, `InsufficientPrivileges`,
  `ProtocolMismatch` (firmware distinto al esperado) y `NotConfirmed`.
- `ExecuteAccessActionUseCase`: implementa el flujo obligatorio
  *validar → capacidades → ejecutar → releer estado → confirmar → registrar*. Exige también
  `READ_ACCESS_RULES`: si el cambio no puede verificarse, no se ejecuta.

## Decisiones de seguridad ya aplicadas

- `network_security_config`: cleartext **denegado** por defecto. La excepción HTTP para la IP
  del router se agregará solo para el adaptador que la requiera. Nota: el NSC no admite rangos
  CIDR, así que habrá que declarar las IPs concretas (p. ej. `192.168.100.1`) o resolverlo con
  un `OkHttpClient` dedicado — decisión pendiente del research.
- `RouterEndpoint` rechaza IPs no privadas: la app no administra nada fuera de la LAN.
- `RouterCredentials` guarda la contraseña en `CharArray` borrable y su `toString()` la oculta.
- `allowBackup=false` y reglas de extracción vacías: las claves Keystore no son restaurables en
  otro dispositivo; el respaldo propio de la app excluirá secretos.
- `ActivityOutcome.Failed` registra un código estable, nunca el mensaje de una excepción (podría
  contener tokens o URLs).

## Riesgos de producto identificados

1. **MAC aleatoria** (Android 10+, iOS 14+, Windows): una regla por MAC deja de aplicar si el
   dispositivo rota su dirección. `MacAddress.isLocallyAdministered` permite advertirlo en UI.
2. **Auto-bloqueo** — mitigado en dominio por `SelfLockoutGuard`. Android no expone su propia
   MAC (devuelve `02:00:00:00:00:00`), así que se identifica cruzando la IP LAN del teléfono con
   la tabla de dispositivos del router. Reglas:
   - Solo aplica a acciones restrictivas; quitar una regla siempre está permitido (así el
     teléfono puede deshacer un bloqueo sobre sí mismo).
   - Toda entrada del router con la IP del teléfono cuenta como propia, incluidas las offline.
   - Falla cerrado: sin IP LAN privada o sin coincidencia en el router → `SelfIdentityUnknown`.
   - Lista de dispositivos protegidos ("nunca bloquear") definida por el usuario.
   - Los bloqueos exigen la capacidad `LIST_CONNECTED_DEVICES`.
   - El gateway (entrada del router con la IP de la puerta de enlace) tampoco se puede bloquear.
   - `AndroidLocalNetworkInfo` recorre todas las redes Wi-Fi/Ethernet (no solo la activa): si el
     router pierde Internet, Android pasa a datos móviles como red activa, pero la LAN sigue ahí.
   - Si se habilita modo whitelist, deberá exigir que la MAC propia y las protegidas estén
     incluidas.
   - Mejoras relacionadas: `PreviewAccessActionUseCase` (advertencias antes de confirmar: MAC
     aleatoria, no visto, cableado, ya aplicado), `AccessAction.inverse` (deshacer),
     `DetectRuleDriftUseCase` (reglas que desaparecieron del router; falta programarlo con
     WorkManager cuando exista sesión real con credenciales guardadas).
3. **Sesión única en ONTs**: muchos firmwares Huawei permiten un solo admin; el login desde la
   app puede expulsar a otro usuario o fallar. Mantener sesiones cortas y hacer logout.
4. **Descubrimiento en Android moderno**: desde Android 10 `/proc/net/arp` no es legible por
   apps; desde Android 13 se requiere `NEARBY_WIFI_DEVICES` para ciertas APIs Wi-Fi. El
   discovery local será complementario y con resultados parciales; la fuente fiable es el router.

## Patrones: dónde sí y dónde no

| Patrón | Uso |
|---|---|
| Adapter | `RouterAdapter` por fabricante |
| Factory | `RouterAdapterFactory` |
| Strategy | Estrategias de discovery (router, ICMP, TCP, mDNS) — incremento de discovery |
| Repository | Interfaces en dominio (`ActivityLogRepository`), implementaciones en `:core:data` |
| Observer | `Flow` desde Room hacia ViewModels |
| State | Solo si la sesión del router lo justifica (login → activa → expirada → bloqueada) |

## Toolchain

AGP 9.2.1 (Kotlin integrado), Kotlin 2.4.10, Gradle 9.4.1, KSP 2.3.12, Hilt 2.60.1,
Compose BOM 2026.09.00. `minSdk 28`, `targetSdk 36`, `compileSdk 37`.
