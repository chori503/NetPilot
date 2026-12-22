# Viabilidad técnica: Huawei HG8245W5-6T (Claro El Salvador)

Estado: **lectura confirmada en vivo desde la app (2026-11-26)**. Login, lista de 15
dispositivos y lectura de filtros MAC funcionando contra el equipo real a través de
`HuaweiHg8245Adapter` + `JdkHttpTransport`. **El camino de escritura (bloquear/desbloquear
Wi-Fi) está implementado pero aún sin prueba de escritura supervisada** — ver sección 5.

## Protocolo confirmado y codificado

Todo esto está en `:router:huawei` (`HuaweiProtocol`, `UserDeviceParser`, `WlanFilterParser`):

- **Token:** `GET /asp/GetRandCount.asp` → quitar BOM UTF-8.
- **Login:** `POST /login.cgi`, cookie previa `Cookie=body:Language:english:id=-1;path=/`,
  cuerpo `UserName`, `PassWord`=Base64, `Language=english`, `x.X_HW_Token`. Éxito = `Set-Cookie`
  con `sid=...;id=1`. Credenciales malas reusan la página de login (sin cookie) → `InvalidCredentials`;
  `errloginlock` → `LockedOut(60s)`.
- **Dispositivos:** `POST /html/bbsp/common/GetLanUserDevInfo.asp` → `new USERDevice(...)` con
  campos escapados `\xHH`. Orden: Domain, IpAddr, MacAddr, Port(SSIDn/LANn), IpType, DevType,
  DevStatus(Online/Offline), PortType(WIFI/LAN), Time, HostName, ..., UserDevAlias, ...
- **Filtro WLAN:** `GET .../wlanmacfilter.asp` → `var enableFilter='0|1'` + `new WMacfilter(...)`.
  Alta: `add.cgi?x=...WLANMacFilter` con `x.SourceMACAddress`, `x.SSIDName`, `x.DeviceName`,
  `x.Enable=1`, `x.X_HW_Token`. Habilitar modo: `set.cgi?x=...X_HW_Security` con
  `x.WlanMacFilterRight=1`. Baja: `del.cgi?x=...WLANMacFilter` con el dominio de la entrada.
- **Logout:** `GET /logout.cgi?RequestFile=html/logout.html`.

## Hallazgo clave de capacidades

El filtro MAC (WLAN y el de ruteo) **expulsa al dispositivo por completo**; no existe un bloqueo
"solo Internet, manteniendo LAN" en este ONT. Por eso el adaptador reporta `DENY_WIFI` pero
**no** `BLOCK_INTERNET` — la app oculta ese botón automáticamente (verificado en vivo: la ficha
de un dispositivo real solo muestra "Bloquear Wi-Fi").

## 0. Confirmado en el equipo real (solo lectura de `GET http://192.168.1.1/`, sin login)

| Dato | Valor observado |
|---|---|
| IP del panel | `192.168.1.1` (HTTP, sin HTTPS) |
| `ProductName` | `HG8245W5-6T` |
| `CfgMode` | `AMCLARO` |
| Intentos antes de bloqueo | `errloginlockNum = 3`, `LockTime = 60` s |
| Token | `POST /asp/GetRandCount.asp` (respuesta = token) |
| Cookie previa | `Cookie=body:Language:english:id=-1;path=/` |
| Login | `POST /login.cgi` con `UserName`, `PassWord` = **Base64** (no hash), `Language`, `x.X_HW_Token` |
| Captcha | Solo para `CfgMode == TOT`; no aplica a `AMCLARO` |
| Cabeceras | `X-Frame-Options: SAMEORIGIN`, CSP `default-src 'self'` |

Implicaciones:
- La contraseña viaja en claro (Base64) por HTTP en la LAN: la app debe advertirlo y la
  excepción de cleartext se limita a la IP del router.
- Con 3 intentos el router se bloquea 60 s: el adaptador **nunca reintenta** un login fallido
  automáticamente y expone `LockedOut`.

## 1. Qué es el equipo

ONT GPON de la familia Huawei EchoLife (HG8245H / HG8145V5 / HG8247H comparten base de firmware).
Es un equipo de ISP: Claro controla el firmware y normalmente entrega al cliente una cuenta con
privilegios reducidos, reservándose una cuenta de administración completa.

## 2. Lo que reporta la comunidad (hipótesis, no hechos)

Fuentes: scripts comunitarios (gists de GitHub) y manuales de modelos hermanos. **No hay
documentación oficial de la API web**; es una interfaz HTML/ASP pensada para navegadores.

| Tema | Hipótesis | Confianza |
|---|---|---|
| Acceso | Web UI por HTTP en la LAN; IP típica de Huawei `192.168.100.1`, pero los ISP suelen cambiarla | Media |
| Login | `POST asp/GetRandCount.asp` devuelve un token (con BOM UTF-8) → `POST login.cgi` con `UserName`, `PassWord` (Base64 en firmwares antiguos; otros usan hash) y `x.X_HW_Token` | Media — varía por firmware |
| Sesión | Cookie de sesión; probablemente **una sola sesión admin** simultánea | Media |
| Bloqueo de login | Bloqueo temporal tras varios intentos fallidos | Media |
| Dispositivos | Páginas de estado LAN/WLAN que devuelven datos embebidos en JavaScript (no JSON) | Baja — rutas sin confirmar |
| Filtro MAC cableado/ruteo | *Security → MAC Filter*: modo blacklist/whitelist global + lista de MACs | Alta (manual oficial HG8245 y guías de ISP) |
| Filtro MAC WLAN | *Security → WLAN MAC Filter*: impide asociación Wi-Fi | Alta (mismas fuentes) |
| Exclusividad de modo | Blacklist y whitelist **no pueden usarse a la vez** (modo global) | Media-alta |
| Persistencia | Las reglas se guardan en la configuración del ONT (sobreviven reinicio) | Media — **verificar** |

### Mapeo tentativo a las funcionalidades de NetPilot

| NetPilot | Mecanismo Huawei candidato | Duda abierta |
|---|---|---|
| `INTERNET_BLOCK` | MAC Filter (ruteo) en modo blacklist | ¿Bloquea solo WAN o también LAN? ¿Aplica a clientes Wi-Fi o solo cableados? |
| `WIFI_DENY` | WLAN MAC Filter en modo blacklist | ¿Expulsa a un cliente ya asociado o solo impide nuevas asociaciones? ¿Por SSID/banda? |
| Whitelist | Mismos filtros en modo whitelist | Riesgo alto de auto-bloqueo; se habilitará al final, con salvaguardas |

## 3. Riesgos específicos

1. **Cuenta de cliente sin el menú Security.** Si Claro lo oculta, el bloqueo es inviable con
   esa cuenta. Usar credenciales de superusuario de Claro que el usuario no recibió formalmente
   **no es una vía aceptable para el producto**.
2. **Firmware heterogéneo.** El mismo modelo tiene variantes de login; el adaptador debe detectar
   la versión y fallar con `ProtocolMismatch` ante lo desconocido, nunca adivinar.
3. **Scraping de HTML/JS.** Frágil ante actualizaciones de firmware que Claro empuja de forma
   remota (TR-069). Los parsers necesitan tests con fixtures reales y detección de cambios.
4. **Actualizaciones remotas del ISP** podrían borrar reglas; la verificación periódica y el
   historial lo harán visible.
5. **HTTP en claro en la LAN.** Credenciales viajan sin TLS (Base64 no es cifrado). Mitigación:
   solo red local, sesión mínima, logout inmediato, advertencia al usuario.

## 4. Protocolo de validación (requiere el equipo)

Se ejecuta desde un navegador de escritorio conectado a la red del router, con DevTools → Red
("Preservar registro" activo). Para cada paso se guarda un HAR **con las contraseñas y cookies
redactadas** antes de compartirlo.

1. **Identificación:** IP del panel, modelo/versión de hardware y software en la página de
   información del dispositivo, y tipo de cuenta usada.
2. **Login:** capturar la secuencia completa de requests del inicio de sesión.
3. **Sesión:** abrir sesión en dos navegadores; ¿el segundo expulsa al primero o es rechazado?
4. **Dispositivos:** página de dispositivos conectados; capturar la respuesta cruda.
5. **Menús disponibles:** ¿existen *MAC Filter* y *WLAN MAC Filter* con esta cuenta?
6. **Prueba de bloqueo controlada** (con un dispositivo de prueba, nunca el que administra):
   - Agregar su MAC al filtro → ¿pierde Internet? ¿conserva LAN (ping al gateway)?
   - WLAN filter → ¿se desconecta inmediatamente? ¿puede reconectar?
   - Reiniciar el ONT → ¿la regla persiste?
   - Eliminar la regla → ¿se restablece el acceso y cuánto tarda?
7. **Releer el estado:** confirmar que la lista de reglas refleja cada cambio (requisito de
   `ExecuteAccessActionUseCase`).

## 4.1 Prueba de escritura pendiente (requiere OK del usuario)

El alta/baja de la regla WLAN está codificada desde el JS real del router, pero **no se ha
ejecutado una escritura** porque bloquearía a un dispositivo de la red del usuario. Falta, con
su consentimiento y un dispositivo de prueba:
1. Bloquear Wi-Fi a la MAC de prueba → ¿se desconecta? ¿`enableFilter` pasa a `1` y la entrada
   aparece en `getAccessRules`?
2. ¿El cuerpo exacto de `add.cgi`/`set.cgi` (serialización `HWSetAction`) es el correcto? Si no,
   el caso de uso lo reporta como `NotConfirmed` (nunca como éxito falso) gracias a la
   reverificación.
3. Reiniciar el ONT → ¿la regla persiste?
4. Baja de la regla → ¿se reconecta?

## 5. Criterios de decisión

| Resultado | Decisión |
|---|---|
| Login + lista de dispositivos funcionan | Implementar `:router:huawei` en modo lectura (`READ_ROUTER_INFO`, `LIST_CONNECTED_DEVICES`) |
| Filtros disponibles y verificables con la cuenta del cliente | Agregar `READ_ACCESS_RULES`, `BLOCK_INTERNET` y/o `DENY_WIFI` según lo que cada prueba confirme |
| Filtros ausentes con la cuenta del cliente | El adaptador reporta esas capacidades como no soportadas; la UI lo explica |
| Login no reproducible fuera del navegador | Re-evaluar (p. ej. WebView autenticado) antes de escribir código |

## Referencias

- Scripts comunitarios de login HG8245: https://gist.github.com/0neday/131054af8765a443ee84ead9568e5803,
  https://gist.github.com/aziz0x00/5c1efc9cd5ef688b366b4076f37f32b9
- Manual EchoLife HG8240/HG8245/HG8247 (filtro MAC): https://manualslib.com/manual/3321047/Huawei-Echolife-Hg8110.html?page=325
- Guía de ISP para HG8247H (MAC Filter / WLAN MAC Filter): https://www.true.th/support/sitehome_internet/2319/product/129?ln=en
- Filtrado MAC en ONTs Huawei: https://telecomate.com/?p=200450
